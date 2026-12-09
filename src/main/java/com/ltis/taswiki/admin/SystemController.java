/**
 * @FileName  : SystemController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 30.
 * @작성자      : @author yion

 * @변경이력    : 46-admin-system-screens(2026-11-26) 메뉴 관리·접근 제어 화면을 React(/app/admin/menus·access)로 옮김. 옛 주소만 남긴다
 * @프로그램 설명 : 메뉴 관리, 접근 제어 옛 주소
 */
package com.ltis.taswiki.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 옛 관리자 메뉴·접근 제어 주소를 React 관리자 화면(/app/admin/menus, /app/admin/access)으로 이동시킨다.
 *
 * @author yion
 */
@Controller
public class SystemController {

	@RequestMapping(value = "/admin/menu", method = RequestMethod.GET)
	public String menuManage() {
		return "redirect:/app/admin/menus";
	}

	@RequestMapping(value = "/admin/filter", method = RequestMethod.GET)
	public String adminFilter() {
		return "redirect:/app/admin/access";
	}
}
