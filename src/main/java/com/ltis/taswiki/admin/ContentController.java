/**
 * @FileName  : ContentController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 30. 
 * @작성자      : @author yion

 * @변경이력    : 42-admin-content-screens(2026-11-26) 화면을 React(/app/admin/...)로 옮김. 아직 JSP인 관리자 화면의 헤더가 이 주소를 쓴다
 * @프로그램 설명 : 공간관리, 위키관리, 키워드 관리, 게시판관리 옛 주소
 */
package com.ltis.taswiki.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 옛 관리자 공간·위키·키워드·게시판 주소를 React 관리자 화면(/app/admin/...)으로 이동시킨다.
 *
 * @author yion
 */
@Controller
public class ContentController {

	@RequestMapping(value = "/admin/space", method = RequestMethod.GET)
	public String spaceManage() {
		return "redirect:/app/admin/spaces";
	}

	@RequestMapping(value = "/admin/wiki", method = RequestMethod.GET)
	public String wikiManage() {
		return "redirect:/app/admin/wikis";
	}

	@RequestMapping(value = "/admin/keyword", method = RequestMethod.GET)
	public String adminKeyword() {
		return "redirect:/app/admin/keywords";
	}

	@RequestMapping(value = "/admin/board", method = RequestMethod.GET)
	public String adminBoard() {
		return "redirect:/app/admin/posts";
	}
}
