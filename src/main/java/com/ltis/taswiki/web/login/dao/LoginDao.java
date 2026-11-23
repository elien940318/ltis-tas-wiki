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

}
