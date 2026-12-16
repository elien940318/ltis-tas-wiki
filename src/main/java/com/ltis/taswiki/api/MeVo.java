package com.ltis.taswiki.api;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 로그인 회원 요약 (GET /api/me, R-019). 비밀번호 관련 값은 "변경 필요 여부"만 넣는다.
 */
public class MeVo {
	private Integer userIdx;
	private String userId;
	private String nick;
	private Integer grade;
	private boolean admin;
	private boolean passwordChangeRequired;

	public static MeVo of(MemberSessionVo loginUser) {
		MeVo vo = new MeVo();
		vo.userIdx = loginUser.getWeUserIdx();
		vo.userId = loginUser.getWeUserId();
		vo.nick = loginUser.getWeUserNick();
		vo.grade = loginUser.getWeGrade();
		vo.admin = Integer.valueOf(ApiResponses.ADMIN_GRADE).equals(loginUser.getWeGrade());
		vo.passwordChangeRequired = loginUser.isPasswordChangeRequired();
		return vo;
	}

	public Integer getUserIdx() {
		return userIdx;
	}

	public String getUserId() {
		return userId;
	}

	public String getNick() {
		return nick;
	}

	public Integer getGrade() {
		return grade;
	}

	public boolean isAdmin() {
		return admin;
	}

	public boolean isPasswordChangeRequired() {
		return passwordChangeRequired;
	}
}
