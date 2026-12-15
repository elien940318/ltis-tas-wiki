package com.ltis.taswiki.api;

/**
 * 공간 목록 한 줄 (35-space-view-screens). MyBatis(SpaceViewDQM.xml)가 바로 채운다.
 * 관리자 회원 번호·설명처럼 목록 화면에 필요 없는 값은 넣지 않는다(api-conventions.md).
 */
public class SpaceListItemVo {
	private Integer spaceIdx;
	private String name;
	private String viewPrivacy;
	private String editPrivacy;
	private String adminNick;
	private String createdAt;
	private Integer wikiCount;
	private boolean favorited;

	public Integer getSpaceIdx() {
		return spaceIdx;
	}

	public void setSpaceIdx(Integer spaceIdx) {
		this.spaceIdx = spaceIdx;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getViewPrivacy() {
		return viewPrivacy;
	}

	public void setViewPrivacy(String viewPrivacy) {
		this.viewPrivacy = viewPrivacy;
	}

	public String getEditPrivacy() {
		return editPrivacy;
	}

	public void setEditPrivacy(String editPrivacy) {
		this.editPrivacy = editPrivacy;
	}

	public String getAdminNick() {
		return adminNick;
	}

	public void setAdminNick(String adminNick) {
		this.adminNick = adminNick;
	}

	public String getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(String createdAt) {
		this.createdAt = createdAt;
	}

	public Integer getWikiCount() {
		return wikiCount;
	}

	public void setWikiCount(Integer wikiCount) {
		this.wikiCount = wikiCount;
	}

	public boolean isFavorited() {
		return favorited;
	}

	public void setFavorited(boolean favorited) {
		this.favorited = favorited;
	}
}
