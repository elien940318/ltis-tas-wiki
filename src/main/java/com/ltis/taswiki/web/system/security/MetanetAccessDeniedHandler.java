/**
 * @FileName  : MetanetAccessDeniedHandler.java
 * @Project   : NightHawk
 * @Date      : 2012. 10. 24.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;

import com.ltis.taswiki.api.ApiResponses;

/**
 * 권한 없는 요청(403) 처리: /api/**는 JSON, 화면 요청은 오류 화면.
 *
 * @author bluepoet
 *
 */
public class MetanetAccessDeniedHandler implements AccessDeniedHandler {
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

		if (!response.isCommitted()) {
			// 화면 요청은 요청 방식과 상관없이 403 오류 화면(ErrorPageController, /error)으로(48. 전에는 GET이면 JSP로 포워드)
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
		}
	}
}
