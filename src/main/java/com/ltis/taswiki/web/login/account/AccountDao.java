package com.ltis.taswiki.web.login.account;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 로그인 전 계정 쿼리(Account.xml, 41-login-join-screens) */
@Repository("accountDao")
public class AccountDao extends AutowiredSqlSessionDaoSupport {

	public boolean idTaken(String userId) {
		Integer n = getSqlSession().selectOne("Account.idTaken", userId);
		return n != null && n > 0;
	}

	public boolean nickTaken(String nick) {
		Integer n = getSqlSession().selectOne("Account.nickTaken", nick);
		return n != null && n > 0;
	}
}
