package com.ltis.taswiki.web.error;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.util.HtmlUtils;

import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.framework.exception.GliderwikiHandlerExceptionResolver;

/**
 * 오류 화면 (48, R-044). 전에는 JSP(WEB-INF/views/error/*.jsp)였다.
 *
 * TasWikiWebConfig의 ErrorPageRegistrar가 모든 오류 상태를 이 주소(/error)로 보낸다. 오류를 일으킨 요청의 방식이 그대로
 * 오므로 모든 방식을 받는다.
 * - 원래 주소가 /api/**이면 JSON 오류(api-conventions.md). 예외 처리기·보안 처리기가 JSON을 이미 쓴 경우에는 여기로 오지 않고,
 *   처리기가 없는 주소(없는 API 404 등)만 온다.
 * - 그 밖에는 HTML 한 장. 안내 문구는 예외 처리기가 메시지 코드로 만든 값(요청 속성)이거나 상태별 기본 문구다.
 *   예외의 메시지·원인·스택은 내보내지 않는다(R-044).
 * 화면 파일·외부 자원을 쓰지 않으므로 로그인 전에도, 화면 빌드가 없어도 그려진다.
 */
@Controller
public class ErrorPageController {

	static final String PATH = "/error";

	@RequestMapping(PATH)
	public void error(HttpServletRequest request, HttpServletResponse response) throws IOException {
		int status = statusOf(request, response);
		if (isApi(request)) {
			ApiResponses.writeError(response, status, apiCode(status), defaultMessage(status));
			return;
		}

		Object attr = request.getAttribute(GliderwikiHandlerExceptionResolver.ERROR_MESSAGE_ATTRIBUTE);
		String message = attr instanceof String && !((String) attr).isEmpty() ? (String) attr : defaultMessage(status);

		response.setStatus(status);
		response.setContentType("text/html;charset=UTF-8");
		response.setHeader("Cache-Control", "no-store");
		PrintWriter out = response.getWriter();
		out.write(html(status, message));
		out.flush();
	}

	static int statusOf(HttpServletRequest request, HttpServletResponse response) {
		Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
		if (code instanceof Integer && (Integer) code >= 400) {
			return (Integer) code;
		}
		// 주소를 직접 연 경우(오류 없이 /error)
		return HttpServletResponse.SC_NOT_FOUND;
	}

	/** 오류를 일으킨 원래 주소가 /api/**인가 */
	static boolean isApi(HttpServletRequest request) {
		Object uri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
		if (!(uri instanceof String)) {
			return false;
		}
		String path = (String) uri;
		String context = request.getContextPath();
		if (context != null && !context.isEmpty() && path.startsWith(context)) {
			path = path.substring(context.length());
		}
		return path.startsWith(ApiResponses.API_PREFIX);
	}

	static String apiCode(int status) {
		switch (status) {
		case HttpServletResponse.SC_BAD_REQUEST:
			return "BAD_REQUEST";
		case HttpServletResponse.SC_UNAUTHORIZED:
			return "UNAUTHORIZED";
		case HttpServletResponse.SC_FORBIDDEN:
			return "FORBIDDEN";
		case HttpServletResponse.SC_NOT_FOUND:
			return "NOT_FOUND";
		case HttpServletResponse.SC_METHOD_NOT_ALLOWED:
			return "METHOD_NOT_ALLOWED";
		default:
			return status >= 500 ? "INTERNAL_ERROR" : "BAD_REQUEST";
		}
	}

	static String title(int status) {
		switch (status) {
		case HttpServletResponse.SC_BAD_REQUEST:
			return "요청이 올바르지 않습니다";
		case HttpServletResponse.SC_UNAUTHORIZED:
			return "로그인이 필요합니다";
		case HttpServletResponse.SC_FORBIDDEN:
			return "권한이 없습니다";
		case HttpServletResponse.SC_NOT_FOUND:
			return "페이지를 찾을 수 없습니다";
		case HttpServletResponse.SC_METHOD_NOT_ALLOWED:
			return "지원하지 않는 요청 방식입니다";
		default:
			return status >= 500 ? "처리 중 오류가 발생했습니다" : "요청을 처리하지 못했습니다";
		}
	}

	static String defaultMessage(int status) {
		switch (status) {
		case HttpServletResponse.SC_BAD_REQUEST:
			return "요청 값이 올바르지 않습니다.";
		case HttpServletResponse.SC_UNAUTHORIZED:
			return "로그인한 뒤 다시 시도하세요.";
		case HttpServletResponse.SC_FORBIDDEN:
			return "권한이 없습니다.";
		case HttpServletResponse.SC_NOT_FOUND:
			return "주소가 바뀌었거나 지워졌습니다.";
		case HttpServletResponse.SC_METHOD_NOT_ALLOWED:
			return "지원하지 않는 요청 방식입니다.";
		default:
			return status >= 500 ? "처리 중 오류가 발생했습니다. 관리자에게 문의하세요." : "요청을 처리하지 못했습니다.";
		}
	}

	static String html(int status, String message) {
		String t = HtmlUtils.htmlEscape(title(status));
		String m = HtmlUtils.htmlEscape(message);
		return "<!doctype html>\n<html lang=\"ko\">\n<head>\n<meta charset=\"utf-8\">\n"
				+ "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
				+ "<title>" + t + " - TAS Wiki</title>\n"
				+ "<style>body{margin:0;font-family:system-ui,-apple-system,'Segoe UI','Malgun Gothic',sans-serif;"
				+ "background:#f8f9fa;color:#212529}main{max-width:480px;margin:15vh auto 0;padding:0 16px}"
				+ "p.code{color:#868e96;font-size:14px;margin:0}h1{font-size:22px;margin:8px 0 12px}"
				+ "a{display:inline-block;margin-top:16px;padding:8px 16px;border-radius:4px;background:#228be6;color:#fff;"
				+ "text-decoration:none}</style>\n</head>\n<body>\n<main>\n"
				+ "<p class=\"code\">" + status + "</p>\n"
				+ "<h1>" + t + "</h1>\n"
				+ "<p id=\"message\">" + m + "</p>\n"
				+ "<a href=\"/\">처음으로</a>\n"
				+ "</main>\n</body>\n</html>\n";
	}
}
