/**
 * @FileName  : GliderwikiAccessDeniedHandler.java
 * @Project   : NightHawk
 * @Date      : 2012. 10. 24.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import java.io.IOException;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.lang.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;

import com.ltis.taswiki.api.ApiResponses;

/**
 * @author bluepoet
 *
 */
public class GliderwikiAccessDeniedHandler implements AccessDeniedHandler {
	private String errorPage;

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException, ServletException {

		if (!response.isCommitted() && ApiResponses.isApiRequest(request)) {
			// REST API는 오류 화면 대신 403 JSON (R-022). CSRF 토큰이 없거나 틀리면 화면이 구분할 수 있게 코드를 따로 준다(R-026)
			if (accessDeniedException instanceof CsrfException) {
				ApiResponses.writeError(response, HttpServletResponse.SC_FORBIDDEN, "CSRF_INVALID", "보안 토큰이 없거나 맞지 않습니다. 화면을 새로고침한 뒤 다시 시도하세요.");
				return;
			}
			ApiResponses.writeError(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", "권한이 없습니다.");
			return;
		}

		if (!response.isCommitted() && !"GET".equalsIgnoreCase(request.getMethod())) {
			// GET이 아닌 요청을 오류 화면으로 포워드하면 레이아웃 헤더의 c:import(/menu/*)가 같은 방식(POST 등)으로
			// 불려 "POST not supported" 500이 났다(R-036). 레이아웃 없이 403 오류 페이지(web.xml)로 응답한다.
			request.setAttribute(WebAttributes.ACCESS_DENIED_403, accessDeniedException);
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		if (!response.isCommitted()) {
			// Put exception into request scope (perhaps of use to a view)
			request.setAttribute(WebAttributes.ACCESS_DENIED_403, accessDeniedException);

			// Set the 403 status code.
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);

			String errorUrl = request.getRequestURI();

			if (equalSpaceCreateFormUrl(errorUrl)) {
				response.addHeader("errorMessage", "auth.restrict");
			}

			dispatch(request, response);
		}
	}

	private boolean equalSpaceCreateFormUrl(String errorUrl) {
		if (StringUtils.equals("/space/createSpaceCheck", errorUrl)) {
			return true;
		}

		return false;
	}

	private void dispatch(HttpServletRequest request, HttpServletResponse response) throws ServletException,
			IOException {
		RequestDispatcher dispatcher = request.getRequestDispatcher(errorPage);
		dispatcher.forward(request, response);
	}

	public void setErrorPage(String errorPage) {
		this.errorPage = errorPage;
	}
}
