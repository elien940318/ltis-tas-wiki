package com.ltis.taswiki.admin.system.biz;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.common.biz.dao.WeMenuDEM;
import com.ltis.taswiki.admin.system.biz.dao.AdminSystemDQM;
import com.ltis.taswiki.admin.system.svc.MenuManageSVC;
import com.ltis.taswiki.admin.system.svc.impl.MenuManageSVCImpl;

/**
 * 헤더 메뉴(맨 위 M과 그 하위 C) 조회·관리 (46-admin-system-screens, R-019 9-4. 사용자 결정: React 헤더가 메뉴 데이터를 읽는다).
 * T(공간·위키 제목 메뉴)·S 메뉴는 옛 JSP 전용이라 다루지 않는다. 관리 메서드는 컨트롤러가 관리자인지 확인한 뒤 부른다.
 * R-091 90에서 옛 {@code MenuManageService}의 이름을 바꿨다. 트랜잭션은 {@code MenuManageSVCImpl}(컨트롤러 → MenuManageSVC → MenuManageSVCImpl → 이 클래스).
 */
@Component
public class MenuManageBIZ {

	public static final int NAME_MAX = 30;
	/** WE_MENU_URL 칸 길이 */
	public static final int URL_MAX = 50;
	public static final int ORDER_MAX = 999;
	/** 0 모두, 1 일반사용자, 3 그룹관리자, 8 사이트운영자, 9 시스템어드민 */
	public static final Set<Integer> LEVELS = new HashSet<Integer>(Arrays.asList(0, 1, 3, 8, 9));

	@Autowired
	private AdminSystemDQM adminSystemDQM;

	@Autowired
	private WeMenuDEM weMenuDEM;

	/**
	 * 화면에 링크로 그려도 되는 주소인지: 같은 사이트의 상대 주소만(`/`로 시작, `//`·`\`·공백·제어 문자 없음).
	 * `javascript:`·`http:` 같은 주소는 막는다(메뉴 주소는 관리자가 바꾸지만 모든 회원의 헤더에 그려진다).
	 */
	public static boolean isSafeUrl(String url) {
		if (url == null || url.isEmpty() || url.length() > URL_MAX || url.charAt(0) != '/' || url.startsWith("//")) {
			return false;
		}
		for (int i = 0; i < url.length(); i++) {
			char c = url.charAt(i);
			if (c == '\\' || Character.isWhitespace(c) || Character.isISOControl(c)) {
				return false;
			}
		}
		return true;
	}

	/** React 헤더: 사용 중이고 등급으로 볼 수 있는 맨 위 메뉴와 하위 메뉴. 안전하지 않은 주소는 null */
	public List<Map<String, Object>> headerMenus(int grade) {
		List<Map<String, Object>> tree = tree(adminSystemDQM.menus(grade), false);
		return tree;
	}

	/** 관리 화면: 모든 헤더 메뉴(숨긴 것 포함) */
	public List<Map<String, Object>> allMenus() {
		return tree(adminSystemDQM.menus(null), true);
	}

	/** 부모가 없으면 맨 위(M), 부모가 맨 위 메뉴면 하위(C) */
	public int create(Integer parentIdx, String name, String url, Integer orderIdx, Integer accessLevel, String useYn) {
		boolean child = parentIdx != null;
		if (child) {
			Map<String, Object> parent = adminSystemDQM.menu(parentIdx);
			if (parent == null || !"M".equals(parent.get("type"))) {
				throw ApiException.badRequest("하위 메뉴는 맨 위 메뉴 아래에만 만들 수 있습니다.");
			}
		}
		Map<String, Object> m = values(child, name, url, orderIdx, accessLevel, useYn);
		m.put("parentIdx", child ? parentIdx : 0);
		m.put("depth", child ? 2 : 1);
		m.put("type", child ? "C" : "M");
		weMenuDEM.insertMenu(m);
		return ((Number) m.get("menuIdx")).intValue();
	}

	public void update(int menuIdx, String name, String url, Integer orderIdx, Integer accessLevel, String useYn) {
		Map<String, Object> menu = requireMenu(menuIdx);
		Map<String, Object> m = values("C".equals(menu.get("type")), name, url, orderIdx, accessLevel, useYn);
		m.put("menuIdx", menuIdx);
		weMenuDEM.updateMenu(m);
	}

	/** 하위 메뉴가 있으면 지울 수 없다(먼저 지우거나 숨긴다) */
	public void delete(int menuIdx) {
		requireMenu(menuIdx);
		if (adminSystemDQM.childCount(menuIdx) > 0) {
			throw ApiException.badRequest("하위 메뉴를 먼저 지우세요.");
		}
		weMenuDEM.deleteMenu(menuIdx);
	}

	// ---- 보조 ----

	/** M이거나 부모가 M인 C만 헤더 메뉴. 그 밖(T·S 등)은 404 */
	private Map<String, Object> requireMenu(int menuIdx) {
		Map<String, Object> menu = adminSystemDQM.menu(menuIdx);
		if (menu != null) {
			if ("M".equals(menu.get("type"))) {
				return menu;
			}
			if ("C".equals(menu.get("type"))) {
				Integer parentIdx = toInt(menu.get("parentIdx"));
				Map<String, Object> parent = parentIdx == null ? null : adminSystemDQM.menu(parentIdx);
				if (parent != null && "M".equals(parent.get("type"))) {
					return menu;
				}
			}
		}
		throw ApiException.notFound("메뉴가 없습니다.");
	}

	private static Map<String, Object> values(boolean child, String name, String url, Integer orderIdx, Integer accessLevel, String useYn) {
		String n = name == null ? "" : name.trim();
		if (n.isEmpty() || n.length() > NAME_MAX) {
			throw ApiException.badRequest("메뉴 이름은 1~" + NAME_MAX + "자입니다.");
		}
		String u = url == null ? "" : url.trim();
		if (u.isEmpty()) {
			if (child) {
				throw ApiException.badRequest("하위 메뉴는 주소가 있어야 합니다.");
			}
		} else if (!isSafeUrl(u)) {
			throw ApiException.badRequest("주소는 /로 시작하는 " + URL_MAX + "자 이하의 사이트 안 주소여야 합니다.");
		}
		if (orderIdx == null || orderIdx < 0 || orderIdx > ORDER_MAX) {
			throw ApiException.badRequest("순서는 0~" + ORDER_MAX + "입니다.");
		}
		if (accessLevel == null || !LEVELS.contains(accessLevel)) {
			throw ApiException.badRequest("접근 레벨은 0·1·3·8·9 중 하나입니다.");
		}
		if (!"Y".equals(useYn) && !"N".equals(useYn)) {
			throw ApiException.badRequest("사용 여부는 Y 또는 N입니다.");
		}
		Map<String, Object> m = new HashMap<String, Object>();
		m.put("name", n);
		m.put("url", u);
		m.put("orderIdx", orderIdx);
		m.put("accessLevel", accessLevel);
		m.put("useYn", useYn);
		return m;
	}

	/** 행 목록(순서대로)을 맨 위 메뉴 + children으로. admin이면 관리용 칸(순서·레벨·사용)도 */
	static List<Map<String, Object>> tree(List<Map<String, Object>> rows, boolean admin) {
		Map<Integer, Map<String, Object>> tops = new LinkedHashMap<Integer, Map<String, Object>>();
		for (Map<String, Object> r : rows) {
			if ("M".equals(r.get("type"))) {
				Map<String, Object> top = node(r, admin);
				top.put("children", new ArrayList<Map<String, Object>>());
				tops.put(toInt(r.get("menuIdx")), top);
			}
		}
		for (Map<String, Object> r : rows) {
			if ("C".equals(r.get("type"))) {
				Map<String, Object> top = tops.get(toInt(r.get("parentIdx")));
				if (top != null) { // 부모가 숨겨졌거나 볼 수 없으면 하위도 빠진다
					@SuppressWarnings("unchecked")
					List<Map<String, Object>> children = (List<Map<String, Object>>) top.get("children");
					children.add(node(r, admin));
				}
			}
		}
		return new ArrayList<Map<String, Object>>(tops.values());
	}

	private static Map<String, Object> node(Map<String, Object> r, boolean admin) {
		Map<String, Object> n = new LinkedHashMap<String, Object>();
		n.put("menuIdx", toInt(r.get("menuIdx")));
		n.put("name", r.get("name"));
		String url = r.get("url") == null ? null : String.valueOf(r.get("url")).trim();
		if (admin) {
			n.put("url", url == null ? "" : url); // 관리 화면은 저장 값 그대로(안전 여부도 함께)
			n.put("safeUrl", url == null || url.isEmpty() || isSafeUrl(url));
			n.put("orderIdx", toInt(r.get("orderIdx")));
			n.put("accessLevel", toInt(r.get("accessLevel")));
			n.put("useYn", r.get("useYn"));
		} else {
			n.put("url", url != null && isSafeUrl(url) ? url : null);
		}
		return n;
	}

	static Integer toInt(Object v) {
		return v instanceof Number ? Integer.valueOf(((Number) v).intValue()) : null;
	}
}
