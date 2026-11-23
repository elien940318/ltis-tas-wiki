package com.ltis.taswiki.api;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.user.service.UserActionService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import com.ltis.taswiki.web.wiki.parser.service.WikiFunctionService;

/**
 * 회원·인맥·즐겨찾기·공간 가입 (R-022: DWR CommonService·UserActionService·WikiFunctionService 일부 대체).
 * 회원 번호는 브라우저가 보낸 값이 아니라 로그인 세션에서 가져온다.
 */
@Controller
public class UserApiController {

	@Resource(name = "commonService")
	private CommonService commonService;

	@Resource(name = "userActionService")
	private UserActionService userActionService;

	@Resource(name = "wikiFunctionServiceImpl")
	private WikiFunctionService wikiFunctionService;

	/** 승인된 회원 목록(가입일 역순). 닉네임·아이디·이름 중 하나로 거른다. 비밀번호 정보는 내보내지 않는다 */
	@RequestMapping(value = "/api/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> users(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "nick", required = false) String nick,
			@RequestParam(value = "email", required = false) String email,
			@RequestParam(value = "name", required = false) String name) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(UserSummaryVo.of(commonService.getWeUserList(loginUser.getWeUserIdx(), nick, email, name)));
	}

	/** 사용 중인 그룹 목록 */
	@RequestMapping(value = "/api/groups", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> groups(@LoginUser MemberSessionVo loginUser) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(commonService.getGroupList(loginUser.getWeUserIdx()));
	}

	/** 관심인맥 추가 */
	@RequestMapping(value = "/api/friends", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> addFriend(@LoginUser MemberSessionVo loginUser, @RequestBody FriendRequest request)
			throws Throwable {
		ApiResponses.requireLogin(loginUser);
		if (request.getTargetUserIdx() == null) {
			throw ApiException.badRequest("대상 회원이 없습니다.");
		}
		return ApiResponses.message(wikiFunctionService.addUserFriend(loginUser.getWeUserIdx(), request.getTargetUserIdx()));
	}

	/** 관심인맥 삭제. data: 바뀐 행 수 */
	@RequestMapping(value = "/api/friends/{targetUserIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteFriend(@LoginUser MemberSessionVo loginUser,
			@PathVariable("targetUserIdx") Integer targetUserIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(commonService.delRelation(loginUser.getWeUserIdx(), targetUserIdx));
	}

	/** 즐겨찾기 삭제. type: SPACE 또는 WIKI. data: 바뀐 행 수 */
	@RequestMapping(value = "/api/favorites/{type}/{targetIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteFavorite(@LoginUser MemberSessionVo loginUser, @PathVariable("type") String type,
			@PathVariable("targetIdx") Integer targetIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		if (!"SPACE".equals(type) && !"WIKI".equals(type)) {
			throw ApiException.badRequest("즐겨찾기 종류가 올바르지 않습니다.");
		}
		return ApiResponses.ok(commonService.delFavoriteByType(loginUser.getWeUserIdx(), type, targetIdx));
	}

	/**
	 * 공간 가입 신청 취소(CANCEL), 초대 수락(APPROVE)·거절(REJECT). 본인 건만 바꾼다.
	 * data: {rtnResult: 성공이면 공간 번호·실패면 0, rtnStatus, rtnMsg}
	 */
	@RequestMapping(value = "/api/space-joins/{joinIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateSpaceJoin(@LoginUser MemberSessionVo loginUser, @PathVariable("joinIdx") Integer joinIdx,
			@RequestBody SpaceJoinRequest request) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(userActionService.updateSpaceJoinStatus(loginUser.getWeUserIdx(), joinIdx,
				request.getSpaceIdx(), request.getStatus()));
	}

	public static class FriendRequest {
		private Integer targetUserIdx;

		public Integer getTargetUserIdx() {
			return targetUserIdx;
		}

		public void setTargetUserIdx(Integer targetUserIdx) {
			this.targetUserIdx = targetUserIdx;
		}
	}

	public static class SpaceJoinRequest {
		private Integer spaceIdx;
		private String status;

		public Integer getSpaceIdx() {
			return spaceIdx;
		}

		public void setSpaceIdx(Integer spaceIdx) {
			this.spaceIdx = spaceIdx;
		}

		public String getStatus() {
			return status;
		}

		public void setStatus(String status) {
			this.status = status;
		}
	}
}
