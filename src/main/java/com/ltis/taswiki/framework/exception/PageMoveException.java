package com.ltis.taswiki.framework.exception;

/**
 * [지울 후보] 화면 이동용 옛 예외. 쓰는 곳이 없다.
 */
public class PageMoveException extends RuntimeException {

	private static final long serialVersionUID = 1L;
	private String alertMsg;
	private String gotoUrl;
	private int status;
	
	public PageMoveException(String alertMsg, String gotoUrl, int status) {
		this.alertMsg = alertMsg;
		this.gotoUrl = gotoUrl;
		this.status = status;
	}	

	public String getAlertMsg() {
		return alertMsg;
	}

	public void setAlertMsg(String alertMsg) {
		this.alertMsg = alertMsg;
	}

	public String getGotoUrl() {
		return gotoUrl;
	}

	public void setGotoUrl(String gotoUrl) {
		this.gotoUrl = gotoUrl;
	}

	public int getStatus() {
		return status;
	}

	public void setStatus(int status) {
		this.status = status;
	}
}
