package com.ltis.taswiki.web.login.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.login.svc.impl.LoginSVCImpl;

/**
 * 로그인할 때 회원 조회(Spring Security의 MetanetUserDetailService·UserIdPasswordAuthenticationService가 부른다) 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 LoginSVCImpl, 업무 로직은 LoginBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface LoginSVC {

	/**
	 * 회원 기본, 회원 확장 정보 조회 (로그인 유저)
	 * @param id
	 * @return
	 * @throws Throwable
	 */
	MemberSessionVo getRowWeUserById(String id) throws Throwable;

	/**
	 * 로그인 비교용 비밀번호 저장 값({bcrypt}…). 탈퇴하지 않은 회원만. 없으면 null (R-018).
	 * 세션 객체(MemberSessionVo)에는 담지 않는다. 전에는 getEncryptPassword(회원별 키, 평문)로 암호화해 비교했다.
	 */
	String getLoginPassword(String userId) throws Throwable;

	/**
	 * 로그인하고 최종방문날짜를 업데이트한다.
	 * @param userIdx
	 */
	void updateLastVisitDate(int userIdx);
}
