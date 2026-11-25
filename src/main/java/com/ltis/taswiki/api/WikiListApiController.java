package com.ltis.taswiki.api;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.list.WikiListService;

/**
 * 여러 공간을 가로지르는 위키 목록 API (34-wiki-list-screens, R-019 9-1).
 * 옛 화면 /wiki/mywiki, /search, /space/tag를 대체한다. 지금 볼 수 있는 공간의 것만 돌려준다(R-043).
 */
@Controller
public class WikiListApiController {

	@Resource(name = "wikiListService")
	private WikiListService wikiListService;

	/** 내가 만든 사용 중인 위키 */
	@RequestMapping(value = "/api/me/wikis", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> myWikis(@LoginUser MemberSessionVo loginUser) {
		return ApiResponses.ok(wikiListService.myWikis(ApiResponses.requireLogin(loginUser).getWeUserIdx()));
	}

	/** 제목·본문 검색 → {query, items, truncated} */
	@RequestMapping(value = "/api/search/wikis", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> search(@LoginUser MemberSessionVo loginUser, @RequestParam(value = "q", required = false) String q) {
		return ApiResponses.ok(wikiListService.search(ApiResponses.requireLogin(loginUser).getWeUserIdx(), q));
	}

	/** 키워드 목록 → [{tag, wikiCount}] */
	@RequestMapping(value = "/api/tags", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> tags(@LoginUser MemberSessionVo loginUser) {
		return ApiResponses.ok(wikiListService.tags(ApiResponses.requireLogin(loginUser).getWeUserIdx()));
	}

	/** 태그가 붙은 위키 → {query, items, truncated}. 태그는 쿼리 값(/·. 이 들어간 태그) */
	@RequestMapping(value = "/api/tags/wikis", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> tagWikis(@LoginUser MemberSessionVo loginUser, @RequestParam(value = "tag", required = false) String tag) {
		return ApiResponses.ok(wikiListService.tagWikis(ApiResponses.requireLogin(loginUser).getWeUserIdx(), tag));
	}
}
