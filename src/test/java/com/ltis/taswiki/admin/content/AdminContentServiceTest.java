package com.ltis.taswiki.admin.content;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.ltis.taswiki.admin.AdminController;
import com.ltis.taswiki.admin.ContentController;
import com.ltis.taswiki.admin.service.AdminSpaceService;
import com.ltis.taswiki.admin.service.AdminWikiService;
import com.ltis.taswiki.api.ApiException;

/** 관리자 콘텐츠 입력 검사·조회 조건·키워드 쪽 나누기·옛 주소 (42-admin-content-screens) */
public class AdminContentServiceTest {

	static class FakeDao extends AdminContentDao {
		Map<String, Object> lastFilter;
		boolean spaceExists = true;
		boolean wikiExists = true;
		boolean userExists = true;
		int keywordRows;

		@Override
		public List<Map<String, Object>> spaces(Map<String, Object> filter) {
			lastFilter = filter;
			return new ArrayList<Map<String, Object>>();
		}

		@Override
		public List<Map<String, Object>> wikis(Map<String, Object> filter) {
			lastFilter = filter;
			return new ArrayList<Map<String, Object>>();
		}

		@Override
		public Map<String, Object> space(int spaceIdx) {
			return spaceExists ? new HashMap<String, Object>() : null;
		}

		@Override
		public boolean wikiExists(int wikiIdx) {
			return wikiExists;
		}

		@Override
		public boolean activeUser(int userIdx) {
			return userExists;
		}

		@Override
		public List<Map<String, Object>> keywords(Map<String, Object> page) {
			lastFilter = page;
			List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
			for (int i = 0; i < keywordRows; i++) {
				rows.add(Collections.<String, Object>singletonMap("tagIdx", i));
			}
			return rows;
		}
	}

	/** 옛 서비스 호출을 기록한다 */
	static class FakeSpaces implements AdminSpaceService {
		String savedName;
		Integer deleted;

		@Override
		public int updateSpaceByAdmin(Integer spaceIdx, String spaceName, String spaceDesc, Integer spaceAdminIdx, String spaceExposed,
				Integer weUserIdx) {
			savedName = spaceName;
			return 1;
		}

		@Override
		public Object[] deleteSpaceInfo(Integer weSpaceIdx, Integer weUserIdx) {
			deleted = weSpaceIdx;
			return new Object[] { 1, weSpaceIdx };
		}
	}

	static class FakeWikis implements AdminWikiService {
		String deletedIdxs;
		String status;

		@Override
		public int arrayDeleteWiki(String wikiIdx, Integer weUserIdx) {
			deletedIdxs = wikiIdx;
			return 1;
		}

		@Override
		public Map<String, Object> entityDeleteWiki(Integer wikiIdx, Integer wikiRevision, Integer weUserIdx) {
			return null;
		}

		@Override
		public int updateWikiStatus(Integer wikiIdx, Integer weUserIdx, String status) {
			this.status = status;
			return 1;
		}
	}

	private final FakeDao dao = new FakeDao();
	private final FakeSpaces spaces = new FakeSpaces();
	private final FakeWikis wikis = new FakeWikis();

	private AdminContentService service() throws Exception {
		AdminContentService s = new AdminContentService();
		set(s, "dao", dao);
		set(s, "adminSpaceService", spaces);
		set(s, "adminWikiService", wikis);
		return s;
	}

	private static void set(Object target, String name, Object value) throws Exception {
		Field f = AdminContentService.class.getDeclaredField(name);
		f.setAccessible(true);
		f.set(target, value);
	}

	interface Call {
		void run() throws Throwable;
	}

	private static void assertStatus(int status, Call r) throws Throwable {
		try {
			r.run();
			fail(status + "이어야 한다");
		} catch (ApiException e) {
			assertEquals(status, e.getStatus());
		}
	}

	@Test
	public void 공간_수정_값_검사() throws Throwable {
		AdminContentService s = service();
		String name101 = String.join("", Collections.nCopies(101, "가"));
		assertStatus(400, () -> s.updateSpace(1, " ", "", 2, "Y", 9));
		assertStatus(400, () -> s.updateSpace(1, name101, "", 2, "Y", 9));
		assertStatus(400, () -> s.updateSpace(1, "이름", "", 2, "X", 9));
		assertStatus(400, () -> s.updateSpace(1, "이름", "", null, "Y", 9));
		dao.userExists = false;
		assertStatus(400, () -> s.updateSpace(1, "이름", "", 2, "Y", 9)); // 없는 회원을 관리자로
		dao.userExists = true;
		dao.spaceExists = false;
		assertStatus(404, () -> s.updateSpace(1, "이름", "", 2, "Y", 9));
		assertStatus(404, () -> s.deleteSpace(1, 9));
		assertNull(spaces.savedName);
		assertNull(spaces.deleted);
		dao.spaceExists = true;
		s.updateSpace(1, " 새 이름 ", "설명", 2, "N", 9);
		assertEquals("새 이름", spaces.savedName);
		s.deleteSpace(3, 9);
		assertEquals(Integer.valueOf(3), spaces.deleted);
	}

	@Test
	public void 조건이_없으면_최근_30일() throws Throwable {
		AdminContentService s = service();
		s.spaces(" ", null);
		assertEquals(Boolean.TRUE, dao.lastFilter.get("recent"));
		s.spaces("공간", null);
		assertEquals(Boolean.FALSE, dao.lastFilter.get("recent"));
		assertEquals("공간", dao.lastFilter.get("q"));
		s.wikis(null, " ", null, null, null, false);
		assertEquals(Boolean.TRUE, dao.lastFilter.get("recent"));
		s.wikis(null, null, null, null, "3", false);
		s.wikis(null, null, null, null, null, true);
		assertEquals(Boolean.FALSE, dao.lastFilter.get("recent")); // 삭제 이력은 기간 제한 없음
		assertEquals(Boolean.TRUE, dao.lastFilter.get("deleted"));
		s.wikis(null, null, null, null, "3", false);
		assertEquals(Boolean.FALSE, dao.lastFilter.get("recent"));
		assertStatus(400, () -> s.wikis(null, null, null, null, "5", false)); // 없는 보호 코드
		assertStatus(400, () -> s.wikis(null, null, null, null, "2", false)); // 보호(잠금)는 R-077에서 뺐다
	}

	@Test
	public void 위키_상태와_삭제() throws Throwable {
		AdminContentService s = service();
		assertStatus(400, () -> s.updateWikiStatus(1, "5", 9));
		assertStatus(400, () -> s.updateWikiStatus(1, null, 9));
		assertStatus(400, () -> s.updateWikiStatus(1, "2", 9)); // 보호(잠금)는 R-077에서 뺐다
		dao.wikiExists = false;
		assertStatus(404, () -> s.updateWikiStatus(1, "3", 9));
		dao.wikiExists = true;
		s.updateWikiStatus(1, "3", 9);
		assertEquals("3", wikis.status);
		assertStatus(400, () -> s.deleteWikis(new ArrayList<Integer>(), 9));
		s.deleteWikis(Arrays.asList(4, 7), 9);
		assertEquals("4,7", wikis.deletedIdxs);
	}

	@Test
	public void 키워드는_20개씩_더_있는지() throws Throwable {
		AdminContentService s = service();
		dao.keywordRows = 21;
		Map<String, Object> page = s.keywords(1);
		assertEquals(20, dao.lastFilter.get("offset"));
		assertEquals(21, dao.lastFilter.get("limit"));
		assertEquals(20, ((List<?>) page.get("items")).size());
		assertTrue((Boolean) page.get("hasMore"));
		dao.keywordRows = 3;
		page = s.keywords(-1);
		assertEquals(0, dao.lastFilter.get("offset"));
		assertFalse((Boolean) page.get("hasMore"));
	}

	@Test
	public void 옛_관리자_주소는_React_화면으로() {
		assertEquals("redirect:/app/login", new AdminController().adminLogin());
		assertEquals("redirect:/app/admin", new AdminController().index());
		ContentController c = new ContentController();
		assertEquals("redirect:/app/admin/spaces", c.spaceManage());
		assertEquals("redirect:/app/admin/wikis", c.wikiManage());
		assertEquals("redirect:/app/admin/keywords", c.adminKeyword());
		assertEquals("redirect:/app/admin/posts", c.adminBoard());
	}
}
