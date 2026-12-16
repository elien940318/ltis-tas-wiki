/**
 * @FileName  : JoinStatus.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 20. 
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.common.biz.dao.vo;

/**
 * 공간 가입 신청·초대 상태: APPROVE·REQUEST·CANCEL·REJECT·REAPPLICATION.
 *
 * @author bluepoet
 *
 */
public enum JoinStatus {
	APPROVE(0, "승인"),
	REQUEST(1, "대기"),
	CANCEL(2, "취소"),
	REJECT(3, "거절"),
	REAPPLICATION(4, "재신청");
	
	private int statusCode;
	private String statusName;
	
	JoinStatus(int statusCode, String statusName) {
		this.statusCode = statusCode;
		this.statusName = statusName;
	}
}
