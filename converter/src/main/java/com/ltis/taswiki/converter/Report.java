package com.ltis.taswiki.converter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.ltis.taswiki.converter.ConverterMain.Row;
import com.ltis.taswiki.converter.ConverterMain.Target;

/** 변환기 보고서(글자). 대상별 건수, 문법별 건수, 무시한 서식, 문서별 경고·건너뜀·실패 */
final class Report {

	private final String command;
	private final Set<Target> targets;
	private final Integer onlyWiki;
	private final Map<Target, int[]> counts = new EnumMap<Target, int[]>(Target.class); // 처리, 건너뜀, 실패
	private final ConversionStats total = new ConversionStats();
	private final List<String> lines = new ArrayList<String>();
	private int failed;

	Report(String command, Set<Target> targets, Integer onlyWiki) {
		this.command = command;
		this.targets = targets;
		this.onlyWiki = onlyWiki;
		for (Target t : Target.values()) {
			counts.put(t, new int[3]);
		}
	}

	int failed() {
		return failed;
	}

	void converted(Target t, Row row, ConversionStats stats, boolean written) {
		counts.get(t)[0]++;
		total.addAll(stats);
		for (String w : stats.getWarnings()) {
			lines.add("경고 " + label(t, row) + ": " + w);
		}
	}

	void restored(Target t, Row row) {
		counts.get(t)[0]++;
	}

	void skip(Target t, Row row, String reason) {
		counts.get(t)[1]++;
		lines.add("건너뜀 " + label(t, row) + ": " + reason);
	}

	void fail(Target t, Row row, String reason, ConversionStats stats) {
		counts.get(t)[2]++;
		failed++;
		lines.add("실패 " + label(t, row) + ": " + reason);
	}

	private static String label(Target t, Row row) {
		switch (t) {
		case WIKI:
			return "위키 " + row.wikiIdx + (row.revision != null ? " 리비전 " + row.revision : "") + title(row);
		case BAK:
			return "리비전 백업 " + row.key + " (위키 " + row.wikiIdx + (row.revision != null ? " 리비전 " + row.revision : "") + ")" + title(row);
		default:
			return "템플릿 " + row.key + title(row);
		}
	}

	private static String title(Row row) {
		return row.title == null ? "" : " \"" + row.title + "\"";
	}

	String render() {
		StringBuilder out = new StringBuilder();
		String verb = "restore".equals(command) ? "되돌림" : "report".equals(command) ? "변환 가능(시험 실행, DB는 그대로)" : "변환";
		out.append("== 옛 위키 변환기 ").append(command).append(" (").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
				.append(")\n");
		out.append("대상: ").append(targets).append(onlyWiki != null ? ", 위키 " + onlyWiki : "").append('\n');
		for (Target t : targets) {
			int[] c = counts.get(t);
			out.append(String.format("%s(%s): %s %d, 건너뜀 %d, 실패 %d%n", t.name(), t.table, verb, c[0], c[1], c[2]));
		}
		if (!"restore".equals(command)) {
			out.append("== 바꾼 문법\n");
			append(out, total.getTags());
			out.append("== 무시한 서식(글자는 남김)\n");
			append(out, total.getIgnored());
		}
		out.append("== 문서별(").append(lines.size()).append(")\n");
		for (String l : lines) {
			out.append(l).append('\n');
		}
		out.append("합계: 실패 ").append(failed).append('\n');
		return out.toString();
	}

	private static void append(StringBuilder out, Map<String, Integer> map) {
		if (map.isEmpty()) {
			out.append("(없음)\n");
		}
		map.forEach((k, v) -> out.append(k).append(' ').append(v).append('\n'));
	}
}
