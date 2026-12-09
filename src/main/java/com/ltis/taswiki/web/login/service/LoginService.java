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
import com.ltis.taswiki.web.vo.MemberSessionVo;


/**
 * [옛 구조] 로그인 회원 조회·비밀번호 변경·마지막 방문 시각 서비스 인터페이스. 비밀번호 저장 값은 getLoginPassword로 따로 읽는다.
 *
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
	 * 로그인 비교용 비밀번호 저장 값({bcrypt}…). 탈퇴하지 않은 회원만. 없으면 null (R-018).
	 * 세션 객체(MemberSessionVo)에는 담지 않는다. 전에는 getEncryptPassword(회원별 키, 평문)로 암호화해 비교했다.
	 */
	String getLoginPassword(String userId) throws Throwable;

	/**
	 * 비밀번호 저장 값과 "다음 로그인 때 변경" 플래그를 바꾼다 (R-018, R-034).
	 * @param encodedPassword PasswordService.encode 결과
	 * @param resetYn Y면 다음 로그인 때 바꿔야 함(관리자 초기화)
	 * @return 바뀐 행 수
	 */
	int updatePassword(int userIdx, String encodedPassword, String resetYn) throws Throwable;

	/**
	 * 회원 기본·프로필 정보를 저장한다. 계정은 관리자 승인 전(WE_USER_AUTH_YN = 'N') 상태로 저장한다. (R-033)
	 * @param weUser
	 * @return 1이면 성공
	 * @throws Throwable
	 */
	int registUser(WeUser weUser) throws Throwable;

	/**
	 * 아이디 찾기(41): 닉네임·비밀번호가 맞으면 가린 아이디, 아니면 null(어느 쪽이 틀렸는지 알리지 않는다)
	 * @param userPassword
	 * @param userName
	 * @return
	 * @throws Throwable
	 */
	String findUserId(String userPassword, String userNick) throws Throwable;


	/**
	 * 로그인하고 최종방문날짜를 업데이트한다.
	 * @param userIdx
	 */
	void updateLastVisitDate(int userIdx);
}
