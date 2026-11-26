package com.ltis.taswiki.framework.exception;

import javax.servlet.http.HttpServletResponse;

/**
 * 공간의 조회·수정·관리 권한이 없을 때 (R-043). 화면 요청은 403 오류 화면(/error), /api/**는 403 FORBIDDEN JSON.
 */
public class SpaceAccessDeniedException extends GliderwikiException {

	private static final long serialVersionUID = 1L;

	public SpaceAccessDeniedException(String message) {
		super(message);
		setMessageCode("exception.space_access_denied.message");
		setLogLevel(LogLevel.INFO);
	}

	@Override
	public int getHttpStatusCode() {
		return HttpServletResponse.SC_FORBIDDEN;
	}
}
