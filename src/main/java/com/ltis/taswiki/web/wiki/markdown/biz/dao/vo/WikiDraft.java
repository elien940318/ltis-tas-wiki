package com.ltis.taswiki.web.wiki.markdown.biz.dao.vo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;

/**
 * 저장할 마크다운 위키 값(검사를 마친 값). 원문은 고치지 않는다(원문 보존, R-016).
 * 제목·태그·수정 사유만 앞뒤 공백을 지운다.
 */
public final class WikiDraft {

	public static final int TITLE_MAX = 200;
	public static final int TAG_MAX = 30;
	public static final int TAG_COUNT_MAX = 20;
	public static final int REASON_MAX = 100;

	private final String title;
	private final String markdown;
	private final List<String> tags;
	private final String editReason;

	private WikiDraft(String title, String markdown, List<String> tags, String editReason) {
		this.title = title;
		this.markdown = markdown;
		this.tags = Collections.unmodifiableList(tags);
		this.editReason = editReason;
	}

	/** 값이 틀리면 400(ApiException) */
	public static WikiDraft of(String title, String markdown, List<String> tags, String editReason) {
		String t = title == null ? "" : title.trim();
		if (t.isEmpty()) {
			throw ApiException.badRequest("제목을 입력하세요.");
		}
		if (t.length() > TITLE_MAX) {
			throw ApiException.badRequest("제목은 " + TITLE_MAX + "자까지 쓸 수 있습니다.");
		}
		if (markdown == null) {
			throw ApiException.badRequest("본문이 없습니다.");
		}
		if (markdown.length() > MarkdownRenderer.MAX_LENGTH) {
			throw ApiException.badRequest("본문은 " + MarkdownRenderer.MAX_LENGTH + "자까지 쓸 수 있습니다.");
		}
		Set<String> clean = new LinkedHashSet<String>();
		if (tags != null) {
			for (String tag : tags) {
				String v = tag == null ? "" : tag.trim();
				if (v.isEmpty()) {
					continue;
				}
				if (v.length() > TAG_MAX) {
					throw ApiException.badRequest("태그는 " + TAG_MAX + "자까지 쓸 수 있습니다: " + v.substring(0, TAG_MAX) + "…");
				}
				clean.add(v);
			}
		}
		if (clean.size() > TAG_COUNT_MAX) {
			throw ApiException.badRequest("태그는 " + TAG_COUNT_MAX + "개까지 붙일 수 있습니다.");
		}
		String reason = editReason == null ? "" : editReason.trim();
		if (reason.length() > REASON_MAX) {
			throw ApiException.badRequest("수정 사유는 " + REASON_MAX + "자까지 쓸 수 있습니다.");
		}
		return new WikiDraft(t, markdown, new ArrayList<String>(clean), reason);
	}

	public String getTitle() {
		return title;
	}

	public String getMarkdown() {
		return markdown;
	}

	public List<String> getTags() {
		return tags;
	}

	public String getEditReason() {
		return editReason;
	}
}
