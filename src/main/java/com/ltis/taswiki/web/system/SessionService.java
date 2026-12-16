/**
 * @FileName  : SessionService.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 1.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system;

import com.ltis.taswiki.web.system.security.AuthenticationUtils;
import com.ltis.taswiki.web.system.security.MetanetAuthorityType;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * [옛 구조] 보안 표현식에서 로그인 회원의 역할을 확인하는 도우미.
 *
 * @author bluepoet
 *
 */
public class SessionService {
	/**
	 * 로그인 유무를 확인한다.
	 *
	 * @return
	 */
	public boolean isAuthenticated() {
		return AuthenticationUtils.isAuthenticated();
	}

	/**
	 * null을 리턴하지 않는다. 비로그인의 경우 비로그인 객체를 리턴한다.
	 *
	 * @return
	 */
	public MemberSessionVo getLoginUser() {
		return AuthenticationUtils.getMetanetUser();
	}

	/**
	 * 로그인 사용자가 특정 ROLE을 가지고 있는가?
	 *
	 * @param authorityType
	 * @return
	 */
	public boolean hasRole(MetanetAuthorityType authorityType) {
		return AuthenticationUtils.hasRole(authorityType);
	}
}