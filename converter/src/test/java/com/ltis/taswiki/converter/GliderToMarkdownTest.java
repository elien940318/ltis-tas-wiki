package com.ltis.taswiki.converter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;

/** 옛 위키 태그 → 마크다운 (R-017, sdd 33). 옛 원문은 CRLF로 저장되어 있다 */
public class GliderToMarkdownTest {

	private static String md(String glider) {
		return GliderToMarkdown.convert(glider, new ConversionStats());
	}

	@Test
	public void 글자_서식() {
		assertEquals("**굵게** *기울임* <u>밑줄</u> ~~취소~~ <sup>위</sup> <sub>아래</sub>\n",
				md("**굵게** //기울임// __밑줄__ [d]취소[d] [sp]위[sp] [sb]아래[sb]"));
		assertEquals("**굵은 *기울임***\n", md("**굵은 //기울임//**"));
	}

	@Test
	public void 주소의_두_빗금은_기울임이_아니다() {
		assertEquals("주소 http://a.com//b/c 와 *기울임*\n", md("주소 http://a.com//b/c 와 //기울임//"));
	}

	@Test
	public void 링크와_이미지_주소는_그대로() {
		ConversionStats stats = new ConversionStats();
		String out = GliderToMarkdown.convert("[@:http://x.com/a_b|사이트] [@:https://y.com] [!|/resource/real/1/20261124/a.png|그림][!s|100|50][!]", stats);
		assertEquals("[사이트](http://x.com/a_b) <https://y.com> ![그림](/resource/real/1/20261124/a.png)\n", out);
		assertEquals(Integer.valueOf(1), stats.getIgnored().get("이미지 크기"));
	}

	@Test
	public void 제목과_목록() {
		assertEquals("# 제목\n\n## 소제목\n\n- 하나\n    - 둘\n        - 셋\n1. 첫째\n    1. 둘째\n",
				md("h1. 제목\r\nh2.소제목\r\n##하나\r\n### 둘\r\n####셋\r\n--첫째\r\n---둘째"));
	}

	@Test
	public void 표_머리_줄과_병합() {
		ConversionStats stats = new ConversionStats();
		assertEquals("| 이름 | 값 |\n| --- | --- |\n| 가 | 1 |\n| 나 | **2** |\n",
				GliderToMarkdown.convert("||이름||값||\r\n|가|1|\r\n|row:2#나|**2**|", stats));
		assertEquals(Integer.valueOf(1), stats.getIgnored().get("표 칸 병합"));
		// 머리 줄이 없으면 빈 머리 줄
		assertEquals("|  |  |\n| --- | --- |\n| 가 | 1 |\n", md("|가|1|"));
	}

	@Test
	public void 상자류는_알림_블록과_인용() {
		assertEquals("> [!WARNING]\n> 조심\n", md("[alert]조심[alert]"));
		assertEquals("> [!NOTE]\n> 참고\\\n> 둘째 줄\n", md("[info]참고\r\n둘째 줄[info]"));
		assertEquals("> **제목**\n>\n> 내용\n", md("[field|제목]내용[field]"));
		assertEquals("> 인용\n", md("[t]인용[t]"));
		assertEquals("> 상자\n", md("[box|eeeeee]상자[box]"));
		assertEquals("앞\n\n> [!WARNING]\n> 안의 **굵게**\n\n뒤\n", md("앞[alert]안의 **굵게**[alert]뒤"));
	}

	@Test
	public void 코드는_원문_그대로() {
		assertEquals("```\nif (a < b) { **x** } // y //\n```\n", md("[syntax]if (a < b) { **x** } // y //[syntax]"));
		assertEquals("````\na ``` b\n````\n", md("[syntax]a ``` b[syntax]"));
		// 옛 저장 경로가 코드 안을 이스케이프해 저장한 것(&lt; &gt; \$)은 원래 글자로
		assertEquals("```\nif (a < b && c > d) { $x }\n```\n", md("[syntax]if (a &lt; b && c &gt; d) { \\$x }[syntax]"));
		assertEquals("> [!NOTE]\n> ```\n> code\n> ```\n", md("[info][syntax]code[syntax][info]"));
	}

	@Test
	public void 각주() {
		assertEquals("본문용어[^1] 그리고 둘[^2]\n\n[^1]: 설명\n[^2]: 둘\n", md("본문[note|용어#설명] 그리고 [note|둘]"));
	}

	@Test
	public void 그래프는_Mermaid() {
		assertEquals("```mermaid\npie\n    \"가\" : 10\n    \"나\" : 20.5\n```\n", md("[%]\r\n['가',10],\r\n[나, 20.5],\r\npie[g1]\r\n[%]"));
		assertEquals("```mermaid\nxychart\n    x-axis [\"가\", \"나\"]\n    bar [1, 2]\n```\n", md("[%]\r\n[가,1],\r\n[나,2],\r\nbar[g1]\r\n[%]"));
		ConversionStats stats = new ConversionStats();
		assertEquals("```chart\n알 수 없음\n```\n", GliderToMarkdown.convert("[%]알 수 없음[%]", stats));
		assertEquals(1, stats.getWarnings().size());
	}

	@Test
	public void 대응_없는_서식은_글자만() {
		ConversionStats stats = new ConversionStats();
		assertEquals("빨강 가운데 큰 [글꼴]\n",
				GliderToMarkdown.convert("[color|ff0000]빨강[color] [align:center]가운데[align] [size|20]큰[size] [font|굴림][bg|ffff00][글꼴][bg][font]", stats)
						.replace("\\[글꼴\\]", "[글꼴]"));
		assertEquals(Integer.valueOf(1), stats.getIgnored().get("색"));
		assertEquals(Integer.valueOf(1), stats.getIgnored().get("정렬"));
		assertEquals(Integer.valueOf(1), stats.getIgnored().get("배경색"));
	}

	@Test
	public void 마크다운_문법_글자는_이스케이프() {
		assertEquals("\\# 제목 아님\\\n\\> 인용 아님\\\n1\\. 번호 아님\\\n\\- 목록 아님\\\na\\_b \\*c\\* \\[d\\] \\`e\\` \\~f\n",
				md("# 제목 아님\r\n> 인용 아님\r\n1. 번호 아님\r\n- 목록 아님\r\na_b *c* [d] `e` ~f"));
	}

	@Test
	public void 줄바꿈은_하드_브레이크_빈_줄은_문단() {
		assertEquals("첫 줄\\\n둘째 줄\n\n새 문단\n", md("첫 줄\r\n둘째 줄\r\n\r\n\r\n새 문단"));
		assertEquals("위\n\n---\n\n아래\n", md("위[hr]아래"));
		assertEquals("", md(""));
		assertEquals("", md(null));
	}

	@Test
	public void 변환한_원문을_앱_렌더러로_그리면() {
		String glider = "h1. 개요\r\n**굵게** __밑줄__ [sp]1[sp]\r\n||이름||값||\r\n|가|1|\r\n##목록\r\n[alert]조심[alert]\r\n"
				+ "[%]\r\n[가,1],\r\npie[g]\r\n[%]\r\n본문[note|용어#설명]\r\n<script>alert(1)</script> <b onclick=\"x()\">b</b>";
		String html = new MarkdownRenderer().render(md(glider)).getHtml();
		assertTrue(html, html.contains("<h1"));
		assertTrue(html, html.contains("<strong>굵게</strong>"));
		assertTrue(html, html.contains("<u>밑줄</u>"));
		assertTrue(html, html.contains("<sup>1</sup>"));
		assertTrue(html, html.contains("<table>"));
		assertTrue(html, html.contains("<ul>"));
		assertTrue(html, html.contains("markdown-alert-warning"));
		assertTrue(html, html.contains("language-mermaid"));
		assertTrue(html, html.contains("footnote"));
		assertFalse(html, html.contains("<script"));
		assertFalse(html, html.contains("onclick"));
	}
}
