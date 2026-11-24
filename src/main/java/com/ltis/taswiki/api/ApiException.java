package com.ltis.taswiki.api;

import javax.servlet.http.HttpServletResponse;

/**
 * REST API(/api/**) 오류. 공통 예외 처리기가 HTTP 상태와 JSON 오류 본문으로 바꾼다.
 * 규칙: sdd/01_planning/05_api/api-conventions.md
 */
public class ApiException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final int status;
	private final String code;

	public ApiException(int status, String code, String message) {
		super(message);
		this.status = status;
		this.code = code;
	}

	public int getStatus() {
		return status;
	}

	public String getCode() {
		return code;
	}

	public static ApiException badRequest(String message) {
		return new ApiException(HttpServletResponse.SC_BAD_REQUEST, "BAD_REQUEST", message);
	}

	public static ApiException unauthorized() {
		return new ApiException(HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "로그인이 필요합니다.");
	}

	/** 409: 다른 사람이 먼저 바꿈(리비전 충돌 등, 2026-11-25 R-016) */
	public static ApiException conflict(String message) {
		return new ApiException(HttpServletResponse.SC_CONFLICT, "CONFLICT", message);
	}

	public static ApiException forbidden() {
		return new ApiException(HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", "권한이 없습니다.");
	}

	public static ApiException notFound(String message) {
		return new ApiException(HttpServletResponse.SC_NOT_FOUND, "NOT_FOUND", message);
	}
}
