package com.ltis.taswiki.web.system.interceptor;

import java.io.IOException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.HandlerInterceptor;

import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.web.system.security.AuthenticationUtils;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * 관리자가 비밀번호를 초기화한 회원은 비밀번호를 바꾸기 전까지 다른 기능을 쓸 수 없다 (R-034, 2026-11-24 사용자 결정 "첫 로그인 때 바꾸도록").
 * <ul>
 * <li>허용: 비밀번호 변경 화면·저장({@value #CHANGE_PATH}), 레이아웃 조각(/menu/**). 로그아웃은 보안 필터가 처리해서 여기를 지나지 않는다.</li>
 * <li>그 밖의 GET 화면은 {@value #CHANGE_PATH}로 이동, /api/**는 403 PASSWORD_CHANGE_REQUIRED, 그 밖의 요청은 403.</li>
 * </ul>
 * 상태는 세션 객체(MemberSessionVo.weUserPwdResetYn)로 본다. 비밀번호를 바꾸면 컨트롤러가 세션 객체를 N으로 바꾼다.
 */
public class PasswordChangeRequiredInterceptor implements HandlerInterceptor {

	public static final String CHANGE_PATH = "/user/password";

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
		MemberSessionVo loginUser = AuthenticationUtils.getGliderwikiUser();
		if (loginUser == null || !loginUser.isPasswordChangeRequired()) {
			return true;
		}

		String path = pathOf(request);
		if (isAllowed(path)) {
			return true;
		}

		if (ApiResponses.isApiRequest(request)) {
			ApiResponses.writeError(response, HttpServletResponse.SC_FORBIDDEN, "PASSWORD_CHANGE_REQUIRED",
					"비밀번호를 바꾼 뒤 이용할 수 있습니다.");
		} else if ("GET".equalsIgnoreCase(request.getMethod())) {
			response.sendRedirect(request.getContextPath() + CHANGE_PATH);
		} else {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
		}
		return false;
	}

	static boolean isAllowed(String path) {
		return CHANGE_PATH.equals(path) || path.startsWith("/menu/");
	}

	private static String pathOf(HttpServletRequest request) {
		String uri = request.getRequestURI();
		String context = request.getContextPath();
		if (context != null && context.length() > 0 && uri.startsWith(context)) {
			uri = uri.substring(context.length());
		}
		return uri;
	}
}
