package com.ltis.taswiki.web.login.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.login.biz.LoginBIZ;
import com.ltis.taswiki.web.login.svc.LoginSVC;

/**
 * 로그인할 때 회원 조회(Spring Security의 MetanetUserDetailService·UserIdPasswordAuthenticationService가 부른다) 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 LoginBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class LoginSVCImpl implements LoginSVC {

	@Autowired
	private LoginBIZ loginBIZ;

	@Override
	public MemberSessionVo getRowWeUserById(String id) throws Throwable {
		return loginBIZ.getRowWeUserById(id);
	}

	@Override
	public String getLoginPassword(String userId) throws Throwable {
		return loginBIZ.getLoginPassword(userId);
	}

	@Override
	public void updateLastVisitDate(int userIdx) {
		loginBIZ.updateLastVisitDate(userIdx);
	}
}
