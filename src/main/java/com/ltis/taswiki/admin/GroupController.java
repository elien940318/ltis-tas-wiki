/**
 * @FileName  : GroupController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 30. 
 * @작성자      : @author yion

 * @변경이력    : 45-admin-member-screens(2026-11-26) 화면을 React(/app/admin/users·groups)로 옮기고 엑셀 일괄 등록을 지움. 메뉴와 아직 JSP인 관리자 화면의 헤더가 이 주소를 쓴다
 * @프로그램 설명 : 그룹관리, 사용자 관리 옛 주소
 */
package com.ltis.taswiki.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * @author yion
 */
@Controller
public class GroupController {

	@RequestMapping(value = "/admin/group", method = RequestMethod.GET)
	public String groupManage() {
		return "redirect:/app/admin/groups";
	}

	@RequestMapping(value = "/admin/user", method = RequestMethod.GET)
	public String userManage() {
		return "redirect:/app/admin/users";
	}
}
