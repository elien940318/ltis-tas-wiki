package com.ltis.taswiki.api;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * REST API(/api/**) 응답과 공통 검사.
 * 성공: HTTP 200, {"data": ...}  /  오류: 4xx·5xx, {"error": {"code": "...", "message": "..."}}
 * 규칙: sdd/01_planning/05_api/api-conventions.md
 */
public final class ApiResponses {

	public static final String API_PREFIX = "/api/";

	/** 관리자 등급 */
	public static final int ADMIN_GRADE = 9;

	private static final ObjectMapper MAPPER = new ObjectMapper();

	private ApiResponses() {
	}

	/** 성공 응답 본문 */
	public static Map<String, Object> ok(Object data) {
		Map<String, Object> body = new HashMap<String, Object>();
		body.put("data", data);
		return body;
	}

	/** {"message": ...} 형태의 성공 데이터 (처리 결과를 문장으로 알려 주던 기존 기능용) */
	public static Map<String, Object> message(String message) {
		Map<String, Object> data = new HashMap<String, Object>();
		data.put("message", message);
		return ok(data);
	}

	public static boolean isApiRequest(HttpServletRequest request) {
		String uri = request.getRequestURI();
		String context = request.getContextPath();
		if (context != null && context.length() > 0 && uri.startsWith(context)) {
			uri = uri.substring(context.length());
		}
		return uri.startsWith(API_PREFIX);
	}

	/** 오류 응답을 바로 쓴다 (예외 처리기, 인증 진입점, 접근 거부 처리기에서 사용) */
	public static void writeError(HttpServletResponse response, int status, String code, String message) throws IOException {
		Map<String, Object> error = new LinkedHashMap<String, Object>();
		error.put("code", code);
		error.put("message", message);
		Map<String, Object> body = new HashMap<String, Object>();
		body.put("error", error);

		response.setStatus(status);
		response.setContentType("application/json;charset=UTF-8");
		response.setCharacterEncoding("UTF-8");
		MAPPER.writeValue(response.getWriter(), body);
	}

	/** 로그인한 사용자를 돌려준다. 게스트면 401 */
	public static MemberSessionVo requireLogin(MemberSessionVo loginUser) {
		if (loginUser == null || loginUser.isGuest() || loginUser.getWeUserIdx() == null || loginUser.getWeUserIdx() <= 0) {
			throw ApiException.unauthorized();
		}
		return loginUser;
	}

	/** 로그인한 사용자의 등급이 grades 중 하나가 아니면 403 */
	public static MemberSessionVo requireGrade(MemberSessionVo loginUser, Integer... grades) {
		requireLogin(loginUser);
		List<Integer> allowed = Arrays.asList(grades);
		if (loginUser.getWeGrade() == null || !allowed.contains(loginUser.getWeGrade())) {
			throw ApiException.forbidden();
		}
		return loginUser;
	}

	/** 관리자(등급 9)가 아니면 403 */
	public static MemberSessionVo requireAdmin(MemberSessionVo loginUser) {
		requireLogin(loginUser);
		if (loginUser.getWeGrade() == null || loginUser.getWeGrade() < ADMIN_GRADE) {
			throw ApiException.forbidden();
		}
		return loginUser;
	}
}
