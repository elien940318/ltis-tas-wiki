/**
 * @FileName  : MainController.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 11.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.main.controller;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;

import org.apache.commons.lang.StringUtils;
import com.ltis.taswiki.web.main.service.MainService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.list.LegacyRedirects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;


/**
 * 첫 화면(/, 41에서 옮김), 검색·대시보드 옛 주소.
 * 대시보드는 React(/app/dashboard, 39-dashboard-screen). 로그인 성공 기본 주소·헤더 로고·메뉴 "둘러보기"가 /dashboard를 쓴다.
 *
 * @author bluepoet
 */

@Controller
public class MainController {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Resource(name = "mainService")
	private MainService mainService;


	/**
	 * 인덱스 - 최초 접근시 인스톨 여부 판단하여 인덱스로 리턴한다. 
	 * @param loginUser
	 * @param request
	 * @param model
	 * @return
	 */
	@RequestMapping(value = { "", "/index" }, method = RequestMethod.GET)
	public String home(@LoginUser MemberSessionVo loginUser, HttpServletRequest request, ModelMap model) {
		Cookie[] cookies = request.getCookies();
		
		
		logger.debug("##cookies : " + cookies);
		if (cookies != null) {
			for (int i = 0; i < cookies.length; i++) {
				logger.debug("cookie : " + cookies[i].getName());
				if (StringUtils.equals("SPRING_SECURITY_REMEMBER_ME_COOKIE", cookies[i].getName())) {
					return "redirect:/dashboard";
				}
			}
		}

		
		// R-015 5단계: 인스톨러 시절에는 DataSource의 드라이버 이름으로 설치 여부(MySQL·HSQL)를 판단했다. 인스톨러는 R-023에서 지웠다
		{
			// R-041: 로그인하지 않은 사용자에게는 위키 제목을 보여 주지 않는다
			List<Map<String, String>> bestWikiList = loginUser.isGuest() ? null : mainService.getHomeWikiList("best");
			List<Map<String, String>> recentWikiList = loginUser.isGuest() ? null : mainService.getHomeWikiList("recent");

			int allWikiCnt = mainService.getWikiCount();
			int allTagCnt = mainService.getTagCount();
			int myWikiCnt = mainService.getMyWikiCount(loginUser.getWeUserIdx());
			int myPeopleCnt = mainService.getMyPeopleCount(loginUser.getWeUserIdx());
			int toMePeopleCnt = mainService.getToMePeopleCount(loginUser.getWeUserIdx());

			model.addAttribute("bestWikiList", bestWikiList);
			model.addAttribute("recentWikiList", recentWikiList);
			// 개설된 wiki수와 총 태그갯수
			model.addAttribute("allWikiCnt", allWikiCnt);
			model.addAttribute("allTagCnt", allTagCnt);
			model.addAttribute("myWikiCnt", myWikiCnt);
			model.addAttribute("myPeopleCnt", myPeopleCnt);
			model.addAttribute("toMePeopleCnt", toMePeopleCnt);
			model.addAttribute("visitCountInfo", mainService.getVisitCount(request));
		}


		return "/index";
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
