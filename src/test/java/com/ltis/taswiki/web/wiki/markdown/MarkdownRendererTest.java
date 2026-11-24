package com.ltis.taswiki.web.wiki.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

/**
 * 마크다운 렌더링과 새니타이저 (R-016 8단계).
 * 결과 HTML의 모양을 고정해 허용 목록이 필요한 속성을 지우거나 위험한 값을 통과시키지 않는지 본다.
 */
public class MarkdownRendererTest {

	private final MarkdownRenderer renderer = new MarkdownRenderer();

	private String html(String markdown) {
		return renderer.render(markdown).getHtml();
	}

	@Test
	public void gfm_표_취소선_작업목록_자동링크() {
		String out = html("| 이름 | 값 |\n|:---|---:|\n| a | 1 |\n\n~~지움~~\n\n- [x] 끝남\n- [ ] 남음\n\nhttps://example.com/a 를 보라");
		assertTrue(out, out.contains("<table>"));
		assertTrue(out, out.contains("<th") && out.contains("이름"));
		assertTrue(out, out.matches("(?s).*<th[^>]*(align=\"left\"|text-align:\\s*left)[^>]*>.*"));
		assertTrue(out, out.contains("<del>지움</del>"));
		assertTrue(out, out.contains("class=\"task-list-item\""));
		assertTrue(out, out.matches("(?s).*<input[^>]*type=\"checkbox\"[^>]*checked[^>]*>.*"));
		assertTrue(out, out.contains("<a href=\"https://example.com/a\" rel=\"nofollow noopener\">"));
	}

	@Test
	public void 제목_id와_목록() {
		RenderedMarkdown r = renderer.render("# 개요\n\n## Install **guide**\n\n본문");
		assertEquals(2, r.getHeadings().size());
		assertEquals(1, r.getHeadings().get(0).getLevel());
		assertEquals("개요", r.getHeadings().get(0).getText());
		assertEquals("Install guide", r.getHeadings().get(1).getText());
		for (RenderedMarkdown.Heading h : r.getHeadings()) {
			assertFalse(h.getId().isEmpty());
			assertTrue(r.getHtml(), r.getHtml().contains("id=\"" + h.getId() + "\""));
		}
	}

	@Test
	public void 알림_블록() {
		String out = html("> [!WARNING]\n> 조심하세요\n\n> 그냥 인용");
		assertTrue(out, out.contains("<div class=\"markdown-alert markdown-alert-warning\">"));
		assertTrue(out, out.contains("<p class=\"markdown-alert-title\">경고</p>"));
		assertTrue(out, out.contains("조심하세요"));
		assertFalse(out, out.contains("[!WARNING]"));
		assertTrue(out, out.contains("<blockquote>"));
		assertTrue(out, out.contains("그냥 인용"));
	}

	@Test
	public void 각주와_링크_추출() {
		RenderedMarkdown r = renderer.render("본문[^1]과 [사이트](https://a.example/x)와 [안쪽](#개요), 다시 [사이트](https://a.example/x)\n\n[^1]: 각주 설명");
		assertEquals(1, r.getFootnotes().size());
		assertEquals("1", r.getFootnotes().get(0).getLabel());
		assertEquals("각주 설명", r.getFootnotes().get(0).getText());
		assertEquals(1, r.getLinks().size());
		assertEquals("https://a.example/x", r.getLinks().get(0).getUrl());
		assertEquals("사이트", r.getLinks().get(0).getText());
		String out = r.getHtml();
		assertTrue(out, out.contains("class=\"footnote-ref\""));
		assertTrue(out, out.contains("class=\"footnotes\""));
		assertTrue(out, out.contains("href=\"#fn-1\""));
	}

	@Test
	public void 링크_목록에는_안전한_주소만() {
		RenderedMarkdown r = renderer.render("[a](javascript:alert(1)) [b](JavaScript:x) [c](data:text/html,x) [d](vbscript:x)"
				+ " [e](&#106;avascript:x) [f](/wiki/1) [g](mailto:a@b.c) [h](https://h.example) [i](page.md) [j](a/b:c)");
		StringBuilder urls = new StringBuilder();
		for (RenderedMarkdown.Link l : r.getLinks()) {
			urls.append(l.getUrl()).append(' ');
		}
		assertEquals("/wiki/1 mailto:a@b.c https://h.example page.md a/b:c ", urls.toString());
	}

	@Test
	public void mermaid는_코드블록_그대로() {
		RenderedMarkdown r = renderer.render("```mermaid\ngraph TD\n  A-->B\n```\n\n```java\nint a = 1 < 2;\n```");
		assertEquals(1, r.getMermaidCount());
		assertTrue(r.getHtml(), r.getHtml().contains("<code class=\"language-mermaid\">"));
		assertTrue(r.getHtml(), r.getHtml().contains("A--&gt;B"));
		assertTrue(r.getHtml(), r.getHtml().contains("<code class=\"language-java\">"));
		assertTrue(r.getHtml(), r.getHtml().contains("1 &lt; 2"));
	}

	@Test
	public void 허용한_원문_HTML만_남는다() {
		String out = html("x<sup>2</sup> H<sub>2</sub>O <u>밑줄</u> <span style=\"color:red\" class=\"evil\">빨강</span>");
		assertTrue(out, out.contains("<sup>2</sup>"));
		assertTrue(out, out.contains("<sub>2</sub>"));
		assertTrue(out, out.contains("<u>밑줄</u>"));
		assertFalse(out, out.contains("color"));
		assertFalse(out, out.contains("evil"));
	}

	@Test
	public void xss_입력은_지워진다() {
		String[] attacks = {
				"<script>alert(1)</script>",
				"<img src=x onerror=alert(1)>",
				"[클릭](javascript:alert(1))",
				"![그림](javascript:alert(1))",
				"<a href=\"javascript:alert(1)\">a</a>",
				"<iframe src=\"https://evil.example\"></iframe>",
				"<div onclick=\"alert(1)\">d</div>",
				"<svg onload=alert(1)>",
				"<a href=\"data:text/html;base64,PHNjcmlwdD4=\">d</a>",
				"<p style=\"background:url(javascript:alert(1))\">s</p>",
				"<form action=\"/logout\" method=\"post\"><button>b</button></form>",
				"<h1 id=\"x\" onmouseover=\"alert(1)\">h</h1>",
				"<object data=\"x\"></object><embed src=\"x\">",
				"<style>body{display:none}</style>",
		};
		for (String attack : attacks) {
			String out = html(attack).toLowerCase();
			for (String bad : new String[] { "<script", "onerror", "javascript:", "<iframe", "onclick", "<svg", "onload",
					"data:text", "background", "<form", "<button", "onmouseover", "<object", "<embed", "<style" }) {
				if (out.contains(bad)) {
					fail("[" + attack + "] → " + out);
				}
			}
		}
	}

	@Test
	public void 빈_문서와_null() {
		assertEquals("", renderer.render(null).getHtml().trim());
		assertEquals("", renderer.render("").getHtml().trim());
	}

	@Test(expected = MarkdownTooLongException.class)
	public void 너무_긴_문서() {
		StringBuilder sb = new StringBuilder();
		while (sb.length() <= MarkdownRenderer.MAX_LENGTH) {
			sb.append("0123456789");
		}
		renderer.render(sb.toString());
	}
}
