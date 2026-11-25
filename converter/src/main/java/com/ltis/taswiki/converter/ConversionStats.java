package com.ltis.taswiki.converter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 변환 건수와 경고. 문서 하나에 하나를 쓰고, 보고서가 합친다 */
public final class ConversionStats {

	private final Map<String, Integer> tags = new TreeMap<String, Integer>();
	private final Map<String, Integer> ignored = new TreeMap<String, Integer>();
	private final List<String> warnings = new ArrayList<String>();

	/** 바꾼 문법 */
	public void tag(String name) {
		tags.merge(name, 1, Integer::sum);
	}

	/** 대응 문법이 없어 버린 서식(글자는 남김) */
	public void ignored(String name) {
		ignored.merge(name, 1, Integer::sum);
	}

	public void warn(String message) {
		warnings.add(message);
	}

	public Map<String, Integer> getTags() {
		return Collections.unmodifiableMap(tags);
	}

	public Map<String, Integer> getIgnored() {
		return Collections.unmodifiableMap(ignored);
	}

	public List<String> getWarnings() {
		return Collections.unmodifiableList(warnings);
	}

	public void addAll(ConversionStats other) {
		other.tags.forEach((k, v) -> tags.merge(k, v, Integer::sum));
		other.ignored.forEach((k, v) -> ignored.merge(k, v, Integer::sum));
	}
}
