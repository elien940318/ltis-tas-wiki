/**
 * @FileName  : MetanetWebSecurityExpressionHandler.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import com.ltis.taswiki.web.system.SessionService;
import org.springframework.security.access.expression.SecurityExpressionOperations;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.FilterInvocation;
import org.springframework.security.web.access.expression.DefaultWebSecurityExpressionHandler;


/**
 * leastLevel 표현식을 쓰게 하는 보안 표현식 처리기.
 *
 * @author bluepoet
 *
 */
public class MetanetWebSecurityExpressionHandler extends DefaultWebSecurityExpressionHandler {
	private SessionService sessionService;

	public void setSessionService(SessionService sessionService) {
		this.sessionService = sessionService;
	}

	/**
	 * leastLevel(n)을 쓰는 표현식 루트. Security 3.1부터 createEvaluationContext가 final이라
	 * 루트 객체를 만드는 메서드를 바꾼다(R-015). 설정 값은 상위 클래스의 기본 구현과 같다.
	 */
	@Override
	protected SecurityExpressionOperations createSecurityExpressionRoot(Authentication authentication, FilterInvocation fi) {
		MetanetSecurityExpressionRoot root = new MetanetSecurityExpressionRoot(authentication, fi, sessionService);
		root.setPermissionEvaluator(getPermissionEvaluator());
		root.setTrustResolver(new AuthenticationTrustResolverImpl());
		root.setRoleHierarchy(getRoleHierarchy());
		root.setDefaultRolePrefix("ROLE_");
		return root;
	}
}
