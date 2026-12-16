package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.wiki.move.svc.WikiMoveSVC;
import com.ltis.taswiki.web.wiki.move.biz.WikiMoveBIZ;
import java.util.Map;


import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 위키 이동 API (65-wiki-move, R-066). 회원은 로그인 세션, 원래 공간은 서버가 위키 번호로 찾는다(R-043).
 * 세 경로 모두 처음 쓴 사람 또는 등급 9 + 원래 공간 수정 권한, 옮길 공간은 수정 권한을 검사한다(WikiMoveBIZ).
 */
@Controller
public class WikiMoveApiController {

	@Autowired
	private WikiMoveSVC wikiMoveSVC;

	/** 옮길 수 있는 공간 [{spaceIdx, name, current}] */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/move/spaces", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> spaces(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(wikiMoveSVC.spaces(loginUser, wikiIdx));
	}

	/** 그 공간에서 부모로 고를 수 있는 문서 [{wikiIdx, title, level}](트리 순서) */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/move/parents", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> parents(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestParam(value = "spaceIdx", required = false) Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(wikiMoveSVC.parents(loginUser, wikiIdx, spaceIdx));
	}

	/** 옮기기. parentIdx가 없으면 spaceIdx 공간의 맨 위. data: {wikiIdx, spaceIdx, parentIdx, moved} */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/move", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> move(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestBody MoveRequest request) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(wikiMoveSVC.move(loginUser, wikiIdx, request.getSpaceIdx(), request.getParentIdx()));
	}

	public static class MoveRequest {
		private Integer spaceIdx;
		private Integer parentIdx;

		public Integer getSpaceIdx() {
			return spaceIdx;
		}

		public void setSpaceIdx(Integer spaceIdx) {
			this.spaceIdx = spaceIdx;
		}

		public Integer getParentIdx() {
			return parentIdx;
		}

		public void setParentIdx(Integer parentIdx) {
			this.parentIdx = parentIdx;
		}
	}
}
