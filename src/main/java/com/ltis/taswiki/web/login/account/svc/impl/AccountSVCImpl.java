package com.ltis.taswiki.web.login.account.svc.impl;

import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.login.account.biz.AccountBIZ;
import com.ltis.taswiki.web.login.account.svc.AccountSVC;

/**
 * 로그인 전 계정 기능(첫 화면 통계·가입·아이디 찾기) 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 AccountBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class AccountSVCImpl implements AccountSVC {

	@Autowired
	private AccountBIZ accountBIZ;

	@Override
	public Map<String, Object> homeStats(HttpServletRequest request) {
		return accountBIZ.homeStats(request);
	}

	@Override
	public void join(String userId, String name, String nick, String password) throws Throwable {
		accountBIZ.join(userId, name, nick, password);
	}

	@Override
	public String findId(String nick, String password) throws Throwable {
		return accountBIZ.findId(nick, password);
	}
}
