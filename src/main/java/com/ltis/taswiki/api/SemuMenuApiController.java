package com.ltis.taswiki.api;

import java.util.Collections;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.main.semumenu.svc.SemuMenuSVC;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;

/**
 * 메뉴별 위키 트리 API (96-semu-menu-tree, R-096). 대시보드 "메뉴별 위키" 상자가 쓴다.
 * 로그인 회원 누구나 보고 연결을 저장한다(사용자 결정). 연결할 위키는 조회 권한이 있어야 한다(R-043, SemuMenuBIZ).
 */
@Controller
public class SemuMenuApiController {

	@Autowired
	private SemuMenuSVC semuMenuSVC;

	/** 메뉴 목록(평평한 목록, 화면이 트리로 묶음) → [SemuMenuNodeVo] */
	@RequestMapping(value = "/api/semu-menus", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> list(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(semuMenuSVC.getMenus(loginUser.getWeUserIdx()));
	}

	/** 메뉴에 위키 연결 저장. 본문 {wikiIdx}(null이면 연결 지움) → {wikiIdx} */
	@RequestMapping(value = "/api/semu-menus/{menuId}/wiki", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> saveWiki(@LoginUser MemberSessionVo loginUser, @PathVariable("menuId") String menuId,
			@RequestBody MenuWikiRequest request) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		Integer saved = semuMenuSVC.saveMenuWiki(loginUser, menuId, request == null ? null : request.getWikiIdx());
		return ApiResponses.ok(Collections.singletonMap("wikiIdx", saved));
	}

	/** PUT 본문 */
	public static class MenuWikiRequest {
		private Integer wikiIdx;

		public Integer getWikiIdx() {
			return wikiIdx;
		}

		public void setWikiIdx(Integer wikiIdx) {
			this.wikiIdx = wikiIdx;
		}
	}
}
