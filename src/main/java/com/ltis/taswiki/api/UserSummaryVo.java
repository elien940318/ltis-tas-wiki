package com.ltis.taswiki.api;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.ltis.taswiki.web.domain.WeUser;

/**
 * API로 내보내는 회원 요약. 비밀번호·비밀번호 키·인증 코드는 넣지 않는다 (R-022).
 * 속성 이름은 기존 화면 스크립트가 쓰던 이름(we_user_idx 등)과 같다.
 */
public class UserSummaryVo {

	private Integer we_user_idx;
	private String we_user_id;
	private String we_user_nick;
	private String we_user_name;
	private Date we_user_join_date;
	private String we_user_auth_yn;
	private Date we_user_auth_date;

	public static UserSummaryVo of(WeUser user) {
		UserSummaryVo vo = new UserSummaryVo();
		vo.we_user_idx = user.getWe_user_idx();
		vo.we_user_id = user.getWe_user_id();
		vo.we_user_nick = user.getWe_user_nick();
		vo.we_user_name = user.getWe_user_name();
		vo.we_user_join_date = user.getWe_user_join_date();
		vo.we_user_auth_yn = user.getWe_user_auth_yn();
		vo.we_user_auth_date = user.getWe_user_auth_date();
		return vo;
	}

	public static List<UserSummaryVo> of(List<WeUser> users) {
		List<UserSummaryVo> list = new ArrayList<UserSummaryVo>();
		if (users != null) {
			for (WeUser user : users) {
				list.add(of(user));
			}
		}
		return list;
	}

	public Integer getWe_user_idx() {
		return we_user_idx;
	}

	public String getWe_user_id() {
		return we_user_id;
	}

	public String getWe_user_nick() {
		return we_user_nick;
	}

	public String getWe_user_name() {
		return we_user_name;
	}

	public Date getWe_user_join_date() {
		return we_user_join_date;
	}

	/** 승인 여부 Y/N (관리자 회원 상세에서 씀) */
	public String getWe_user_auth_yn() {
		return we_user_auth_yn;
	}

	public Date getWe_user_auth_date() {
		return we_user_auth_date;
	}
}
