/**
 * @FileName  : SpaceController.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 3.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.space.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;


/**
 * 옛 공간 화면 주소. 공간 화면은 React(/app/spaces/...)로 옮겼다(35 보기, 36 관리).
 * 메뉴(we_menu)·JSP 링크·위키 저장 뒤 이동 주소가 옛 주소를 쓰므로 옮긴 화면으로 보낸다.
 * 옛 JS의 AJAX(checkSearchSpaceInfo)는 48에서, 대시보드의 즐겨찾기(/space/addFavorite)는 39에서 지웠다.
 *
 * @author bluepoet
 */
@Controller
@RequestMapping(value = "/space")
public class SpaceController {


	@RequestMapping(value = "", method = RequestMethod.GET)
	public String list() {
		return "redirect:/app/spaces";
	}

	@RequestMapping(value = "/main/{spaceIdx}", method = RequestMethod.GET)
	public String main(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx;
	}

	@RequestMapping(value = "/entryList", method = RequestMethod.GET)
	public String entryList() {
		return "redirect:/app/spaces?scope=joined";
	}

	@RequestMapping(value = "/openList", method = RequestMethod.GET)
	public String openList() {
		return "redirect:/app/spaces?scope=owned";
	}

	@RequestMapping(value = "/{spaceIdx}", method = RequestMethod.GET)
	public String show(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/info";
	}

	// 36-space-manage-screens: 공간 만들기·설정·가입 관리
	@RequestMapping(value = "/form", method = RequestMethod.GET)
	public String createForm() {
		return "redirect:/app/spaces/new";
	}

	@RequestMapping(value = "/{spaceIdx}/form", method = RequestMethod.GET)
	public String updateForm(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/settings";
	}

	@RequestMapping(value = "/joinManage/{spaceIdx}", method = RequestMethod.GET)
	public String joinManage(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/members";
	}

}
