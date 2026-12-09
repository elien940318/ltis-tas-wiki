package com.ltis.taswiki.framework.exception;

/**
 * 업로드 파일을 받을 수 없음(확장자·크기)을 알리는 예외. 안내 문구를 담는다.
 */
public class FilePermitMsgException extends RuntimeException {
	private static final long serialVersionUID = 1L;
	private String customMsg;


	// 생성자 
	public FilePermitMsgException(String customMsg) {
		this.customMsg = customMsg;
	}

	public String getCustomMsg() {
		return customMsg;
	}

	public void setCustomMsg(String customMsg) {
		this.customMsg = customMsg;
	}
}