package com.ltis.taswiki.web.wiki.markdown;

/** 마크다운 원문이 {@link MarkdownRenderer#MAX_LENGTH}를 넘음 */
public class MarkdownTooLongException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public MarkdownTooLongException(int length) {
		super("문서가 너무 깁니다(" + length + "자, 최대 " + MarkdownRenderer.MAX_LENGTH + "자).");
	}
}
