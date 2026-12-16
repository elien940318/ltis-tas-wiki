package com.ltis.taswiki.web.main.dashboard.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.main.controller.MainController;
import com.ltis.taswiki.web.main.dashboard.biz.dao.DashboardDQM;

/** 대시보드 목록 구간·쪽·요약 (R-091 88, 처음 39-dashboard-screen). 권한 조건은 쿼리(viewableSpace)라 목록 실측(F16)이 본다 */
public class DashboardBIZTest {

	/** 부른 쿼리 이름과 인자를 기록하고 정한 수만큼 행을 돌려주는 가짜 DQM */
	static class FakeDQM implements DashboardDQM {
		String statement;
		String order;
		int viewer;
		int offset;
		int size;
		int rows;

		private List<Map<String, Object>> record(String statement, int viewerIdx, String order, int offset, int size) {
			this.statement = statement;
			this.order = order;
			this.viewer = viewerIdx;
			this.offset = offset;
			this.size = size;
			List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
			for (int i = 0; i < Math.min(rows, size); i++) {
				Map<String, Object> row = new LinkedHashMap<String, Object>();
				row.put("wikiIdx", i);
				row.put("favorited", 1L);
				out.add(row);
			}
			return out;
		}

		@Override
		public List<Map<String, Object>> listWikis(int viewerIdx, String order, int offset, int size) {
			return record("listWikis", viewerIdx, order, offset, size);
		}

		@Override
		public List<Map<String, Object>> listSpaces(int viewerIdx, int offset, int size) {
			return record("listSpaces", viewerIdx, null, offset, size);
		}

		@Override
		public List<Map<String, Object>> listNotices(int viewerIdx, int offset, int size) {
			return record("listNotices", viewerIdx, null, offset, size);
		}

		@Override
		public List<Map<String, Object>> listUpdates(int viewerIdx, int offset, int size) {
			return record("listUpdates", viewerIdx, null, offset, size);
		}

		@Override
		public int countSpaces(int viewerIdx) {
			return 0;
		}

		@Override
		public int countWikis(int viewerIdx) {
			return 0;
		}

		@Override
		public List<Map<String, Object>> listTopAgree(int viewerIdx) {
			return new ArrayList<Map<String, Object>>();
		}

		@Override
		public List<Map<String, Object>> listTopFavorite(int viewerIdx) {
			return new ArrayList<Map<String, Object>>();
		}

		@Override
		public List<Map<String, Object>> listTopPoint() {
			return new ArrayList<Map<String, Object>>();
		}
	}

	private static DashboardBIZ biz(FakeDQM dqm) throws Exception {
		DashboardBIZ b = new DashboardBIZ();
		Field f = DashboardBIZ.class.getDeclaredField("dashboardDQM");
		f.setAccessible(true);
		f.set(b, dqm);
		return b;
	}

	@SuppressWarnings("unchecked")
	@Test
	public void 구간마다_쿼리와_순서를_고르고_5건씩_자른다() throws Exception {
		FakeDQM dao = new FakeDQM();
		dao.rows = 6;
		Map<String, Object> page = biz(dao).getSection(7, "recent-wikis", 1);
		assertEquals("listWikis", dao.statement);
		assertEquals("recent", dao.order);
		assertEquals(7, dao.viewer);
		assertEquals(0, dao.offset);
		assertEquals(6, dao.size); // 다음 쪽이 있는지 보려고 1건 더
		assertEquals(5, ((List<Object>) page.get("items")).size());
		assertTrue((Boolean) page.get("hasMore"));

		dao.rows = 5;
		page = biz(dao).getSection(7, "all-wikis", 3);
		assertEquals("title", dao.order);
		assertEquals(10, dao.offset);
		assertFalse((Boolean) page.get("hasMore"));
		assertEquals(Boolean.TRUE, ((List<Map<String, Object>>) page.get("items")).get(0).get("favorited"));

		biz(dao).getSection(7, "spaces", 0);
		assertEquals("listSpaces", dao.statement);
		assertEquals(0, dao.offset); // 0 이하는 1쪽
		biz(dao).getSection(7, "notices", null);
		assertEquals("listNotices", dao.statement);
		biz(dao).getSection(7, "updates", 2);
		assertEquals("listUpdates", dao.statement);
		assertEquals(5, dao.offset);
	}

	@Test
	public void 모르는_구간은_400() throws Exception {
		for (String bad : new String[] { "", "wikis", "RECENT-WIKIS", "../x" }) {
			try {
				biz(new FakeDQM()).getSection(1, bad, 1);
				fail("400이어야 한다: " + bad);
			} catch (ApiException e) {
				assertEquals(400, e.getStatus());
			}
		}
	}

	@Test
	public void 요약은_태그를_지우고_64자() {
		assertEquals("", DashboardBIZ.excerpt(null));
		assertEquals("제목 본문", DashboardBIZ.excerpt("<h1>제목</h1>\n\n  <p>본문</p>"));
		assertEquals("<script 남은 글자", DashboardBIZ.excerpt("<script 남은 글자")); // 닫히지 않은 꺾쇠는 글자(화면은 글자로 출력)
		String longText = String.join("", java.util.Collections.nCopies(70, "가"));
		String cut = DashboardBIZ.excerpt(longText);
		assertEquals(DashboardBIZ.EXCERPT_MAX + 1, cut.length());
		assertTrue(cut.endsWith("…"));
	}

	@Test
	public void 행의_본문은_요약으로_바꾸고_즐겨찾기는_참거짓() {
		Map<String, Object> row = new LinkedHashMap<String, Object>();
		row.put("favorited", 0);
		row.put("text", "<b>굵게</b>");
		Map<String, Object> item = DashboardBIZ.item(row);
		assertEquals(Boolean.FALSE, item.get("favorited"));
		assertFalse(item.containsKey("text"));
		assertEquals("굵게", item.get("excerpt"));
	}

	@Test
	public void 옛_대시보드_주소는_새_화면으로() {
		assertEquals("redirect:/app/dashboard", new MainController().dashboard());
	}
}
