/**
 * @FileName  : MainController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 11.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.main.controller;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.list.LegacyRedirects;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;


/**
 * 첫 화면·검색·대시보드 옛 주소. 화면은 모두 React다.
 * 첫 화면(/, /index)은 41-login-join-screens에서 React 로그인 화면(/app/login)으로 옮겼다.
 * 대시보드는 React(/app/dashboard, 39-dashboard-screen). 로그인 성공 기본 주소·헤더 로고·메뉴 "둘러보기"가 /dashboard를 쓴다.
 *
 * @author bluepoet
 */
@Controller
public class MainController {

	/**
	 * 첫 화면: 로그인했으면 대시보드, 아니면 로그인 화면(41). 로그인 화면이 필요할 때 보안 설정이 이 주소로 보낸다
	 * (로그인 뒤에는 저장된 요청으로 돌아간다). 자동 로그인 쿠키는 보안 필터가 먼저 처리해서 로그인한 상태로 온다
	 */
	@RequestMapping(value = { "", "/index" }, method = RequestMethod.GET)
	public String home(@LoginUser MemberSessionVo loginUser) {
		return loginUser.isGuest() ? "redirect:/app/login" : "redirect:/app/dashboard";
	}

	/**
	 * 검색 화면은 React(34-wiki-list-screens, 데이터는 GET /api/search/wikis). JSP 헤더의 검색창이 이 주소로 보낸다
	 */
	@RequestMapping(value = "/search", method = RequestMethod.GET)
	public String searchResult(@RequestParam(value = "qry", required = false) String qry) {
		return LegacyRedirects.search(qry);
	}

	/** 대시보드는 React(39-dashboard-screen, 데이터는 GET /api/dashboard…) */
	@RequestMapping(value = "/dashboard", method = RequestMethod.GET)
	public String dashboard() {
		return "redirect:/app/dashboard";
	}
}
