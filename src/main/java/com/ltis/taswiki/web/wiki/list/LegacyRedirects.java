package com.ltis.taswiki.web.wiki.list;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/**
 * 옛 목록 주소(JSP 헤더 검색창, 태그 구름 링크, 메뉴)를 React 화면 주소로 바꾼다 (34-wiki-list-screens).
 * 값은 UTF-8 퍼센트 인코딩한다(공백은 %20). 빈 값이면 값 없는 화면으로.
 */
public final class LegacyRedirects {

	private LegacyRedirects() {
	}

	/** GET /search?qry=X → /app/search?q=X */
	public static String search(String qry) {
		return withParam("/app/search", "q", qry);
	}

	/** GET /space/tag/{태그} → /app/tags?tag=태그 */
	public static String tag(String tag) {
		return withParam("/app/tags", "tag", tag);
	}

	static String withParam(String path, String name, String value) {
		String v = value == null ? "" : value.trim();
		if (v.isEmpty()) {
			return "redirect:" + path;
		}
		return "redirect:" + path + "?" + name + "=" + encode(v);
	}

	static String encode(String value) {
		try {
			return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
		} catch (UnsupportedEncodingException e) {
			throw new IllegalStateException(e);
		}
	}
}
