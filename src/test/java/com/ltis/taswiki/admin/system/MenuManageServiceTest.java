package com.ltis.taswiki.admin.system;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.ltis.taswiki.MapperFakes;
import com.ltis.taswiki.admin.SystemController;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.domain.WeMenuDEM;

/** 헤더 메뉴 주소 검사·종류 규칙·트리·옛 주소 (46-admin-system-screens) */
public class MenuManageServiceTest {

	static Map<String, Object> row(int idx, String type, int parent, String name, String url, int level, String use) {
		Map<String, Object> r = new LinkedHashMap<String, Object>();
		r.put("menuIdx", idx);
		r.put("name", name);
		r.put("url", url);
		r.put("type", type);
		r.put("parentIdx", parent);
		r.put("orderIdx", idx);
		r.put("accessLevel", level);
		r.put("useYn", use);
		return r;
	}

	static class FakeDao {
		final List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
		Map<String, Object> inserted;
		Map<String, Object> updated;
		Integer deleted;

		public List<Map<String, Object>> menus(Integer grade) {
			List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
			for (Map<String, Object> r : rows) {
				if (grade == null || ("Y".equals(r.get("useYn")) && (Integer) r.get("accessLevel") <= grade)) {
					out.add(r);
				}
			}
			return out;
		}

		public Map<String, Object> menu(int menuIdx) {
			for (Map<String, Object> r : rows) {
				if (r.get("menuIdx").equals(menuIdx)) {
					return r;
				}
			}
			return null;
		}

		public int childCount(int menuIdx) {
			int n = 0;
			for (Map<String, Object> r : rows) {
				if ("C".equals(r.get("type")) && r.get("parentIdx").equals(menuIdx)) {
					n++;
				}
			}
			return n;
		}

		public int insertMenu(Map<String, Object> menu) {
			inserted = menu;
			menu.put("menuIdx", 99); // 생성 키(useGeneratedKeys)
			return 1;
		}

		public int updateMenu(Map<String, Object> menu) {
			updated = menu;
			return 1;
		}

		public int deleteMenu(int menuIdx) {
			deleted = menuIdx;
			return 1;
		}
	}

	private final FakeDao dao = new FakeDao();

	private MenuManageService service() throws Exception {
		MenuManageService s = new MenuManageService();
		Field f = MenuManageService.class.getDeclaredField("adminSystemDQM");
		f.setAccessible(true);
		f.set(s, MapperFakes.of(AdminSystemDQM.class, dao));
		Field d = MenuManageService.class.getDeclaredField("weMenuDEM");
		d.setAccessible(true);
		d.set(s, MapperFakes.of(WeMenuDEM.class, dao));
		dao.rows.add(row(1, "M", 0, "대시보드", "/app/dashboard", 1, "Y"));
		dao.rows.add(row(2, "M", 0, "공간", "", 0, "Y"));
		dao.rows.add(row(3, "C", 2, "전체 공간", "/app/spaces", 1, "Y"));
		dao.rows.add(row(4, "C", 2, "공간 만들기", "/app/spaces/new", 3, "Y"));
		dao.rows.add(row(5, "C", 2, "숨김", "/app/tags", 1, "N"));
		dao.rows.add(row(6, "C", 2, "옛 스크립트", "javascript:alert(1)", 1, "Y"));
		dao.rows.add(row(7, "M", 0, "관리", "", 9, "Y"));
		dao.rows.add(row(8, "C", 7, "관리 하위", "/app/admin", 9, "Y"));
		dao.rows.add(row(20, "T", 10, "제목 메뉴", "/space/", 1, "Y"));
		return s;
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
	public void 안전한_주소만() {
		assertTrue(MenuManageService.isSafeUrl("/app/spaces?scope=owned"));
		assertTrue(MenuManageService.isSafeUrl("/space/1"));
		assertFalse(MenuManageService.isSafeUrl("javascript:alert(1)"));
		assertFalse(MenuManageService.isSafeUrl("JavaScript:alert(1)"));
		assertFalse(MenuManageService.isSafeUrl("http://example.invalid/"));
		assertFalse(MenuManageService.isSafeUrl("//example.invalid/"));
		assertFalse(MenuManageService.isSafeUrl("/\\example.invalid"));
		assertFalse(MenuManageService.isSafeUrl("/a b"));
		assertFalse(MenuManageService.isSafeUrl("/a\tb"));
		assertFalse(MenuManageService.isSafeUrl(""));
		assertFalse(MenuManageService.isSafeUrl(null));
		assertFalse(MenuManageService.isSafeUrl("/" + String.join("", java.util.Collections.nCopies(50, "a"))));
	}

	@SuppressWarnings("unchecked")
	@Test
	public void 헤더_트리는_등급_숨김_주소로_거른다() throws Throwable {
		MenuManageService s = service();
		List<Map<String, Object>> user = s.headerMenus(1);
		assertEquals(2, user.size()); // 대시보드, 공간(관리는 등급 9)
		assertEquals("/app/dashboard", user.get(0).get("url"));
		assertNull("묶음 메뉴는 주소 없음", user.get(1).get("url"));
		List<Map<String, Object>> children = (List<Map<String, Object>>) user.get(1).get("children");
		assertEquals(2, children.size()); // 전체 공간, 옛 스크립트(공간 만들기는 등급 3, 숨김은 빠짐)
		assertEquals("전체 공간", children.get(0).get("name"));
		assertNull("안전하지 않은 주소는 null", children.get(1).get("url"));
		assertFalse("헤더에는 관리 칸이 없다", children.get(0).containsKey("accessLevel"));

		List<Map<String, Object>> admin = s.headerMenus(9);
		assertEquals(3, admin.size());
		assertEquals(3, ((List<Map<String, Object>>) admin.get(1).get("children")).size()); // 숨김은 관리자 헤더에도 없다

		List<Map<String, Object>> all = s.allMenus();
		List<Map<String, Object>> allChildren = (List<Map<String, Object>>) all.get(1).get("children");
		assertEquals(4, allChildren.size()); // 숨김 포함, T는 없음
		assertEquals(Boolean.FALSE, allChildren.get(3).get("safeUrl"));
		assertEquals("javascript:alert(1)", allChildren.get(3).get("url"));
	}

	@Test
	public void 만들기_고치기_검사() throws Throwable {
		MenuManageService s = service();
		assertStatus(400, () -> s.create(null, " ", "/a", 1, 1, "Y"));
		assertStatus(400, () -> s.create(null, String.join("", java.util.Collections.nCopies(31, "가")), "/a", 1, 1, "Y"));
		assertStatus(400, () -> s.create(null, "메뉴", "javascript:alert(1)", 1, 1, "Y"));
		assertStatus(400, () -> s.create(null, "메뉴", "/a", -1, 1, "Y"));
		assertStatus(400, () -> s.create(null, "메뉴", "/a", 1000, 1, "Y"));
		assertStatus(400, () -> s.create(null, "메뉴", "/a", 1, 2, "Y"));
		assertStatus(400, () -> s.create(null, "메뉴", "/a", 1, 1, "X"));
		assertStatus(400, () -> s.create(2, "하위", "", 1, 1, "Y")); // 하위 메뉴는 주소 필요
		assertStatus(400, () -> s.create(3, "하위의 하위", "/a", 1, 1, "Y")); // 부모가 C
		assertStatus(400, () -> s.create(20, "제목 아래", "/a", 1, 1, "Y")); // 부모가 T
		assertStatus(400, () -> s.create(999, "없는 부모", "/a", 1, 1, "Y"));
		assertNull(dao.inserted);

		assertEquals(99, s.create(null, " 묶음 ", "", 5, 0, "Y"));
		assertEquals("M", dao.inserted.get("type"));
		assertEquals(0, dao.inserted.get("parentIdx"));
		assertEquals(1, dao.inserted.get("depth"));
		assertEquals("묶음", dao.inserted.get("name"));
		s.create(2, "키워드", " /app/tags ", 4, 1, "N");
		assertEquals("C", dao.inserted.get("type"));
		assertEquals(2, dao.inserted.get("parentIdx"));
		assertEquals(2, dao.inserted.get("depth"));
		assertEquals("/app/tags", dao.inserted.get("url"));

		assertStatus(404, () -> s.update(20, "제목", "/space/", 1, 1, "Y")); // T 메뉴는 다루지 않음
		assertStatus(404, () -> s.update(999, "없음", "/a", 1, 1, "Y"));
		assertStatus(400, () -> s.update(3, "전체 공간", "", 1, 1, "Y")); // 하위 메뉴 주소 비움
		s.update(3, "전체 공간", "/app/spaces", 1, 1, "N");
		assertEquals("N", dao.updated.get("useYn"));
		assertEquals(3, dao.updated.get("menuIdx"));
	}

	@Test
	public void 하위가_있으면_못_지운다() throws Throwable {
		MenuManageService s = service();
		assertStatus(400, () -> s.delete(2));
		assertStatus(404, () -> s.delete(20));
		assertNull(dao.deleted);
		s.delete(1);
		assertEquals(Integer.valueOf(1), dao.deleted);
		s.delete(3);
		assertEquals(Integer.valueOf(3), dao.deleted);
	}

	@Test
	public void 옛_주소_이동() {
		SystemController c = new SystemController();
		assertEquals("redirect:/app/admin/menus", c.menuManage());
		assertEquals("redirect:/app/admin/access", c.adminFilter());
	}
}
