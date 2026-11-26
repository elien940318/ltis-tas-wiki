package com.ltis.taswiki.api;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.admin.system.MenuManageService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * React 헤더 메뉴 (46-admin-system-screens, 사용자 결정: 헤더가 메뉴 데이터를 읽는다). 로그인한 회원의 등급으로 거른다.
 */
@Controller
public class MenuApiController {

	@Resource(name = "menuManageService")
	private MenuManageService menuService;

	/** data: [{menuIdx, name, url|null, children:[{menuIdx, name, url|null}]}] (안전하지 않은 주소는 null) */
	@RequestMapping(value = "/api/menus", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> menus(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		Integer grade = loginUser.getWeGrade();
		return ApiResponses.ok(menuService.headerMenus(grade == null ? 0 : grade));
	}
}
