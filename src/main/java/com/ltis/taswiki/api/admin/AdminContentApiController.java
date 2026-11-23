package com.ltis.taswiki.api.admin;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.admin.service.AdminKeywordService;
import com.ltis.taswiki.admin.service.AdminMenuService;
import com.ltis.taswiki.admin.service.AdminSpaceService;
import com.ltis.taswiki.admin.service.AdminWikiService;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * 관리자 메뉴·공간·위키·키워드 관리 (R-022: DWR AdminMenuService·AdminSpaceService·AdminWikiService·AdminKeywordService 대체).
 * 모두 관리자(등급 9)만. 처리한 관리자 번호는 로그인 세션에서 가져온다.
 */
@Controller
public class AdminContentApiController {

	@Resource(name = "adminMenuService")
	private AdminMenuService adminMenuService;

	@Resource(name = "adminSpaceService")
	private AdminSpaceService adminSpaceService;

	@Resource(name = "adminWikiService")
	private AdminWikiService adminWikiService;

	@Resource(name = "adminKeywordService")
	private AdminKeywordService adminKeywordService;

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

	// ---- 공간 ----

	/** 공간 상세: [공간, 공간의 위키 목록, attrId, 보기 권한, 수정 권한] */
	@RequestMapping(value = "/api/admin/spaces/{spaceIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> space(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestParam(value = "attrId", required = false) String attrId) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminSpaceService.getSpaceDetailInfo(spaceIdx, attrId == null ? "" : attrId));
	}

	/** 공간 정보 수정. data: 바뀐 행 수 */
	@RequestMapping(value = "/api/admin/spaces/{spaceIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateSpace(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestBody SpaceRequest request) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		if (request.getName() == null || request.getName().trim().length() == 0 || request.getAdminIdx() == null) {
			throw ApiException.badRequest("공간 이름과 공간 관리자를 입력하세요.");
		}
		return ApiResponses.ok(adminSpaceService.updateSpaceByAdmin(spaceIdx, request.getName(), request.getDesc(),
				request.getAdminIdx(), request.getExposed(), loginUser.getWeUserIdx()));
	}

	/** 공간 삭제(공간의 위키도 사용 안 함). data: [바뀐 행 수, 공간 번호] */
	@RequestMapping(value = "/api/admin/spaces/{spaceIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteSpace(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminSpaceService.deleteSpaceInfo(spaceIdx, loginUser.getWeUserIdx()));
	}

	// ---- 위키 ----

	/** 위키 상세: [위키, 공간, attrId] */
	@RequestMapping(value = "/api/admin/wikis/{wikiIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> wiki(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestParam(value = "attrId", required = false) String attrId) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminWikiService.getWikiDetailInfo(wikiIdx, attrId));
	}

	/** 위키 여러 개 삭제. idxs: 쉼표로 구분한 위키 번호. data: 마지막 처리 결과(1 성공) */
	@RequestMapping(value = "/api/admin/wikis", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteWikis(@LoginUser MemberSessionVo loginUser, @RequestParam("idxs") String idxs)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminWikiService.arrayDeleteWiki(AdminApiSupport.idList(idxs), loginUser.getWeUserIdx()));
	}

	/** 위키 상태(잠금 코드) 변경. data: 바뀐 행 수 */
	@RequestMapping(value = "/api/admin/wikis/{wikiIdx}/status", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateWikiStatus(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestBody StatusRequest request) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		if (request.getStatus() == null || request.getStatus().length() == 0) {
			throw ApiException.badRequest("상태를 선택하세요.");
		}
		return ApiResponses.ok(adminWikiService.updateWikiStatus(wikiIdx, loginUser.getWeUserIdx(), request.getStatus()));
	}

	// ---- 키워드 ----

	/** 키워드 더 보기 (기존 화면의 startRow·endRow 방식 유지) */
	@RequestMapping(value = "/api/admin/keywords", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> keywords(@LoginUser MemberSessionVo loginUser, @RequestParam("startRow") Integer startRow,
			@RequestParam("endRow") Integer endRow) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminKeywordService.getMoreKeyword(startRow, endRow));
	}

	/** 키워드 삭제. data: 바뀐 행 수 */
	@RequestMapping(value = "/api/admin/keywords/{tagIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteKeyword(@LoginUser MemberSessionVo loginUser, @PathVariable("tagIdx") Integer tagIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminKeywordService.deleteKeyword(tagIdx, loginUser.getWeUserIdx()));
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
		private String desc;
		private Integer adminIdx;
		private String exposed;

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getDesc() {
			return desc;
		}

		public void setDesc(String desc) {
			this.desc = desc;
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
