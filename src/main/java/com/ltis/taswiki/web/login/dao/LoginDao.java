/**
 * @FileName  : LoginDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 12. 
 * @작성자      : @author inamhui

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.login.dao;

import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * @author inamhui
 *
 */
public interface LoginDao {
	/**
	 * 회원 정보를 조회한다 - 로그인 
	 * @param weUser
	 * @return
	 * @throws Throwable
	 */
	MemberSessionVo getRowWeUserById(WeUser weUser) throws Throwable;

	/** 로그인 비교용 비밀번호 저장 값. 탈퇴하지 않은 회원만 (R-018) */
	String getLoginPassword(String userId) throws Throwable;

	/** 비밀번호 저장 값과 변경 필요 플래그 (R-018, R-034) */
	int updatePassword(int userIdx, String encodedPassword, String resetYn) throws Throwable;

}
