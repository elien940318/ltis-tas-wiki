/**
 * @FileName  : AdminController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 29. 
 * @작성자      : @author yion

 * @변경이력    : 42-admin-content-screens(2026-11-26) 첫 화면은 React(/app/admin), 관리자 로그인은 일반 로그인으로 합침
 * @프로그램 설명 : 관리자 첫 화면·로그인 옛 주소
 */
package com.ltis.taswiki.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 옛 관리자 첫 화면·관리자 로그인 주소를 React 화면(/app/admin, /app/login)으로 이동시킨다.
 *
 * @author yion
 */
@Controller
public class AdminController {

	/** 관리자 로그인은 일반 로그인 화면 하나(사용자 결정 2026-11-26) */
	@RequestMapping(value = "/admin/wikiadminlogin", method = RequestMethod.GET)
	public String adminLogin() {
		return "redirect:/app/login";
	}

	/** 관리자 첫 화면은 React(데이터는 GET /api/admin/overview) */
	@RequestMapping(value = "/admin/index", method = RequestMethod.GET)
	public String index() {
		return "redirect:/app/admin";
	}
}
