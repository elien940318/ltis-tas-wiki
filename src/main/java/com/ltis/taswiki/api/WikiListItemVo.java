package com.ltis.taswiki.api;

/**
 * 여러 공간을 가로지르는 위키 목록의 한 줄 (34-wiki-list-screens): 내 위키, 검색, 태그의 위키.
 * MyBatis(WikiListDQM.xml)가 바로 채운다. 날짜는 쿼리가 만든 문자열(yyyy-MM-dd HH:mm:ss) 그대로다.
 * 본문·작성자 번호 같은 값은 넣지 않는다(화면에 필요한 값만, api-conventions.md).
 */
public class WikiListItemVo {
	private Integer wikiIdx;
	private Integer spaceIdx;
	private String spaceName;
	private String title;
	private String format;
	private Integer revision;
	private String authorNick;
	private Integer viewCount;
	private Integer agreeCount;
	private String createdAt;
	private String updatedAt;

	public Integer getWikiIdx() {
		return wikiIdx;
	}

	public void setWikiIdx(Integer wikiIdx) {
		this.wikiIdx = wikiIdx;
	}

	public Integer getSpaceIdx() {
		return spaceIdx;
	}

	public void setSpaceIdx(Integer spaceIdx) {
		this.spaceIdx = spaceIdx;
	}

	public String getSpaceName() {
		return spaceName;
	}

	public void setSpaceName(String spaceName) {
		this.spaceName = spaceName;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getFormat() {
		return format;
	}

	public void setFormat(String format) {
		this.format = format;
	}

	public Integer getRevision() {
		return revision;
	}

	public void setRevision(Integer revision) {
		this.revision = revision;
	}

	public String getAuthorNick() {
		return authorNick;
	}

	public void setAuthorNick(String authorNick) {
		this.authorNick = authorNick;
	}

	public Integer getViewCount() {
		return viewCount;
	}

	public void setViewCount(Integer viewCount) {
		this.viewCount = viewCount;
	}

	public Integer getAgreeCount() {
		return agreeCount;
	}

	public void setAgreeCount(Integer agreeCount) {
		this.agreeCount = agreeCount;
	}

	public String getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(String createdAt) {
		this.createdAt = createdAt;
	}

	public String getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(String updatedAt) {
		this.updatedAt = updatedAt;
	}
}
