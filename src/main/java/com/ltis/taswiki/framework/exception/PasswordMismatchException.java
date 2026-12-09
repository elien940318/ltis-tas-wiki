/**
 * @FileName  : PasswordMismatchException.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.framework.exception;

/**
 * [옛 구조] 로그인 비밀번호가 맞지 않음을 알리는 예외.
 *
 * @author bluepoet
 *
 */
public class PasswordMismatchException extends Exception {
	public PasswordMismatchException() {
		super();
	}

	public PasswordMismatchException(String message, Throwable cause) {
		super(message, cause);
	}

	public PasswordMismatchException(String message) {
		super(message);
	}

	public PasswordMismatchException(Throwable cause) {
		super(cause);
	}
}