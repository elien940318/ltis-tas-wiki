package com.ltis.taswiki.converter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;
import com.ltis.taswiki.web.wiki.markdown.MarkdownTooLongException;

/**
 * 옛 위키 문서 변환기 (R-017 8단계 8-1, sdd 33-glider-converter). 사용법은 converter/README.md.
 *
 * <pre>
 * java -jar ltis-tas-wiki-converter.jar report|convert|restore [--only=wiki,bak,template] [--wiki=번호] [--report=파일]
 * </pre>
 *
 * 접속은 앱과 같은 환경 변수(DB_HOST·DB_PORT·DB_NAME·DB_USERNAME·DB_PASSWORD). 앱이 먼저 떠서 Flyway V5까지 적용된 DB여야 한다.
 * convert는 형식이 GLIDER인 행만 바꾸고(다시 실행해도 안전), 바꾸기 전 원문을 WE_GLIDER_BACKUP에 남긴다.
 * 파생 데이터(WE_WIKI_SUMMARY·LINK·NOTE)는 건드리지 않는다(옛 파서가 같은 원문에서 만든 값, 되돌리기를 정확히 하려고).
 */
public final class ConverterMain {

	static final int MIN_SCHEMA_VERSION = 5;
	/** MEDIUMTEXT(16MB)보다 넉넉히 작게 */
	static final int MAX_BYTES = 16_000_000;

	enum Command { REPORT, CONVERT, RESTORE }

	enum Target {
		WIKI("WE_WIKI"), BAK("WE_WIKI_BAK"), TEMPLATE("WE_TEMPLATE");

		final String table;

		Target(String table) {
			this.table = table;
		}
	}

	private final Command command;
	private final Set<Target> targets;
	private final Integer onlyWiki;
	private final MarkdownRenderer renderer = new MarkdownRenderer();
	private final Report report;

	ConverterMain(Command command, Set<Target> targets, Integer onlyWiki) {
		this.command = command;
		this.targets = targets;
		this.onlyWiki = onlyWiki;
		this.report = new Report(command.name().toLowerCase(), targets, onlyWiki);
	}

	public static void main(String[] args) {
		Command command = Command.REPORT;
		Set<Target> targets = new LinkedHashSet<Target>(Arrays.asList(Target.values()));
		Integer wiki = null;
		String reportFile = null;
		try {
			for (String a : args) {
				if (a.equals("report") || a.equals("convert") || a.equals("restore")) {
					command = Command.valueOf(a.toUpperCase());
				} else if (a.startsWith("--only=")) {
					targets.clear();
					for (String t : a.substring(7).split(",")) {
						targets.add(Target.valueOf(t.trim().toUpperCase()));
					}
				} else if (a.startsWith("--wiki=")) {
					wiki = Integer.valueOf(a.substring(7));
				} else if (a.startsWith("--report=")) {
					reportFile = a.substring(9);
				} else if (a.equals("-h") || a.equals("--help")) {
					usage(System.out);
					return;
				} else {
					throw new IllegalArgumentException("알 수 없는 인자: " + a);
				}
			}
		} catch (IllegalArgumentException e) {
			System.err.println(e.getMessage());
			usage(System.err);
			System.exit(2);
			return;
		}
		if (wiki != null) {
			targets.remove(Target.TEMPLATE); // 위키 하나를 고르면 템플릿은 대상이 아니다
		}

		ConverterMain main = new ConverterMain(command, targets, wiki);
		int code;
		try (Connection c = connect()) {
			c.setAutoCommit(false);
			main.checkSchema(c);
			main.run(c);
			code = main.report.failed() > 0 ? 1 : 0;
		} catch (SchemaException e) {
			System.err.println(e.getMessage());
			System.exit(2);
			return;
		} catch (SQLException e) {
			System.err.println("DB 오류: " + e.getMessage());
			System.exit(2);
			return;
		}
		String text = main.report.render();
		System.out.println(text);
		if (reportFile != null) {
			try {
				Files.write(Paths.get(reportFile), text.getBytes(StandardCharsets.UTF_8));
			} catch (IOException e) {
				System.err.println("보고서 파일을 쓰지 못했습니다: " + e.getMessage());
				code = Math.max(code, 1);
			}
		}
		System.exit(code);
	}

	private static void usage(PrintStream out) {
		out.println("사용: java -jar ltis-tas-wiki-converter.jar report|convert|restore [--only=wiki,bak,template] [--wiki=번호] [--report=파일]");
		out.println("  report  시험 실행(DB를 바꾸지 않음, 기본)");
		out.println("  convert 형식이 GLIDER인 위키·리비전 백업·템플릿을 마크다운으로(원문은 WE_GLIDER_BACKUP)");
		out.println("  restore 변환 뒤 고치지 않은 것을 원문으로 되돌림");
		out.println("접속: 환경 변수 DB_HOST DB_PORT DB_NAME DB_USERNAME DB_PASSWORD (앱과 같음)");
	}

	static Connection connect() throws SQLException {
		String url = "jdbc:mysql://" + env("DB_HOST", "127.0.0.1") + ":" + env("DB_PORT", "3306") + "/" + env("DB_NAME", "glider")
				+ "?zeroDateTimeBehavior=CONVERT_TO_NULL&useSSL=false&characterEncoding=UTF-8&serverTimezone=Asia/Seoul";
		return DriverManager.getConnection(url, env("DB_USERNAME", "root"), env("DB_PASSWORD", ""));
	}

	private static String env(String name, String def) {
		String v = System.getenv(name);
		return v == null || v.isEmpty() ? def : v;
	}

	static final class SchemaException extends Exception {
		private static final long serialVersionUID = 1L;

		SchemaException(String message) {
			super(message);
		}
	}

	void checkSchema(Connection c) throws SQLException, SchemaException {
		int version;
		try (PreparedStatement ps = c.prepareStatement(
				"SELECT MAX(CAST(version AS UNSIGNED)) FROM flyway_schema_history WHERE success = 1 AND version IS NOT NULL");
				ResultSet rs = ps.executeQuery()) {
			rs.next();
			version = rs.getInt(1);
		} catch (SQLException e) {
			throw new SchemaException("flyway_schema_history가 없습니다. 이 시스템의 앱을 이 DB로 먼저 띄워 마이그레이션하세요. (" + e.getMessage() + ")");
		}
		if (version < MIN_SCHEMA_VERSION) {
			throw new SchemaException("스키마 버전이 V" + version + "입니다. 앱을 먼저 띄워 V" + MIN_SCHEMA_VERSION + " 이상으로 마이그레이션하세요.");
		}
		c.commit();
	}

	void run(Connection c) throws SQLException {
		if (command == Command.RESTORE) {
			restore(c);
			return;
		}
		for (Target t : targets) {
			for (Row row : select(c, t)) {
				convertRow(c, t, row);
			}
		}
	}

	// ----- 변환

	static final class Row {
		final String key;
		final Integer wikiIdx;
		final Integer revision;
		final String title;
		final String text;
		final String markup;
		final Integer bakIdx;

		Row(String key, Integer wikiIdx, Integer revision, Integer bakIdx, String title, String text, String markup) {
			this.key = key;
			this.wikiIdx = wikiIdx;
			this.revision = revision;
			this.bakIdx = bakIdx;
			this.title = title;
			this.text = text;
			this.markup = markup;
		}
	}

	List<Row> select(Connection c, Target t) throws SQLException {
		String sql;
		switch (t) {
		case WIKI:
			sql = "SELECT WE_WIKI_IDX, WE_WIKI_REVISION, NULL, WE_WIKI_TITLE, WE_WIKI_TEXT, WE_WIKI_MARKUP FROM WE_WIKI WHERE WE_WIKI_FORMAT = 'GLIDER'"
					+ (onlyWiki != null ? " AND WE_WIKI_IDX = ?" : "") + " ORDER BY WE_WIKI_IDX";
			break;
		case BAK:
			sql = "SELECT WE_WIKI_IDX, WE_WIKI_REVISION, WE_BAK_IDX, WE_WIKI_TITLE, WE_WIKI_TEXT, WE_WIKI_MARKUP FROM WE_WIKI_BAK WHERE WE_WIKI_FORMAT = 'GLIDER'"
					+ (onlyWiki != null ? " AND WE_WIKI_IDX = ?" : "") + " ORDER BY WE_WIKI_IDX, WE_BAK_IDX";
			break;
		default:
			sql = "SELECT NULL, NULL, WE_TEMPLATE_IDX, WE_TEMPLATE_NAME, WE_TEMPLATE_TEXT, WE_TEMPLATE_MARKUP FROM WE_TEMPLATE WHERE WE_TEMPLATE_FORMAT = 'GLIDER' ORDER BY WE_TEMPLATE_IDX";
		}
		List<Row> rows = new ArrayList<Row>();
		try (PreparedStatement ps = c.prepareStatement(sql)) {
			if (onlyWiki != null && t != Target.TEMPLATE) {
				ps.setInt(1, onlyWiki);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Integer wiki = (Integer) rs.getObject(1, Integer.class);
					Integer rev = (Integer) rs.getObject(2, Integer.class);
					Integer third = (Integer) rs.getObject(3, Integer.class);
					String key = t == Target.WIKI ? String.valueOf(wiki) : t == Target.BAK ? third + "-" + wiki : String.valueOf(third);
					rows.add(new Row(key, wiki, rev, t == Target.BAK ? third : null, rs.getString(4), rs.getString(5), rs.getString(6)));
				}
			}
		}
		c.commit();
		return rows;
	}

	void convertRow(Connection c, Target t, Row row) {
		ConversionStats stats = new ConversionStats();
		String markdown = GliderToMarkdown.convert(row.text, stats);
		String html;
		try {
			html = t == Target.TEMPLATE ? "" : renderer.render(markdown).getHtml();
		} catch (MarkdownTooLongException e) {
			report.fail(t, row, "변환한 원문이 " + MarkdownRenderer.MAX_LENGTH + "자를 넘어 화면이 열 수 없습니다(" + markdown.length() + "자)", stats);
			return;
		}
		if (markdown.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES || html.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			report.fail(t, row, "변환 결과가 컬럼보다 큽니다", stats);
			return;
		}
		if (command == Command.REPORT) {
			report.converted(t, row, stats, false);
			return;
		}
		try {
			try (PreparedStatement ps = c.prepareStatement("INSERT INTO WE_GLIDER_BACKUP (WE_TARGET, WE_TARGET_KEY, WE_WIKI_IDX, WE_REVISION,"
					+ " WE_ORIG_TEXT, WE_ORIG_MARKUP, WE_CONVERTED_MD5, WE_CONVERTED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())")) {
				ps.setString(1, t.name());
				ps.setString(2, row.key);
				ps.setObject(3, row.wikiIdx);
				ps.setObject(4, row.revision);
				ps.setString(5, row.text);
				ps.setString(6, row.markup);
				ps.setString(7, md5(markdown));
				ps.executeUpdate();
			}
			int updated;
			try (PreparedStatement ps = c.prepareStatement(updateSql(t, "MARKDOWN", "GLIDER"))) {
				ps.setString(1, markdown);
				ps.setString(2, html);
				bindKey(ps, 3, t, row);
				updated = ps.executeUpdate();
			}
			if (updated != 1) {
				c.rollback();
				report.skip(t, row, "변환하는 사이 바뀌었습니다(다시 실행하세요)");
				return;
			}
			c.commit();
			report.converted(t, row, stats, true);
		} catch (SQLException e) {
			rollback(c);
			report.fail(t, row, "DB 오류: " + e.getMessage(), stats);
		}
	}

	private static String updateSql(Target t, String toFormat, String fromFormat) {
		switch (t) {
		case WIKI:
			return "UPDATE WE_WIKI SET WE_WIKI_TEXT = ?, WE_WIKI_MARKUP = ?, WE_WIKI_FORMAT = '" + toFormat
					+ "' WHERE WE_WIKI_IDX = ? AND WE_WIKI_FORMAT = '" + fromFormat + "'";
		case BAK:
			return "UPDATE WE_WIKI_BAK SET WE_WIKI_TEXT = ?, WE_WIKI_MARKUP = ?, WE_WIKI_FORMAT = '" + toFormat
					+ "' WHERE WE_BAK_IDX = ? AND WE_WIKI_IDX = ? AND WE_WIKI_FORMAT = '" + fromFormat + "'";
		default:
			return "UPDATE WE_TEMPLATE SET WE_TEMPLATE_TEXT = ?, WE_TEMPLATE_MARKUP = ?, WE_TEMPLATE_FORMAT = '" + toFormat
					+ "' WHERE WE_TEMPLATE_IDX = ? AND WE_TEMPLATE_FORMAT = '" + fromFormat + "'";
		}
	}

	private static void bindKey(PreparedStatement ps, int from, Target t, Row row) throws SQLException {
		if (t == Target.WIKI) {
			ps.setInt(from, row.wikiIdx);
		} else if (t == Target.BAK) {
			ps.setInt(from, row.bakIdx);
			ps.setInt(from + 1, row.wikiIdx);
		} else {
			ps.setInt(from, Integer.parseInt(row.key));
		}
	}

	// ----- 되돌리기

	void restore(Connection c) throws SQLException {
		List<Object[]> backups = new ArrayList<Object[]>();
		StringBuilder sql = new StringBuilder("SELECT WE_BACKUP_IDX, WE_TARGET, WE_TARGET_KEY, WE_WIKI_IDX, WE_REVISION, WE_ORIG_TEXT, WE_ORIG_MARKUP, WE_CONVERTED_MD5 FROM WE_GLIDER_BACKUP WHERE 1 = 1");
		if (onlyWiki != null) {
			sql.append(" AND WE_WIKI_IDX = ").append(onlyWiki.intValue());
		}
		sql.append(" ORDER BY WE_BACKUP_IDX");
		try (PreparedStatement ps = c.prepareStatement(sql.toString()); ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				backups.add(new Object[] { rs.getInt(1), rs.getString(2), rs.getString(3), rs.getObject(4, Integer.class),
						rs.getObject(5, Integer.class), rs.getString(6), rs.getString(7), rs.getString(8) });
			}
		}
		c.commit();
		for (Object[] b : backups) {
			Target t = Target.valueOf((String) b[1]);
			if (!targets.contains(t)) {
				continue;
			}
			String key = (String) b[2];
			Integer wiki = (Integer) b[3];
			Integer bakIdx = t == Target.BAK ? Integer.valueOf(key.substring(0, key.indexOf('-'))) : null;
			Row row = new Row(key, wiki, (Integer) b[4], bakIdx, null, (String) b[5], (String) b[6]);
			try {
				String current = currentText(c, t, row);
				if (current == null) {
					report.skip(t, row, "마크다운 형식인 행이 없습니다(이미 되돌렸거나 지움)");
					c.commit();
					continue;
				}
				if (!md5(current).equals(b[7])) {
					report.skip(t, row, "변환 뒤 고쳐졌습니다(되돌리지 않음)");
					c.commit();
					continue;
				}
				try (PreparedStatement ps = c.prepareStatement(updateSql(t, "GLIDER", "MARKDOWN"))) {
					ps.setString(1, row.text);
					ps.setString(2, row.markup);
					bindKey(ps, 3, t, row);
					ps.executeUpdate();
				}
				try (PreparedStatement ps = c.prepareStatement("DELETE FROM WE_GLIDER_BACKUP WHERE WE_BACKUP_IDX = ?")) {
					ps.setInt(1, (Integer) b[0]);
					ps.executeUpdate();
				}
				c.commit();
				report.restored(t, row);
			} catch (SQLException e) {
				rollback(c);
				report.fail(t, row, "DB 오류: " + e.getMessage(), null);
			}
		}
	}

	/** 지금 마크다운 형식인 원문(잠금). 없으면 null */
	private static String currentText(Connection c, Target t, Row row) throws SQLException {
		String sql;
		switch (t) {
		case WIKI:
			sql = "SELECT WE_WIKI_TEXT FROM WE_WIKI WHERE WE_WIKI_IDX = ? AND WE_WIKI_FORMAT = 'MARKDOWN' FOR UPDATE";
			break;
		case BAK:
			sql = "SELECT WE_WIKI_TEXT FROM WE_WIKI_BAK WHERE WE_BAK_IDX = ? AND WE_WIKI_IDX = ? AND WE_WIKI_FORMAT = 'MARKDOWN' FOR UPDATE";
			break;
		default:
			sql = "SELECT WE_TEMPLATE_TEXT FROM WE_TEMPLATE WHERE WE_TEMPLATE_IDX = ? AND WE_TEMPLATE_FORMAT = 'MARKDOWN' FOR UPDATE";
		}
		try (PreparedStatement ps = c.prepareStatement(sql)) {
			bindKey(ps, 1, t, row);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getString(1) : null;
			}
		}
	}

	private static void rollback(Connection c) {
		try {
			c.rollback();
		} catch (SQLException ignore) {
			// 연결이 끊긴 경우. 다음 문서에서 다시 오류가 난다
		}
	}

	static String md5(String s) {
		try {
			byte[] d = MessageDigest.getInstance("MD5").digest(s.getBytes(StandardCharsets.UTF_8));
			StringBuilder hex = new StringBuilder();
			for (byte x : d) {
				hex.append(String.format("%02x", x));
			}
			return hex.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
