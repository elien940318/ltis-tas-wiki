/**
 * @FileName  : BoardController.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 14.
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
 * 옛 공간 게시판 화면 주소. 게시판은 React(/app/spaces/{공간}/board...)로 옮겼다(38-space-board-screens).
 * 헤더 메뉴·대시보드·알림의 링크가 옛 주소를 쓰므로 옮긴 화면으로 보낸다. 권한은 새 화면의 API가 검사한다(R-043).
 *
 * @author bluepoet
 */
@Controller
@RequestMapping(value = "/space/{spaceIdx}/board")
public class BoardController {

	@RequestMapping(value = "", method = RequestMethod.GET)
	public String list(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/board";
	}

	@RequestMapping(value = "/form", method = RequestMethod.GET)
	public String createForm(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/board/new";
	}

	@RequestMapping(value = "/{boardIdx}", method = RequestMethod.GET)
	public String show(@PathVariable("spaceIdx") int spaceIdx, @PathVariable("boardIdx") int boardIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/board/" + boardIdx;
	}

	@RequestMapping(value = "/{boardIdx}/form", method = RequestMethod.GET)
	public String updateForm(@PathVariable("spaceIdx") int spaceIdx, @PathVariable("boardIdx") int boardIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/board/" + boardIdx + "/edit";
	}
}
