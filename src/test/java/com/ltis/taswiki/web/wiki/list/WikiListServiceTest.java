package com.ltis.taswiki.web.wiki.list;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.WikiListItemVo;

/** 검색어 검사, LIKE 이스케이프, 결과 자르기, 옛 주소 이동 (34-wiki-list-screens) */
public class WikiListServiceTest {

	@Test
	public void 검색어는_앞뒤_공백을_빼고_1자에서_100자() {
		assertEquals("회의록", WikiListService.cleanQuery("  회의록 ", "검색어"));
		assertBadRequest(null);
		assertBadRequest("   ");
		StringBuilder max = new StringBuilder();
		for (int i = 0; i < WikiListService.QUERY_MAX; i++) {
			max.append('가');
		}
		assertEquals(max.toString(), WikiListService.cleanQuery(max.toString(), "검색어"));
		assertBadRequest(max.toString() + "가");
	}

	@Test
	public void LIKE_특수_문자는_글자_그대로_찾는다() {
		assertEquals("%회의%", WikiListService.likePattern("회의"));
		assertEquals("%100\\%%", WikiListService.likePattern("100%"));
		assertEquals("%a\\_b%", WikiListService.likePattern("a_b"));
		assertEquals("%c:\\\\temp%", WikiListService.likePattern("c:\\temp"));
		assertEquals("%'\"<i>%", WikiListService.likePattern("'\"<i>")); // 따옴표는 바인딩 값이라 그대로
	}

	@Test
	public void 결과는_최대_건수로_자르고_더_있는지_알린다() {
		WikiListService.SearchResult exact = WikiListService.SearchResult.of("q", rows(3), 3);
		assertEquals(3, exact.getItems().size());
		assertFalse(exact.isTruncated());

		WikiListService.SearchResult more = WikiListService.SearchResult.of("q", rows(4), 3);
		assertEquals(3, more.getItems().size());
		assertTrue(more.isTruncated());
		assertEquals(Integer.valueOf(0), more.getItems().get(0).getWikiIdx());
	}

	@Test
	public void 옛_검색_키워드_주소는_인코딩해서_React로() {
		assertEquals("redirect:/app/search?q=%ED%9A%8C%EC%9D%98%20%EB%A1%9D", LegacyRedirects.search("회의 록"));
		assertEquals("redirect:/app/search?q=a%26b%3Dc%25", LegacyRedirects.search("a&b=c%"));
		assertEquals("redirect:/app/search", LegacyRedirects.search(null));
		assertEquals("redirect:/app/search", LegacyRedirects.search("  "));
		assertEquals("redirect:/app/tags?tag=c%2B%2B%2Fstl", LegacyRedirects.tag("c++/stl"));
		assertEquals("redirect:/app/tags?tag=%7Bx%7D", LegacyRedirects.tag("{x}")); // 중괄호가 주소 템플릿 변수로 읽히지 않게
	}

	private static void assertBadRequest(String value) {
		try {
			WikiListService.cleanQuery(value, "검색어");
			fail("400이어야 함: " + value);
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	private static List<WikiListItemVo> rows(int n) {
		List<WikiListItemVo> list = new ArrayList<WikiListItemVo>();
		for (int i = 0; i < n; i++) {
			WikiListItemVo vo = new WikiListItemVo();
			vo.setWikiIdx(i);
			list.add(vo);
		}
		return list;
	}
}
