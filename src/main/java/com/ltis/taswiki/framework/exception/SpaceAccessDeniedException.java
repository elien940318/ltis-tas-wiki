package com.ltis.taswiki.framework.exception;

import javax.servlet.http.HttpServletResponse;

/**
 * 공간의 조회·수정·관리 권한이 없을 때 (R-043). 화면은 403 오류 페이지, /api/**는 403 FORBIDDEN JSON.
 */
public class SpaceAccessDeniedException extends GliderwikiException {

	private static final long serialVersionUID = 1L;

	public SpaceAccessDeniedException(String message) {
		super(message);
		setMessageCode("exception.space_access_denied.message");
		setLogLevel(LogLevel.INFO);
		// 기본 뷰(/error/error)는 실제 파일(ERROR.jsp)과 대소문자가 달라 리눅스(Docker)에서 찾지 못하고 404가 된다.
		// 403 화면을 지정한다(/space/** 경로는 오류 처리기 설정의 /error/space가 우선)
		setViewName("/ERROR403");
	}

	@Override
	public int getHttpStatusCode() {
		return HttpServletResponse.SC_FORBIDDEN;
	}
}
