package com.ltis.taswiki.api;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.main.dashboard.svc.DashboardSVC;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 대시보드 API (39-dashboard-screen, R-019 9-3). 옛 JSP /dashboard와 그 펼치기(/moreitem/{type})를 대체한다.
 * 회원 번호는 세션. 목록·수는 볼 수 있는 공간만(쿼리의 CommonSQL.viewableSpace, R-043). 키워드는 GET /api/tags(34).
 */
@Controller
public class DashboardApiController {

	@Autowired
	private DashboardSVC dashboardSVC;

	/** {spaceCount, wikiCount, ranking:{agree, favorite, point}} */
	@RequestMapping(value = "/api/dashboard", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> summary(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(dashboardSVC.getSummary(loginUser.getWeUserIdx()));
	}

	/** section: recent-wikis | all-wikis | spaces | notices | updates → {page, items, hasMore}(쪽마다 5건) */
	@RequestMapping(value = "/api/dashboard/{section}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> section(@LoginUser MemberSessionVo loginUser, @PathVariable("section") String section,
			@RequestParam(value = "page", required = false) Integer page) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(dashboardSVC.getSection(loginUser.getWeUserIdx(), section, page));
	}
}
