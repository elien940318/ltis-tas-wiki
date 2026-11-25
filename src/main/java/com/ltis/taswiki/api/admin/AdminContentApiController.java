package com.ltis.taswiki.api.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.admin.content.AdminContentService;
import com.ltis.taswiki.admin.service.AdminMenuService;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * 관리자 메뉴·첫 화면·공간·위키·키워드·게시판 관리 (R-022: DWR 대체. 42-admin-content-screens: 메뉴 밖은 React 화면용 camelCase 응답으로 다시 만듦).
 * 모두 관리자(등급 9)만. 처리한 관리자 번호는 로그인 세션에서 가져온다.
 */
@Controller
public class AdminContentApiController {

	@Resource(name = "adminMenuService")
	private AdminMenuService adminMenuService;

	@Resource(name = "adminContentService")
	private AdminContentService adminContentService;

	// ---- 메뉴 ----

	/** 종류별 메뉴 목록 (type: 메뉴 종류 코드) */
	@RequestMapping(value = "/api/admin/menus", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> menus(@LoginUser MemberSessionVo loginUser, @RequestParam("type") String type)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMenuService.getMenuListByType(type));
	}

	@RequestMapping(value = "/api/admin/menus/{menuIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> menu(@LoginUser MemberSessionVo loginUser, @PathVariable("menuIdx") Integer menuIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMenuService.getMenuInfo(menuIdx));
	}

	@RequestMapping(value = "/api/admin/menus/{menuIdx}/children", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> subMenus(@LoginUser MemberSessionVo loginUser, @PathVariable("menuIdx") Integer menuIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMenuService.getSubMenuList(menuIdx));
	}

	/** 메뉴 만들기. data: {rtnResult: 1 성공·0 실패, rtnStatus, rtnMsg} */
	@RequestMapping(value = "/api/admin/menus", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> createMenu(@LoginUser MemberSessionVo loginUser, @RequestBody MenuRequest request)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		request.validate();
		return ApiResponses.ok(adminMenuService.insertMenu(request.getName(), request.getType(), request.getUrl(),
				String.valueOf(request.getOrderIdx()), request.getAccessLevel()));
	}

	@RequestMapping(value = "/api/admin/menus/{menuIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateMenu(@LoginUser MemberSessionVo loginUser, @PathVariable("menuIdx") Integer menuIdx,
			@RequestBody MenuRequest request) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		request.validate();
		return ApiResponses.ok(adminMenuService.updateMenu(menuIdx, request.getName(), request.getType(), request.getUrl(),
				String.valueOf(request.getOrderIdx()), request.getAccessLevel()));
	}

	@RequestMapping(value = "/api/admin/menus/{menuIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteMenu(@LoginUser MemberSessionVo loginUser, @PathVariable("menuIdx") Integer menuIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMenuService.deleteMenu(menuIdx));
	}

	// ---- 첫 화면 (42) ----
	/** {counts:{users, spaces, wikis, tags, groups}, visits:{total, today}, recentSpaces, recentWikis} */
	@RequestMapping(value = "/api/admin/overview", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> overview(@LoginUser MemberSessionVo loginUser, HttpServletRequest request) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminContentService.overview(request));
	}

	// ---- 공간 (42: 화면에 필요한 칸만. 옛 상세 API는 도메인 객체 배열이었다) ----
	/** 공간 목록. scope=all이면 이름 목록(게시판 검색용), 아니면 q(이름)·adminIdx로 찾고 조건이 없으면 최근 30일 */
	@RequestMapping(value = "/api/admin/spaces", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> spaces(@LoginUser MemberSessionVo loginUser, @RequestParam(value = "q", required = false) String q,
			@RequestParam(value = "adminIdx", required = false) Integer adminIdx,
			@RequestParam(value = "scope", required = false) String scope) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok("all".equals(scope) ? adminContentService.spaceNames() : adminContentService.spaces(q, adminIdx));
	}

	/** 공간 상세 + wikis */
	@RequestMapping(value = "/api/admin/spaces/{spaceIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> space(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminContentService.space(spaceIdx));
	}

	@RequestMapping(value = "/api/admin/spaces/{spaceIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateSpace(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestBody SpaceRequest request) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		adminContentService.updateSpace(spaceIdx, request.getName(), request.getDescription(), request.getAdminIdx(),
				request.getExposed(), loginUser.getWeUserIdx());
		return ApiResponses.message("저장했습니다.");
	}

	/** 공간 삭제(공간의 위키도 사용 안 함) */
	@RequestMapping(value = "/api/admin/spaces/{spaceIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteSpace(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		adminContentService.deleteSpace(spaceIdx, loginUser.getWeUserIdx());
		return ApiResponses.message("지웠습니다.");
	}

	// ---- 위키 ----
	/** 위키 목록: author(작성자 닉네임)·title·text·space(공간 이름)·protect(보호 코드). 조건이 없으면 최근 30일. deleted=true면 삭제 이력(지운 회원·시각) */
	@RequestMapping(value = "/api/admin/wikis", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> wikis(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "author", required = false) String author, @RequestParam(value = "title", required = false) String title,
			@RequestParam(value = "text", required = false) String text, @RequestParam(value = "space", required = false) String space,
			@RequestParam(value = "protect", required = false) String protect,
			@RequestParam(value = "deleted", required = false, defaultValue = "false") boolean deleted) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminContentService.wikis(author, title, text, space, protect, deleted));
	}

	/** 위키 여러 개 관리자 삭제. idxs: 쉼표로 구분한 위키 번호 */
	@RequestMapping(value = "/api/admin/wikis", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteWikis(@LoginUser MemberSessionVo loginUser, @RequestParam("idxs") String idxs)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		List<Integer> list = new ArrayList<Integer>();
		for (String id : AdminApiSupport.idList(idxs).split(",")) {
			list.add(Integer.valueOf(id));
		}
		adminContentService.deleteWikis(list, loginUser.getWeUserIdx());
		return ApiResponses.message("지웠습니다.");
	}

	/** 위키 상태(보호 코드) 변경 */
	@RequestMapping(value = "/api/admin/wikis/{wikiIdx}/status", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateWikiStatus(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestBody StatusRequest request) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		adminContentService.updateWikiStatus(wikiIdx, request.getStatus(), loginUser.getWeUserIdx());
		return ApiResponses.message("바꿨습니다.");
	}

	// ---- 키워드 ----
	/** {items:[{tagIdx, tag, wikiIdx, wikiTitle, revision, createdAt}], hasMore}, 20개씩 */
	@RequestMapping(value = "/api/admin/keywords", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> keywords(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "page", required = false, defaultValue = "0") Integer page) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminContentService.keywords(page));
	}

	@RequestMapping(value = "/api/admin/keywords/{tagIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteKeyword(@LoginUser MemberSessionVo loginUser, @PathVariable("tagIdx") Integer tagIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		adminContentService.deleteKeyword(tagIdx, loginUser.getWeUserIdx());
		return ApiResponses.message("지웠습니다.");
	}

	// ---- 게시판 (42, 옛 /admin/board 대체) ----
	@RequestMapping(value = "/api/admin/posts", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> posts(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "spaceIdx", required = false) Integer spaceIdx,
			@RequestParam(value = "author", required = false) String author, @RequestParam(value = "title", required = false) String title,
			@RequestParam(value = "text", required = false) String text) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminContentService.posts(spaceIdx, author, title, text));
	}

	/** {postIdx, title, text}. 본문은 화면이 글자로 보인다 */
	@RequestMapping(value = "/api/admin/posts/{postIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> post(@LoginUser MemberSessionVo loginUser, @PathVariable("postIdx") Integer postIdx) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminContentService.post(postIdx));
	}

	public static class MenuRequest {
		private String name;
		private String type;
		private String url;
		private Integer orderIdx;
		private String accessLevel;

		void validate() {
			if (name == null || name.trim().length() == 0 || type == null || orderIdx == null) {
				throw ApiException.badRequest("메뉴 이름·종류·순서를 입력하세요.");
			}
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getType() {
			return type;
		}

		public void setType(String type) {
			this.type = type;
		}

		public String getUrl() {
			return url;
		}

		public void setUrl(String url) {
			this.url = url;
		}

		public Integer getOrderIdx() {
			return orderIdx;
		}

		public void setOrderIdx(Integer orderIdx) {
			this.orderIdx = orderIdx;
		}

		public String getAccessLevel() {
			return accessLevel;
		}

		public void setAccessLevel(String accessLevel) {
			this.accessLevel = accessLevel;
		}
	}

	public static class SpaceRequest {
		private String name;
		private String description;
		private Integer adminIdx;
		private String exposed;

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getDescription() {
			return description;
		}

		public void setDescription(String description) {
			this.description = description;
		}

		public Integer getAdminIdx() {
			return adminIdx;
		}

		public void setAdminIdx(Integer adminIdx) {
			this.adminIdx = adminIdx;
		}

		public String getExposed() {
			return exposed;
		}

		public void setExposed(String exposed) {
			this.exposed = exposed;
		}
	}

	public static class StatusRequest {
		private String status;

		public String getStatus() {
			return status;
		}

		public void setStatus(String status) {
			this.status = status;
		}
	}
}
