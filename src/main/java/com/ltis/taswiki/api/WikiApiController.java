package com.ltis.taswiki.api;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.admin.service.AdminWikiService;
import com.ltis.taswiki.web.space.service.SpaceService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.parser.service.WikiFunctionService;

/**
 * 위키 기능 버튼과 공간 권한 목록 (R-022: DWR WikiFunctionService·spaceService, AdminWikiService.entityDeleteWiki 대체).
 */
@Controller
public class WikiApiController {

	/** 위키 삭제·잠금 버튼을 보여 주는 등급 (wiki/show.jsp와 같음) */
	private static final Integer[] WIKI_MANAGER_GRADES = { 3, 8, 9 };

	@Resource(name = "wikiFunctionServiceImpl")
	private WikiFunctionService wikiFunctionService;

	@Resource(name = "adminWikiService")
	private AdminWikiService adminWikiService;

	@Resource(name = "spaceService")
	private SpaceService spaceService;

	/** 공감하기. data: 공감 수(성공), -1 이미 공감, -2 오류, -3 본인 글 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/agree", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> agree(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx)
			throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(wikiFunctionService.updateAgreeUserInsert(wikiIdx, loginUser.getWeUserIdx()));
	}

	/** 신고하기 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/report", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> report(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx)
			throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.message(wikiFunctionService.addWikiQuota(wikiIdx));
	}

	/** 위키 잠금 (등급 3·8·9) */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/protect", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> protect(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx)
			throws Throwable {
		ApiResponses.requireGrade(loginUser, WIKI_MANAGER_GRADES);
		return ApiResponses.message(wikiFunctionService.updateWikiProdectStatus(wikiIdx));
	}

	/** 위키 삭제 (등급 3·8·9). data: {flag: success|fail, msg} */
	@RequestMapping(value = "/api/wikis/{wikiIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> delete(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestParam("revision") Integer revision) throws Throwable {
		ApiResponses.requireGrade(loginUser, WIKI_MANAGER_GRADES);
		return ApiResponses.ok(adminWikiService.entityDeleteWiki(wikiIdx, revision, loginUser.getWeUserIdx()));
	}

	/** 공간의 그룹별 권한 목록 (공간 만들기·수정 화면) */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/authority/groups", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> spaceGroupAuthority(@LoginUser MemberSessionVo loginUser,
			@PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(spaceService.groupSelectedList(spaceIdx));
	}

	/** 공간의 회원별 권한 목록 (공간 만들기·수정 화면) */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/authority/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> spaceUserAuthority(@LoginUser MemberSessionVo loginUser,
			@PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(spaceService.userSelectedList(spaceIdx));
	}
}
