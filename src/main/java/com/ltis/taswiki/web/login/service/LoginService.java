/**
 * @FileName  : LoginService.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 12.
 * @작성자      : @author inamhui

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.login.service;


import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.BaseObjectBean;
import com.ltis.taswiki.web.vo.MemberSessionVo;


/**
 * @author yion
 *
 */
public interface LoginService {

	/**
	 * 회원 기본, 회원 확장 정보 조회 (로그인 유저)
	 * @param id
	 * @return
	 * @throws Throwable
	 */
	MemberSessionVo getRowWeUserById(String id) throws Throwable;

	/**
	 * 특정 키로 넘어온 값을 암호화한다.
	 * @param passKey
	 * @param passVal
	 * @return
	 * @throws Throwable
	 */
	String getEncryptPassword(String passKey, String passVal) throws Throwable;

	/**
	 * 회원 기본·프로필 정보를 저장한다. 계정은 관리자 승인 전(WE_USER_AUTH_YN = 'N') 상태로 저장한다. (R-033)
	 * @param weUser
	 * @return 1이면 성공
	 * @throws Throwable
	 */
	int registUser(WeUser weUser) throws Throwable;

	/**
	 * 사용자의 아이디를 찾아온다.
	 * @param userPassword
	 * @param userName
	 * @return
	 * @throws Throwable
	 */
	BaseObjectBean findUserId(String userPassword, String userNick) throws Throwable;


	/**
	 * 로그인하고 최종방문날짜를 업데이트한다.
	 * @param userIdx
	 */
	void updateLastVisitDate(int userIdx);
}
