package com.ltis.taswiki.api;

/** 키워드 목록의 한 줄 (GET /api/tags, 34-wiki-list-screens). 문서 수는 지금 리비전에 그 태그가 붙은 볼 수 있는 위키 수다 */
public class TagCountVo {
	private String tag;
	private Integer wikiCount;

	public String getTag() {
		return tag;
	}

	public void setTag(String tag) {
		this.tag = tag;
	}

	public Integer getWikiCount() {
		return wikiCount;
	}

	public void setWikiCount(Integer wikiCount) {
		this.wikiCount = wikiCount;
	}
}
