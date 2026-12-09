/**
 * @FileName  : UserAuthenticationFailureHandler.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    : 41-login-join-screens(2026-11-26) 이동 주소를 이 앱 안의 경로로 제한, React 로그인 화면에는 실패 이유
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;

/**
 * 로그인 실패 처리: 실패 이동 주소를 이 앱 안의 경로로만 허용한다.
 *
 * 로그인 실패 이동. 폼의 spring-security-fail-redirect(관리자 로그인 JSP)로 보내고, 없거나 이 앱 안의 경로가 아니면
 * React 로그인 화면으로 보낸다(전에는 값과 Referer를 검사하지 않아 바깥 주소로 보낼 수 있었다, 41).
 * React 로그인 화면(/app/login)은 세션의 예외를 읽지 못하므로 이유를 주소에 붙인다: error=disabled(승인 대기, R-033) | bad
 *
 * @author bluepoet
 */
public class UserAuthenticationFailureHandler extends SimpleUrlAuthenticationFailureHandler {
	Logger logger = LoggerFactory.getLogger(UserAuthenticationFailureHandler.class);
	public static final String DEFAULT_FAIL_TARGET_PARAMETER = "spring-security-fail-redirect";
	/** 성공 이동 주소 파라미터. Security 3.0의 AbstractAuthenticationTargetUrlRequestHandler.DEFAULT_TARGET_PARAMETER(4.0에서 삭제)와 같은 값 */
	public static final String DEFAULT_TARGET_PARAMETER = "spring-security-redirect";
	/** React 로그인 화면 */
	public static final String LOGIN_PAGE = "/app/login";

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException, ServletException {
		logger.debug("login Error Message: {}", exception.getMessage(), exception);
		saveException(request, exception);

		RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();
		redirectStrategy.sendRedirect(request, response, failureUrl(request.getParameter(DEFAULT_FAIL_TARGET_PARAMETER),
				request.getParameter(DEFAULT_TARGET_PARAMETER), exception));
	}

	/** 실패 뒤 이동 주소(단위 테스트 AccountServiceTest) */
	public static String failureUrl(String failTarget, String forwardUrl, AuthenticationException exception) {
		String reason = exception instanceof DisabledException ? "disabled" : "bad";
		String entryUrl = isLocalPath(failTarget) ? failTarget : LOGIN_PAGE;
		if (entryUrl.equals(LOGIN_PAGE) || entryUrl.startsWith(LOGIN_PAGE + "?")) {
			return LOGIN_PAGE + "?error=" + reason;
		}
		if (StringUtils.isBlank(forwardUrl) || !isLocalPath(forwardUrl)) {
			return entryUrl;
		}
		return entryUrl + "&forwardUrl=" + forwardUrl;
	}

	/** 이 앱 안의 경로인지: /로 시작하고 //(다른 호스트)·역슬래시·줄바꿈이 없다 */
	public static boolean isLocalPath(String url) {
		return url != null && url.startsWith("/") && !url.startsWith("//") && url.indexOf('\\') < 0
				&& url.indexOf('\r') < 0 && url.indexOf('\n') < 0;
	}
}
