/**
 * @FileName  : MetanetLogoutHandler.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 1.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SimpleUrlLogoutSuccessHandler;

/**
 * 로그아웃 성공 처리: 세션을 끝내고 정해진 주소로 이동한다.
 *
 * @author bluepoet
 *
 */
public class MetanetLogoutHandler extends SimpleUrlLogoutSuccessHandler {
	Logger logger = LoggerFactory.getLogger(MetanetLogoutHandler.class);

	@Override
	public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
			throws IOException, ServletException {
		clearSession(request);

		super.onLogoutSuccess(request, response, authentication);
	}

	private void clearSession(HttpServletRequest request) {
		HttpSession session = request.getSession();
		session.invalidate();
	}
}