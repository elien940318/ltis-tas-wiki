/**
 * @FileName  : MsgException
 * @Project   : NightHawk
 * @Date      : 2011-12-05
 * @작성자    : @author Yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.framework.exception;

/**
 * [지울 후보] 안내 문구를 담는 옛 예외. 쓰는 곳이 없다.
 */
@SuppressWarnings("serial")
public class MsgException extends RuntimeException {

	public MsgException() {
        super();
    }

    public MsgException(String message, Throwable cause) {
        super(message, cause);
    }

    public MsgException(String message) {
        super(message);
    }

    public MsgException(Throwable cause) {
        super(cause);
    }
}
