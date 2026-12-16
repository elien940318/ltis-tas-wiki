package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.wiki.parser.svc.WikiFunctionSVC;
import com.ltis.taswiki.web.wiki.parser.biz.WikiFunctionBIZ;
import com.ltis.taswiki.web.wiki.delete.svc.WikiDeleteSVC;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 위키 기능 버튼 (R-022: DWR WikiFunctionService·AdminWikiService.entityDeleteWiki 대체. 공간 권한 목록 API는 36에서 공간 설정 API로 대체·삭제).
 */
@Controller
public class WikiApiController {

	@Autowired
	private WikiFunctionSVC wikiFunctionSVC;

	@Autowired
	private WikiDeleteSVC wikiDeleteSVC;

	// R-043: 공간 권한의 서버 판정
	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	/** 공감하기. data: 공감 수(성공), -1 이미 공감, -2 오류, -3 본인 글 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/agree", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> agree(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx)
			throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireViewWiki(loginUser, wikiIdx);
		return ApiResponses.ok(wikiFunctionSVC.updateAgreeUserInsert(wikiIdx, loginUser.getWeUserIdx()));
	}

	/** 신고하기 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/report", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> report(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx)
			throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireViewWiki(loginUser, wikiIdx);
		return ApiResponses.message(wikiFunctionSVC.addWikiQuota(wikiIdx));
	}

	/**
	 * 위키 삭제. 공간 수정 권한 + (등급 3·8·9 또는 처음 쓴 사람, R-051 43). 행은 남기고 삭제 플래그를 바꾼다(V7).
	 * data: {flag: success|fail, msg}
	 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> delete(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestParam("revision") Integer revision) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		// R-043: 공간은 위키 번호로 서버가 찾는다. 작성자도 서버가 찾는다(R-051)
		return ApiResponses.ok(wikiDeleteSVC.delete(loginUser, wikiIdx, revision));
	}
}
