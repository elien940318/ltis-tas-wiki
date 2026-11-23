/**
 * @FileName  : GliderWikiFunctions.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 13.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.framework.util;

import java.io.UnsupportedEncodingException;

import org.springframework.web.util.UriUtils;

/**
 * 공통으로 사용하는 함수를 정의한다.
 * @author bluepoet
 *
 */
public class GliderWikiFunctions {
	public static final String DEFAULT_CHAR_ENCODING = "utf-8";

	public static String urlEncode(String string) {
		String encoded;
		try {
			encoded = UriUtils.encodeFragment(string, DEFAULT_CHAR_ENCODING);
		} catch (UnsupportedEncodingException e) {
			throw new IllegalArgumentException(e.getMessage(), e);
		}
		return encoded;
	}

	/**
	 * R-025: JS 문자열 리터럴('…' 또는 "…") 안에 넣을 값을 이스케이프한다. JSP에서 {@code gf:js(값)}으로 쓴다.
	 * 따옴표·역슬래시·줄바꿈과 HTML 특수 문자(&lt; &gt; &amp;)·슬래시를 바꿔서,
	 * {@code <script>} 안과 {@code onclick="…"}·{@code href="javascript:…"} 속성 안 모두에서 안전하다.
	 */
	public static String escapeJs(String value) {
		if (value == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(value.length() + 16);
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
			case '\\': sb.append("\\\\"); break;
			case '\n': sb.append("\\n"); break;
			case '\r': sb.append("\\r"); break;
			case '\t': sb.append("\\t"); break;
			case '\'': case '"': case '<': case '>': case '&': case '/': case '=': case '`':
			case ' ': case ' ':
				sb.append(String.format("\\u%04x", (int) c));
				break;
			default:
				if (c < 0x20) {
					sb.append(String.format("\\u%04x", (int) c));
				} else {
					sb.append(c);
				}
			}
		}
		return sb.toString();
	}
}
