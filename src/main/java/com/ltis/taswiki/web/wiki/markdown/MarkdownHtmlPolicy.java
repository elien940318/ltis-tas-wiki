package com.ltis.taswiki.web.wiki.markdown;

import java.util.Arrays;
import java.util.regex.Pattern;

import org.owasp.html.CssSchema;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;

/**
 * 마크다운 렌더링 결과에 쓰는 HTML 허용 목록 (R-016 8단계, R-025).
 * 목록에 없는 태그·속성은 지운다(스크립트, 이벤트 속성, javascript: 주소, iframe, 임의 스타일·클래스 등).
 * 허용 목록을 넓힐 때는 MarkdownRendererTest의 XSS 사례를 함께 늘린다.
 */
final class MarkdownHtmlPolicy {

	/** 렌더러가 만드는 클래스만(작업 목록, 알림 블록, 각주, 코드 언어) */
	private static final Pattern CLASS_VALUE = Pattern.compile(
			"task-list-item|task-list-item-checkbox"
			+ "|markdown-alert markdown-alert-(?:note|tip|important|warning|caution)|markdown-alert-title"
			+ "|footnotes|footnote-ref|footnote-backref"
			+ "|language-[A-Za-z0-9_+#.-]{1,40}");

	/** 제목·각주 id. 글자·숫자·-·_ 만 */
	private static final Pattern ID_VALUE = Pattern.compile("[\\p{L}\\p{N}_-]{1,200}");

	private static final Pattern ALIGN_VALUE = Pattern.compile("left|center|right");

	static final PolicyFactory POLICY = new HtmlPolicyBuilder()
			.allowElements("p", "br", "hr", "blockquote", "pre", "code",
					"h1", "h2", "h3", "h4", "h5", "h6",
					"ul", "ol", "li",
					"strong", "b", "em", "i", "del", "s", "sup", "sub", "u",
					"table", "thead", "tbody", "tr", "th", "td",
					"a", "img", "div", "span", "input", "details", "summary")
			.allowAttributes("id").matching(ID_VALUE).onElements("h1", "h2", "h3", "h4", "h5", "h6", "sup", "li")
			.allowAttributes("class").matching(CLASS_VALUE).onElements("code", "li", "input", "div", "p", "a")
			.allowAttributes("align").matching(ALIGN_VALUE).onElements("th", "td")
			.allowAttributes("start").matching(Pattern.compile("[0-9]{1,6}")).onElements("ol")
			// 작업 목록 체크박스(읽기 전용)
			.allowAttributes("type").matching(Pattern.compile("checkbox")).onElements("input")
			.allowAttributes("checked", "disabled", "readonly").onElements("input")
			// 링크·이미지: http·https·mailto와 상대 주소
			.allowUrlProtocols("http", "https", "mailto")
			.allowAttributes("href", "title").onElements("a")
			.requireRelsOnLinks("nofollow", "noopener")
			.allowAttributes("src", "alt", "title").onElements("img")
			// 표 칸 정렬(flexmark가 style로 낼 때)
			.allowStyling(CssSchema.withProperties(Arrays.asList("text-align")))
			.allowAttributes("open").onElements("details")
			.toFactory();

	private MarkdownHtmlPolicy() {
	}

	static String sanitize(String html) {
		return POLICY.sanitize(html);
	}
}
