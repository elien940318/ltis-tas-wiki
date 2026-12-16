/**
 * @FileName  : MetanetSecurityExpressionRoot.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import com.ltis.taswiki.web.system.SessionService;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.FilterInvocation;
import org.springframework.security.web.access.expression.WebSecurityExpressionRoot;


/**
 * 보안 설정의 leastLevel(n) 표현식(회원 등급이 n 이상).
 *
 * @author bluepoet
 *
 */
public class MetanetSecurityExpressionRoot extends WebSecurityExpressionRoot {

	private SessionService sessionService;

	/**
	 * @param a
	 * @param fi
	 */
	public MetanetSecurityExpressionRoot(Authentication a, FilterInvocation fi, SessionService sessionService) {
		super(a, fi);
		this.sessionService = sessionService;
	}

	public boolean leastLevel(int userLevel) {
		MemberSessionVo memberSessionVo = sessionService.getLoginUser();

		if (memberSessionVo == null) {
			return false;
		}

		boolean allowed = memberSessionVo.getWeGrade() >= userLevel;

		return allowed;
	}

}
