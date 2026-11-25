package com.ltis.taswiki.api;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.user.service.UserActionService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import com.ltis.taswiki.web.user.myinfo.MyInfoService;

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

	@Resource(name = "myInfoService")
	private MyInfoService myInfoService;

	/** 관심인맥 추가 */
	@RequestMapping(value = "/api/friends", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> addFriend(@LoginUser MemberSessionVo loginUser, @RequestBody FriendRequest request)
			throws Throwable {
		ApiResponses.requireLogin(loginUser);
		// 40: 지운 인맥도 다시 추가되게 MyInfoService로 옮김
		return ApiResponses.message(myInfoService.addFriend(loginUser.getWeUserIdx(), request.getTargetUserIdx()));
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
