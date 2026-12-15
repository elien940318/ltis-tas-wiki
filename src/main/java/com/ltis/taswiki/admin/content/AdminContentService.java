package com.ltis.taswiki.admin.content;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ltis.taswiki.admin.service.AdminKeywordService;
import com.ltis.taswiki.admin.service.AdminSpaceService;
import com.ltis.taswiki.admin.service.AdminWikiService;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.main.service.MainService;

/**
 * 관리자 첫 화면·콘텐츠 관리 (42-admin-content-screens, R-019 9-4). 호출 전에 컨트롤러가 관리자(등급 9)인지 확인한다.
 * 조회는 AdminContent.xml(화면에 필요한 칸만), 변경은 옛 관리자 서비스를 그대로 부른다(공간 삭제의 위키 처리·위키 관리자 삭제 코드 등).
 * 옛 공간 삭제는 트랜잭션 없이 두 번 고쳤다 → 이 클래스의 트랜잭션 안에서 부른다.
 */
@Service("adminContentService")
@Transactional(rollbackFor = Throwable.class)
public class AdminContentService {

	public static final int SPACE_NAME_MAX = 100;
	public static final int SPACE_DESC_MAX = 800;
	public static final int KEYWORD_PAGE = 20;
	/** 옛 위키 관리 화면의 상태(보호 코드). 5는 원본에도 없다. 2(보호=잠금)는 R-077에서 잠금 기능과 함께 뺐다 */
	public static final Set<String> PROTECT_CODES = new HashSet<String>(Arrays.asList("0", "1", "3", "4", "6", "7", "8", "9"));

	@Autowired
	private AdminContentDQM adminContentDQM;

	@Resource(name = "adminSpaceService")
	private AdminSpaceService adminSpaceService;

	@Resource(name = "adminWikiService")
	private AdminWikiService adminWikiService;

	@Resource(name = "adminKeywordService")
	private AdminKeywordService adminKeywordService;

	@Resource(name = "mainService")
	private MainService mainService;

	/** 첫 화면: 수, 방문(옛 화면처럼 이 화면을 열면 센다), 최근 30일 공간·위키 */
	public Map<String, Object> overview(HttpServletRequest request) {
		Map<String, Object> c = adminContentDQM.counts();
		Map<String, Object> counts = new LinkedHashMap<String, Object>();
		counts.put("users", c.get("userCount"));
		counts.put("spaces", c.get("spaceCount"));
		counts.put("wikis", c.get("wikiCount"));
		counts.put("tags", c.get("tagCount"));
		counts.put("groups", c.get("groupCount"));
		Map<String, Integer> v = mainService.getVisitCount(request);
		Map<String, Object> visits = new LinkedHashMap<String, Object>();
		visits.put("total", v.get("totalVisitCount"));
		visits.put("today", v.get("todayVisitCount"));
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("counts", counts);
		data.put("visits", visits);
		data.put("recentSpaces", adminContentDQM.spaces(filter("recent", true)));
		data.put("recentWikis", adminContentDQM.wikis(filter("recent", true)));
		return data;
	}

	/** 공간 목록. 조건이 없으면 최근 30일 */
	@Transactional(readOnly = true)
	public List<Map<String, Object>> spaces(String q, Integer adminIdx) {
		String name = blankToNull(q);
		Map<String, Object> f = filter("recent", name == null && adminIdx == null);
		f.put("q", name);
		f.put("adminIdx", adminIdx);
		return adminContentDQM.spaces(f);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> spaceNames() {
		return adminContentDQM.spaceNames();
	}

	/** 공간 상세와 그 공간의 위키 */
	@Transactional(readOnly = true)
	public Map<String, Object> space(int spaceIdx) {
		Map<String, Object> space = adminContentDQM.space(spaceIdx);
		if (space == null) {
			throw ApiException.notFound("공간을 찾을 수 없습니다.");
		}
		Map<String, Object> f = filter("recent", false);
		f.put("spaceIdx", spaceIdx);
		space.put("wikis", adminContentDQM.wikis(f));
		return space;
	}

	/** 이름(1~100자)·설명(800자)·관리자(있는 회원)·노출(Y/N) */
	public void updateSpace(int spaceIdx, String name, String description, Integer adminIdx, String exposed, int byUser) throws Throwable {
		requireSpace(spaceIdx);
		String n = name == null ? "" : name.trim();
		if (n.isEmpty() || n.length() > SPACE_NAME_MAX) {
			throw ApiException.badRequest("공간 이름을 1~" + SPACE_NAME_MAX + "자로 입력하세요.");
		}
		String d = description == null ? "" : description.trim();
		if (d.length() > SPACE_DESC_MAX) {
			throw ApiException.badRequest("설명은 " + SPACE_DESC_MAX + "자까지 쓸 수 있습니다.");
		}
		if (adminIdx == null || adminContentDQM.activeUser(adminIdx) == 0) {
			throw ApiException.badRequest("공간 관리자를 고르세요.");
		}
		if (!"Y".equals(exposed) && !"N".equals(exposed)) {
			throw ApiException.badRequest("노출 여부는 Y 또는 N입니다.");
		}
		adminSpaceService.updateSpaceByAdmin(spaceIdx, n, d, adminIdx, exposed, byUser);
	}

	/** 공간 삭제(공간의 위키도 사용 안 함, 옛 처리) */
	public void deleteSpace(int spaceIdx, int byUser) throws Throwable {
		requireSpace(spaceIdx);
		adminSpaceService.deleteSpaceInfo(spaceIdx, byUser);
	}

	private void requireSpace(int spaceIdx) {
		if (adminContentDQM.space(spaceIdx) == null) {
			throw ApiException.notFound("공간을 찾을 수 없습니다.");
		}
	}

	/** 위키 목록. 조건이 없으면 최근 30일. protect는 보호 코드 하나. deleted면 삭제된 위키(사용 안 함 + 보호 코드 9, 삭제 이력, 기간 제한 없음, R-051) */
	@Transactional(readOnly = true)
	public List<Map<String, Object>> wikis(String author, String title, String text, String space, String protect, boolean deleted) {
		Map<String, Object> f = new HashMap<String, Object>();
		f.put("author", blankToNull(author));
		f.put("title", blankToNull(title));
		f.put("text", blankToNull(text));
		f.put("space", blankToNull(space));
		String p = blankToNull(protect);
		if (p != null && !PROTECT_CODES.contains(p)) {
			throw ApiException.badRequest("모르는 상태입니다.");
		}
		f.put("protect", p);
		boolean none = true;
		for (Object value : f.values()) {
			none &= value == null;
		}
		f.put("recent", none && !deleted);
		f.put("deleted", deleted);
		return adminContentDQM.wikis(f);
	}

	public void updateWikiStatus(int wikiIdx, String status, int byUser) throws Throwable {
		if (status == null || !PROTECT_CODES.contains(status)) {
			throw ApiException.badRequest("상태를 고르세요.");
		}
		if (adminContentDQM.wikiExists(wikiIdx) == 0) {
			throw ApiException.notFound("위키를 찾을 수 없습니다.");
		}
		adminWikiService.updateWikiStatus(wikiIdx, byUser, status);
	}

	/** 여러 위키를 관리자 삭제(보호 코드 9, 옛 처리) */
	public void deleteWikis(List<Integer> wikiIdxs, int byUser) throws Throwable {
		if (wikiIdxs.isEmpty()) {
			throw ApiException.badRequest("지울 위키를 고르세요.");
		}
		StringBuilder idxs = new StringBuilder();
		for (Integer idx : wikiIdxs) {
			if (idxs.length() > 0) {
				idxs.append(',');
			}
			idxs.append(idx);
		}
		adminWikiService.arrayDeleteWiki(idxs.toString(), byUser);
	}

	/** 키워드 20개씩(page는 0부터) */
	@Transactional(readOnly = true)
	public Map<String, Object> keywords(int page) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("offset", Math.max(page, 0) * KEYWORD_PAGE);
		p.put("limit", KEYWORD_PAGE + 1);
		List<Map<String, Object>> rows = adminContentDQM.keywords(p);
		boolean more = rows.size() > KEYWORD_PAGE;
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("items", more ? rows.subList(0, KEYWORD_PAGE) : rows);
		data.put("hasMore", more);
		return data;
	}

	public void deleteKeyword(int tagIdx, int byUser) throws Throwable {
		if (adminKeywordService.deleteKeyword(tagIdx, byUser) < 1) {
			throw ApiException.notFound("키워드를 찾을 수 없습니다.");
		}
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> posts(Integer spaceIdx, String author, String title, String text) {
		Map<String, Object> f = new HashMap<String, Object>();
		f.put("spaceIdx", spaceIdx);
		f.put("author", blankToNull(author));
		f.put("title", blankToNull(title));
		f.put("text", blankToNull(text));
		return adminContentDQM.posts(f);
	}

	@Transactional(readOnly = true)
	public Map<String, Object> post(int postIdx) {
		Map<String, Object> post = adminContentDQM.post(postIdx);
		if (post == null) {
			throw ApiException.notFound("글을 찾을 수 없습니다.");
		}
		return post;
	}

	private static Map<String, Object> filter(String key, Object value) {
		Map<String, Object> f = new HashMap<String, Object>();
		f.put(key, value);
		return f;
	}

	static String blankToNull(String s) {
		return s == null || s.trim().isEmpty() ? null : s.trim();
	}
}
