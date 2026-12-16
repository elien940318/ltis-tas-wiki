package com.ltis.taswiki.web.space.board.biz.dao.vo;

import com.ltis.taswiki.api.ApiException;

/**
 * 게시글 쓰기·수정 본문 {title, text} (38-space-board-screens). 본문은 일반 글자(사용자 결정), 저장 값은 원문 그대로
 * (R-025: 출력할 때 이스케이프. React는 글자로 출력한다).
 */
public class PostForm {

	/** WE_BBS_TITLE VARCHAR(200) */
	public static final int TITLE_MAX = 200;
	/** WE_BBS_TEXT TEXT(65535바이트, utf8 한 글자 3바이트) 안 */
	public static final int TEXT_MAX = 20000;
	/** 위키 댓글과 같다(WikiCommentBIZ.TEXT_MAX) */
	public static final int COMMENT_MAX = 1000;

	private String title;
	private String text;

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}

	/** 앞뒤 공백을 빼고 길이를 검사한다. 비었거나 길면 400 */
	public PostForm normalize() {
		title = required(title, TITLE_MAX, "제목");
		text = required(text, TEXT_MAX, "본문");
		return this;
	}

	public static String comment(String text) {
		return required(text, COMMENT_MAX, "댓글");
	}

	/** label은 받침으로 끝나는 말(제목·본문·댓글)이라 조사를 "을"·"은"으로 둔다 */
	static String required(String value, int max, String label) {
		String v = value == null ? "" : value.trim();
		if (v.isEmpty()) {
			throw ApiException.badRequest(label + "을 입력하세요.");
		}
		if (v.length() > max) {
			throw ApiException.badRequest(label + "은 " + max + "자까지 쓸 수 있습니다.");
		}
		return v;
	}
}
