package com.ltis.taswiki.framework.exception;

/**
 * 로그인할 때 회원을 찾지 못함을 알리는 예외.
 */
public class UserNotFoundException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	// 생성자
	public UserNotFoundException(String message) {
		super(message);
	}

	public UserNotFoundException(String message, Throwable cause) {
		super(message, cause);
	}

	public UserNotFoundException(Throwable cause) {
		super(cause);
	}
}