package com.ltis.taswiki.api;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * 공간 메인의 위키 트리 한 칸 (35-space-view-screens). MyBatis(SpaceViewDQM.xml)가 평평하게 채우고
 * {@link com.ltis.taswiki.web.space.view.biz.dao.vo.WikiTree}가 children을 묶는다.
 * parentIdx(글타래 번호)·orderIdx(글타래 안 순서)·depthIdx(깊이)는 묶을 때만 쓰고 응답에는 내보내지 않는다.
 */
public class WikiTreeNodeVo {
	private Integer wikiIdx;
	private Integer parentIdx;
	private Integer orderIdx;
	private Integer depthIdx;
	private String title;
	private String format;
	private String authorNick;
	private String updatedAt;
	private Integer commentCount;
	private List<WikiTreeNodeVo> children = new ArrayList<WikiTreeNodeVo>();

	public Integer getWikiIdx() {
		return wikiIdx;
	}

	public void setWikiIdx(Integer wikiIdx) {
		this.wikiIdx = wikiIdx;
	}

	@JsonIgnore
	public Integer getParentIdx() {
		return parentIdx;
	}

	public void setParentIdx(Integer parentIdx) {
		this.parentIdx = parentIdx;
	}

	@JsonIgnore
	public Integer getOrderIdx() {
		return orderIdx;
	}

	public void setOrderIdx(Integer orderIdx) {
		this.orderIdx = orderIdx;
	}

	@JsonIgnore
	public Integer getDepthIdx() {
		return depthIdx;
	}

	public void setDepthIdx(Integer depthIdx) {
		this.depthIdx = depthIdx;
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

	public String getAuthorNick() {
		return authorNick;
	}

	public void setAuthorNick(String authorNick) {
		this.authorNick = authorNick;
	}

	/** yyyy-MM-dd HH:mm:ss 문자열(쿼리가 만든 값). 문자열 비교가 날짜 순서와 같다 */
	public String getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(String updatedAt) {
		this.updatedAt = updatedAt;
	}

	public Integer getCommentCount() {
		return commentCount;
	}

	public void setCommentCount(Integer commentCount) {
		this.commentCount = commentCount;
	}

	public List<WikiTreeNodeVo> getChildren() {
		return children;
	}

	public void setChildren(List<WikiTreeNodeVo> children) {
		this.children = children;
	}
}
