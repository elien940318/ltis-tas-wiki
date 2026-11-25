package com.ltis.taswiki.converter;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 옛 위키 태그(GLIDER) 원문을 마크다운으로 바꾼다 (R-017, sdd 33-glider-converter).
 * 규칙의 기준은 앱의 옛 서버 파서 {@code com.ltis.taswiki.util.GliderTagParser}다(규칙 표는 02_plan 33).
 *
 * 순서: 줄바꿈 정리 → 코드([syntax])·그래프([%])를 자리 표시로 빼기 → 대응 없는 서식(색·배경·글꼴·크기·정렬)의 태그만 지우기
 * → 상자류([alert]·[info]·[box]·[field]·[t])를 안쪽부터 변환해 자리 표시로 → [hr] → 줄 단위(제목·표·목록·문단)
 * → 자리 표시 되돌리기 → 각주. 태그가 아닌 글자는 마크다운 문법으로 읽히지 않게 이스케이프한다.
 * 한 번 쓰고 버리는 객체다(문서마다 새로 만든다).
 */
public final class GliderToMarkdown {

	/** 자리 표시. 원문의 NUL은 처음에 지운다 */
	private static final char MARK = '\u0000';
	private static final Pattern TOKEN = Pattern.compile(MARK + "B(\\d+)" + MARK);
	private static final Pattern TOKEN_LINE = Pattern.compile("^\\s*" + MARK + "B(\\d+)" + MARK + "\\s*$");

	private static final Pattern SYNTAX = Pattern.compile("\\[syntax\\]([\\w\\W]*?)\\[syntax\\]");
	private static final Pattern GRAPH = Pattern.compile("\\[%\\]([\\w\\W]*?)\\[%\\]");
	private static final Pattern GRAPH_ITEM = Pattern.compile("\\[\\s*(['\"]?)(.*?)\\1\\s*,\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\]");
	private static final Pattern GRAPH_PIE = Pattern.compile("(?m)^\\s*pie\\[(.*)\\]\\s*$");
	private static final Pattern GRAPH_BAR = Pattern.compile("(?m)^\\s*bar\\[(.*)\\]\\s*$");

	/** 대응 문법이 없는 서식: 태그만 지우고 안의 글자는 남긴다(2026-11-25 사용자 결정 "무시") */
	private static final String[][] IGNORED = {
			{ "색", "\\[color\\|[^\\]\\n]*\\]([\\w\\W]*?)\\[color\\]" },
			{ "배경색", "\\[bg\\|[^\\]\\n]*\\]([\\w\\W]*?)\\[bg\\]" },
			{ "글꼴", "\\[font\\|[^\\]\\n]*\\]([\\w\\W]*?)\\[font\\]" },
			{ "글자 크기", "\\[size\\|[^\\]\\n]*\\]([\\w\\W]*?)\\[size\\]" },
			{ "정렬", "\\[align:(?:left|right|center|justify)\\]([\\w\\W]*?)\\[align\\]" },
	};

	/** 상자류: 이름, 패턴(제목 그룹 1 선택, 내용 그룹 2) */
	private static final Pattern ALERT = Pattern.compile("\\[alert\\]()([\\w\\W]*?)\\[alert\\]");
	private static final Pattern INFO = Pattern.compile("\\[info\\]()([\\w\\W]*?)\\[info\\]");
	private static final Pattern BOX = Pattern.compile("\\[box\\|[^\\]\\n]*\\]()([\\w\\W]*?)\\[box\\]");
	private static final Pattern FIELD = Pattern.compile("\\[field(?:\\|([^\\]\\n]*))?\\]([\\w\\W]*?)\\[field\\]");
	private static final Pattern INDENT = Pattern.compile("\\[t\\]()([\\w\\W]*?)\\[t\\]");
	private static final Pattern[] CONTAINERS = { ALERT, INFO, BOX, FIELD, INDENT };

	private static final Pattern HR = Pattern.compile("\\[hr\\]");
	private static final Pattern HEADING = Pattern.compile("^\\s*h([123])\\.\\s*(.*)$");
	private static final Pattern TABLE_HEAD = Pattern.compile("^\\|\\|(.*)\\|\\|\\s*$");
	private static final Pattern TABLE_ROW = Pattern.compile("^\\|(.*)\\|\\s*$");
	private static final Pattern CELL_SPAN = Pattern.compile("^\\s*(?:row|col):\\w+#([\\w\\W]*)$");
	private static final Pattern LIST = Pattern.compile("^(#{2,4}|-{2,4})(.*)$");

	/** 줄 안의 태그. 가장 먼저 나오는 것부터 바꾼다 */
	private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*");
	private static final Pattern ITALIC = Pattern.compile("(?<![:/])//(?!/)(.+?)//");
	private static final Pattern UNDERLINE = Pattern.compile("__(.+?)__");
	private static final Pattern SUB = Pattern.compile("\\[sb\\](.+?)\\[sb\\]");
	private static final Pattern SUP = Pattern.compile("\\[sp\\](.+?)\\[sp\\]");
	private static final Pattern STRIKE = Pattern.compile("\\[d\\](.+?)\\[d\\]");
	private static final Pattern LINK = Pattern.compile("\\[@:(.*?)(?:\\|(.*?))?\\]");
	private static final Pattern IMG = Pattern.compile("\\[!\\|(.*?)(?:\\|(.*?))?\\](.*?)\\[!\\]");
	private static final Pattern NOTE = Pattern.compile("\\[note\\|(.*?)(?:#(.*?))?\\]");
	private static final Pattern URL = Pattern.compile("https?://[^\\s<>\\[\\]|\"']+");
	private static final Pattern[] INLINE = { BOLD, ITALIC, UNDERLINE, SUB, SUP, STRIKE, LINK, IMG, NOTE, URL };

	private final ConversionStats stats;
	private final List<String> blocks = new ArrayList<String>();
	private final List<String> footnotes = new ArrayList<String>();

	private GliderToMarkdown(ConversionStats stats) {
		this.stats = stats;
	}

	/** 원문 하나를 바꾼다. 건수·경고는 stats에 더한다 */
	public static String convert(String source, ConversionStats stats) {
		return new GliderToMarkdown(stats).run(source == null ? "" : source);
	}

	private String run(String source) {
		String s = source.replace(String.valueOf(MARK), "").replace("\r\n", "\n").replace('\r', '\n');
		s = extractCode(s);
		s = extractGraphs(s);
		s = unwrapIgnored(s);
		String body = convertBody(s);
		body = resolve(body);
		StringBuilder out = new StringBuilder(body.trim());
		if (!footnotes.isEmpty()) {
			out.append("\n\n");
			for (int i = 0; i < footnotes.size(); i++) {
				out.append("[^").append(i + 1).append("]: ").append(footnotes.get(i)).append('\n');
			}
		}
		String md = out.toString().trim();
		return md.isEmpty() ? "" : md + "\n";
	}

	// ----- 블록: 코드·그래프·상자류

	private String token(String block) {
		blocks.add(block);
		return "\n" + MARK + "B" + (blocks.size() - 1) + MARK + "\n";
	}

	private String extractCode(String s) {
		Matcher m = SYNTAX.matcher(s);
		StringBuilder out = new StringBuilder();
		int last = 0;
		while (m.find()) {
			out.append(s, last, m.start());
			out.append(token(fence(unescapeCode(m.group(1)), "")));
			stats.tag("코드 블록");
			last = m.end();
		}
		return out.append(s.substring(last)).toString();
	}

	/**
	 * 옛 저장 경로(WikiServiceImpl → GliderTagPaserUtil.replaceHtmlToParsing)는 [syntax] 안의 <·>를 &lt;·&gt;로,
	 * $를 \$로 바꿔 원문에 저장했다(옛 화면에서는 원래 글자로 보였다). 코드 블록은 글자 그대로 보이므로 되돌린다
	 */
	static String unescapeCode(String code) {
		return code.replace("&lt;", "<").replace("&gt;", ">").replace("\\$", "$");
	}

	/** 펜스 코드 블록. 내용에 같은 길이 펜스가 있으면 더 길게 */
	static String fence(String content, String info) {
		String c = content;
		if (c.startsWith("\n")) {
			c = c.substring(1);
		}
		if (c.endsWith("\n")) {
			c = c.substring(0, c.length() - 1);
		}
		String f = "```";
		while (c.contains(f)) {
			f += "`";
		}
		return f + info + "\n" + c + "\n" + f;
	}

	private String extractGraphs(String s) {
		Matcher m = GRAPH.matcher(s);
		StringBuilder out = new StringBuilder();
		int last = 0;
		while (m.find()) {
			out.append(s, last, m.start());
			out.append(token(graph(m.group(1))));
			stats.tag("그래프");
			last = m.end();
		}
		return out.append(s.substring(last)).toString();
	}

	/** [%] 그래프 → Mermaid pie·xychart. 값이 없거나 종류를 모르면 chart 코드 블록으로 남긴다 */
	String graph(String body) {
		List<String> labels = new ArrayList<String>();
		List<String> values = new ArrayList<String>();
		Matcher item = GRAPH_ITEM.matcher(body);
		while (item.find()) {
			labels.add(item.group(2).trim().replace("\"", "'"));
			values.add(item.group(3));
		}
		boolean pie = GRAPH_PIE.matcher(body).find();
		boolean bar = GRAPH_BAR.matcher(body).find();
		if (labels.isEmpty() || (!pie && !bar)) {
			stats.warn("그래프를 Mermaid로 바꾸지 못해 chart 코드 블록으로 남김");
			stats.tag("그래프(코드 블록으로 남김)");
			return fence(body, "chart");
		}
		StringBuilder out = new StringBuilder();
		if (pie) {
			out.append("```mermaid\npie\n");
			for (int i = 0; i < labels.size(); i++) {
				out.append("    \"").append(labels.get(i)).append("\" : ").append(values.get(i)).append('\n');
			}
			out.append("```");
		}
		if (bar) {
			if (out.length() > 0) {
				out.append("\n\n");
			}
			out.append("```mermaid\nxychart\n    x-axis [");
			for (int i = 0; i < labels.size(); i++) {
				out.append(i > 0 ? ", " : "").append('"').append(labels.get(i)).append('"');
			}
			out.append("]\n    bar [").append(String.join(", ", values)).append("]\n```");
		}
		return out.toString();
	}

	private String unwrapIgnored(String s) {
		String prev;
		do {
			prev = s;
			for (String[] rule : IGNORED) {
				Matcher m = Pattern.compile(rule[1]).matcher(s);
				StringBuffer sb = new StringBuffer();
				while (m.find()) {
					stats.ignored(rule[0]);
					m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1)));
				}
				m.appendTail(sb);
				s = sb.toString();
			}
		} while (!s.equals(prev));
		return s;
	}

	/** 상자류를 바꾸고 [hr]를 자리 표시로 만든 뒤 줄 단위로 바꾼다. 상자 안도 이 함수로 바꾼다 */
	private String convertBody(String s) {
		s = extractContainers(s);
		Matcher hr = HR.matcher(s);
		StringBuilder out = new StringBuilder();
		int last = 0;
		while (hr.find()) {
			out.append(s, last, hr.start()).append(token("---"));
			stats.tag("가로줄");
			last = hr.end();
		}
		out.append(s.substring(last));
		return convertLines(out.toString());
	}

	private String extractContainers(String s) {
		while (true) {
			Matcher first = null;
			for (Pattern p : CONTAINERS) {
				Matcher m = p.matcher(s);
				if (m.find() && (first == null || m.start() < first.start())) {
					first = m;
				}
			}
			if (first == null) {
				return s;
			}
			String inner = resolve(convertBody(first.group(2))).trim();
			String header;
			Pattern p = first.pattern();
			if (p == ALERT) {
				header = "[!WARNING]";
				stats.tag("경고 상자");
			} else if (p == INFO) {
				header = "[!NOTE]";
				stats.tag("정보 상자");
			} else if (p == FIELD) {
				String title = first.group(1) == null ? "" : first.group(1).trim();
				header = title.isEmpty() ? null : "**" + inline(title, false, false) + "**";
				stats.tag("제목 상자");
			} else if (p == BOX) {
				header = null;
				stats.tag("상자");
				stats.ignored("상자 배경색");
			} else {
				header = null;
				stats.tag("들여쓰기");
			}
			s = s.substring(0, first.start()) + token(quote(header, inner)) + s.substring(first.end());
		}
	}

	/** 인용 블록(줄마다 "> "). header가 있으면 첫 줄 */
	private static String quote(String header, String inner) {
		StringBuilder out = new StringBuilder();
		if (header != null) {
			out.append("> ").append(header).append('\n');
			if (!header.startsWith("[!")) {
				out.append(">\n"); // 제목 상자의 제목 줄은 내용과 다른 문단으로(이어 쓰면 한 줄로 붙어 보인다)
			}
		}
		String[] lines = inner.isEmpty() ? new String[] { "" } : inner.split("\n", -1);
		for (int i = 0; i < lines.length; i++) {
			out.append(lines[i].isEmpty() ? ">" : "> " + lines[i]);
			if (i < lines.length - 1) {
				out.append('\n');
			}
		}
		return out.toString();
	}

	/** 자리 표시를 내용으로(안쪽 자리 표시까지) */
	private String resolve(String s) {
		String cur = s;
		for (int guard = 0; guard < 100; guard++) {
			Matcher m = TOKEN.matcher(cur);
			if (!m.find()) {
				return cur;
			}
			m.reset();
			StringBuffer sb = new StringBuffer();
			while (m.find()) {
				m.appendReplacement(sb, Matcher.quoteReplacement(blocks.get(Integer.parseInt(m.group(1)))));
			}
			m.appendTail(sb);
			cur = sb.toString();
		}
		return cur;
	}

	// ----- 줄 단위: 제목·표·목록·문단

	private String convertLines(String s) {
		String[] lines = s.split("\n", -1);
		List<String> out = new ArrayList<String>();
		List<String> para = new ArrayList<String>();
		List<String[]> table = new ArrayList<String[]>();
		boolean tableHasHead = false;
		List<String> list = new ArrayList<String>();
		for (String raw : lines) {
			String line = trimEnd(raw);
			Matcher head = TABLE_HEAD.matcher(line);
			Matcher row = TABLE_ROW.matcher(line);
			boolean isHead = head.matches();
			boolean isRow = !isHead && row.matches();
			if (!(isHead || isRow) && !table.isEmpty()) {
				out.add(table(table, tableHasHead));
				table.clear();
			}
			Matcher li = LIST.matcher(line);
			boolean isList = !(isHead || isRow) && li.matches();
			if (!isList && !list.isEmpty()) {
				out.add(String.join("\n", list));
				list.clear();
			}
			if (isHead || isRow) {
				flush(out, para);
				if (table.isEmpty()) {
					tableHasHead = isHead;
					if (!isHead) {
						stats.tag("표(머리 줄 없음 → 빈 머리 줄)");
					}
					stats.tag("표");
				}
				table.add(cells(isHead ? head.group(1) : row.group(1), isHead ? "\\|\\|" : "\\|"));
				continue;
			}
			if (isList) {
				flush(out, para);
				String marker = li.group(1);
				int depth = marker.length() - 1;
				String bullet = marker.charAt(0) == '#' ? "- " : "1. ";
				StringBuilder item = new StringBuilder();
				for (int i = 1; i < depth; i++) {
					item.append("    ");
				}
				item.append(bullet).append(inline(li.group(2).trim(), false, false));
				list.add(item.toString());
				stats.tag(marker.charAt(0) == '#' ? "글머리 목록" : "번호 목록");
				continue;
			}
			if (line.trim().isEmpty()) {
				flush(out, para);
				continue;
			}
			Matcher tokenLine = TOKEN_LINE.matcher(line);
			if (tokenLine.matches()) {
				flush(out, para);
				// trim()은 NUL(자리 표시)도 지우므로 다시 만든다
				out.add(MARK + "B" + tokenLine.group(1) + MARK);
				continue;
			}
			Matcher h = HEADING.matcher(line);
			if (h.matches()) {
				flush(out, para);
				int level = Integer.parseInt(h.group(1));
				out.add(repeat('#', level) + " " + inline(h.group(2).trim(), false, false));
				stats.tag("제목");
				continue;
			}
			para.add(inline(line.trim(), true, false));
		}
		if (!table.isEmpty()) {
			out.add(table(table, tableHasHead));
		}
		if (!list.isEmpty()) {
			out.add(String.join("\n", list));
		}
		flush(out, para);
		return String.join("\n\n", out);
	}

	/** 문단: 옛 화면은 줄마다 <br>이었으므로 줄 끝에 하드 브레이크(\) */
	private static void flush(List<String> out, List<String> para) {
		if (para.isEmpty()) {
			return;
		}
		StringBuilder p = new StringBuilder();
		for (int i = 0; i < para.size(); i++) {
			p.append(para.get(i));
			if (i < para.size() - 1) {
				p.append("\\\n");
			}
		}
		out.add(p.toString());
		para.clear();
	}

	private String[] cells(String inner, String separator) {
		String[] raw = inner.split(separator, -1);
		String[] cells = new String[raw.length];
		for (int i = 0; i < raw.length; i++) {
			String c = raw[i];
			Matcher span = CELL_SPAN.matcher(c);
			if (span.matches()) {
				c = span.group(1);
				stats.ignored("표 칸 병합");
			}
			cells[i] = inline(c.trim(), false, true);
		}
		return cells;
	}

	private static String table(List<String[]> rows, boolean hasHead) {
		int cols = 0;
		for (String[] r : rows) {
			cols = Math.max(cols, r.length);
		}
		List<String[]> body = new ArrayList<String[]>(rows);
		String[] head = hasHead ? body.remove(0) : new String[cols];
		StringBuilder out = new StringBuilder();
		out.append(row(head, cols)).append('\n');
		out.append('|');
		for (int i = 0; i < cols; i++) {
			out.append(" --- |");
		}
		for (String[] r : body) {
			out.append('\n').append(row(r, cols));
		}
		return out.toString();
	}

	private static String row(String[] cells, int cols) {
		StringBuilder out = new StringBuilder("|");
		for (int i = 0; i < cols; i++) {
			String c = i < cells.length && cells[i] != null ? cells[i] : "";
			out.append(' ').append(c).append(" |");
		}
		return out.toString();
	}

	// ----- 줄 안: 글자 서식·링크·이미지·각주

	/**
	 * 줄 하나(또는 표 칸)를 바꾼다. 태그가 아닌 글자는 이스케이프한다.
	 * lineStart면 맨 앞의 블록 문법(제목·인용·목록 표시)도 이스케이프한다.
	 */
	String inline(String text, boolean lineStart, boolean inTable) {
		StringBuilder out = new StringBuilder();
		int pos = 0;
		boolean atStart = lineStart;
		while (pos < text.length()) {
			Matcher first = null;
			for (Pattern p : INLINE) {
				Matcher m = p.matcher(text);
				if (m.find(pos) && (first == null || m.start() < first.start())) {
					first = m;
				}
			}
			if (first == null) {
				break;
			}
			if (first.start() > pos) {
				out.append(escape(text.substring(pos, first.start()), atStart, inTable));
			}
			atStart = false;
			out.append(tag(first, inTable));
			pos = first.end();
		}
		if (pos < text.length()) {
			out.append(escape(text.substring(pos), atStart, inTable));
		}
		return out.toString();
	}

	private String tag(Matcher m, boolean inTable) {
		Pattern p = m.pattern();
		if (p == BOLD) {
			stats.tag("굵게");
			return "**" + inline(m.group(1), false, inTable) + "**";
		}
		if (p == ITALIC) {
			stats.tag("기울임");
			return "*" + inline(m.group(1), false, inTable) + "*";
		}
		if (p == UNDERLINE) {
			stats.tag("밑줄");
			return "<u>" + inline(m.group(1), false, inTable) + "</u>";
		}
		if (p == SUB) {
			stats.tag("아래 첨자");
			return "<sub>" + inline(m.group(1), false, inTable) + "</sub>";
		}
		if (p == SUP) {
			stats.tag("위 첨자");
			return "<sup>" + inline(m.group(1), false, inTable) + "</sup>";
		}
		if (p == STRIKE) {
			stats.tag("취소선");
			return "~~" + inline(m.group(1), false, inTable) + "~~";
		}
		if (p == LINK) {
			stats.tag("링크");
			String url = m.group(1).trim();
			String title = m.group(2) == null ? "" : m.group(2).trim();
			if (title.isEmpty()) {
				return URL.matcher(url).matches() ? "<" + url + ">" : "[" + escape(url, false, inTable) + "](" + destination(url) + ")";
			}
			return "[" + inline(title, false, inTable) + "](" + destination(url) + ")";
		}
		if (p == IMG) {
			stats.tag("이미지");
			if (m.group(3) != null && !m.group(3).trim().isEmpty()) {
				stats.ignored("이미지 크기");
			}
			String alt = m.group(2) == null ? "" : m.group(2).trim();
			return "![" + escape(alt, false, inTable) + "](" + destination(m.group(1).trim()) + ")";
		}
		if (p == NOTE) {
			stats.tag("각주");
			String text = m.group(1);
			String desc = m.group(2) == null || m.group(2).isEmpty() ? text : m.group(2);
			footnotes.add(inline(desc.trim(), false, false));
			return inline(text, false, inTable) + "[^" + footnotes.size() + "]";
		}
		// 글자 속 주소: 이스케이프하지 않는다(자동 링크가 된다)
		return m.group();
	}

	/** 링크 주소. 공백·괄호가 있으면 꺾쇠로 감싼다 */
	private static String destination(String url) {
		if (url.matches(".*[\\s()<>].*")) {
			return "<" + url.replace("<", "%3C").replace(">", "%3E") + ">";
		}
		return url;
	}

	/** 마크다운 문법 글자를 이스케이프한다. 원문의 HTML(<, &)은 그대로 둔다(새니타이저가 거른다) */
	static String escape(String text, boolean lineStart, boolean inTable) {
		StringBuilder out = new StringBuilder(text.length() + 8);
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			switch (c) {
			case '\\':
			case '`':
			case '*':
			case '_':
			case '[':
			case ']':
			case '~':
				out.append('\\').append(c);
				break;
			case '|':
				out.append(inTable ? "\\|" : "|");
				break;
			default:
				out.append(c);
			}
		}
		String s = out.toString();
		if (lineStart) {
			s = s.replaceFirst("^\\s+", "");
			if (s.matches("^[#>+=-].*")) {
				s = "\\" + s;
			} else {
				s = s.replaceFirst("^(\\d+)([.)])", "$1\\\\$2");
			}
		}
		return s;
	}

	private static String trimEnd(String s) {
		int end = s.length();
		while (end > 0 && Character.isWhitespace(s.charAt(end - 1))) {
			end--;
		}
		return s.substring(0, end);
	}

	private static String repeat(char c, int n) {
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < n; i++) {
			b.append(c);
		}
		return b.toString();
	}
}
