package com.ltis.taswiki.api.admin;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.admin.system.svc.MenuManageSVC;
import com.ltis.taswiki.admin.system.svc.AccessControlSVC;
import java.util.Collections;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 관리자 헤더 메뉴·접근 제어 (46-admin-system-screens, R-019 9-4. 옛 메뉴 API(15, 도메인 객체 WeMenu)를 대신한다).
 * 모두 관리자(등급 9)만. 처리한 관리자 번호와 접속 주소는 서버가 정한다.
 */
@Controller
public class AdminSystemApiController {

	@Autowired
	private MenuManageSVC menuManageSVC;

	@Autowired
	private AccessControlSVC accessControlSVC;

	// ---- 헤더 메뉴 ----

	/** 헤더 메뉴 트리(숨긴 것 포함): [{menuIdx, name, url, safeUrl, orderIdx, accessLevel, useYn, children}] */
	@RequestMapping(value = "/api/admin/menus", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> menus(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(menuManageSVC.allMenus());
	}

	/** 만들기. parentIdx가 없으면 맨 위 메뉴. data: {menuIdx} */
	@RequestMapping(value = "/api/admin/menus", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> createMenu(@LoginUser MemberSessionVo loginUser, @RequestBody MenuRequest request) {
		ApiResponses.requireAdmin(loginUser);
		int menuIdx = menuManageSVC.create(request.getParentIdx(), request.getName(), request.getUrl(), request.getOrderIdx(),
				request.getAccessLevel(), request.getUseYn());
		return ApiResponses.ok(Collections.singletonMap("menuIdx", menuIdx));
	}

	@RequestMapping(value = "/api/admin/menus/{menuIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateMenu(@LoginUser MemberSessionVo loginUser, @PathVariable("menuIdx") int menuIdx,
			@RequestBody MenuRequest request) {
		ApiResponses.requireAdmin(loginUser);
		menuManageSVC.update(menuIdx, request.getName(), request.getUrl(), request.getOrderIdx(), request.getAccessLevel(),
				request.getUseYn());
		return ApiResponses.message("저장했습니다.");
	}

	@RequestMapping(value = "/api/admin/menus/{menuIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteMenu(@LoginUser MemberSessionVo loginUser, @PathVariable("menuIdx") int menuIdx) {
		ApiResponses.requireAdmin(loginUser);
		menuManageSVC.delete(menuIdx);
		return ApiResponses.message("지웠습니다.");
	}

	// ---- 접근 제어 ----

	/** data: {currentIp, items:[{accessIdx, ip, createdByNick, createdAt}]} */
	@RequestMapping(value = "/api/admin/access", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> access(@LoginUser MemberSessionVo loginUser, HttpServletRequest request) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(accessControlSVC.list(request.getRemoteAddr()));
	}

	@RequestMapping(value = "/api/admin/access", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> addAccess(@LoginUser MemberSessionVo loginUser, HttpServletRequest request,
			@RequestBody AccessRequest body) {
		ApiResponses.requireAdmin(loginUser);
		accessControlSVC.add(body.getIp(), request.getRemoteAddr(), loginUser.getWeUserIdx());
		return ApiResponses.message("막았습니다.");
	}

	@RequestMapping(value = "/api/admin/access/{accessIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> removeAccess(@LoginUser MemberSessionVo loginUser, @PathVariable("accessIdx") int accessIdx) {
		ApiResponses.requireAdmin(loginUser);
		accessControlSVC.remove(accessIdx, loginUser.getWeUserIdx());
		return ApiResponses.message("풀었습니다.");
	}

	public static class MenuRequest {
		private Integer parentIdx;
		private String name;
		private String url;
		private Integer orderIdx;
		private Integer accessLevel;
		private String useYn;

		public Integer getParentIdx() {
			return parentIdx;
		}

		public void setParentIdx(Integer parentIdx) {
			this.parentIdx = parentIdx;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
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

		public Integer getAccessLevel() {
			return accessLevel;
		}

		public void setAccessLevel(Integer accessLevel) {
			this.accessLevel = accessLevel;
		}

		public String getUseYn() {
			return useYn;
		}

		public void setUseYn(String useYn) {
			this.useYn = useYn;
		}
	}

	public static class AccessRequest {
		private String ip;

		public String getIp() {
			return ip;
		}

		public void setIp(String ip) {
			this.ip = ip;
		}
	}
}
