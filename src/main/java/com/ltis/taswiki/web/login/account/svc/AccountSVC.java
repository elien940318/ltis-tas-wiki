package com.ltis.taswiki.web.login.account.svc;

import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import com.ltis.taswiki.web.login.account.svc.impl.AccountSVCImpl;

/**
 * 로그인 전 계정 기능(첫 화면 통계·가입·아이디 찾기) 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 AccountSVCImpl, 업무 로직은 AccountBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface AccountSVC {

	/** 옛 첫 화면의 통계(사용자 결정 2026-11-26: 그대로 둔다). 방문은 옛 VisitCounter가 세션마다 한 번 센다 */
	Map<String, Object> homeStats(HttpServletRequest request);

	/** 가입. 아이디는 소문자로(R-034), 계정은 관리자 승인 전(R-033). 겹치면 409, 값이 맞지 않으면 400 */
	void join(String userId, String name, String nick, String password) throws Throwable;

	/** 아이디 찾기: 맞으면 가린 아이디. 닉네임이 없거나 비밀번호가 틀리면 같은 404(어느 쪽인지 알리지 않는다) */
	String findId(String nick, String password) throws Throwable;
}
