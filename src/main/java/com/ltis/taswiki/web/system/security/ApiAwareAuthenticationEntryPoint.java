package com.ltis.taswiki.web.system.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

import com.ltis.taswiki.api.ApiResponses;

/**
 * 로그인하지 않은 사용자가 보호된 경로를 요청했을 때.
 * REST API(/api/**)는 로그인 화면으로 보내지 않고 401 JSON으로 응답한다(R-022). 그 밖의 경로는 기존처럼 로그인 화면으로.
 */
public class ApiAwareAuthenticationEntryPoint extends LoginUrlAuthenticationEntryPoint {

	/** Security 4부터 로그인 화면 주소는 생성자로 받는다 */
	public ApiAwareAuthenticationEntryPoint(String loginFormUrl) {
		super(loginFormUrl);
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
			throws IOException, ServletException {
		if (ApiResponses.isApiRequest(request)) {
			ApiResponses.writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "로그인이 필요합니다.");
			return;
		}
		super.commence(request, response, authException);
	}
}
