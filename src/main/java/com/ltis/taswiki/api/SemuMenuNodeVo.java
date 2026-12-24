package com.ltis.taswiki.api;

/**
 * 메뉴별 위키 트리의 메뉴 하나 (GET /api/semu-menus, 96-semu-menu-tree, R-096). 화면이 parentId로 트리를 만든다.
 * wikiIdx는 연결된 위키가 사용 중이고 보는 사람이 조회할 수 있을 때만 있다(R-043), 아니면 null.
 */
public class SemuMenuNodeVo {
	private String menuId;
	private String parentId;
	private String name;
	private String menuNo;
	private String level;
	private Long seq;
	private Integer wikiIdx;

	public String getMenuId() {
		return menuId;
	}

	public void setMenuId(String menuId) {
		this.menuId = menuId;
	}

	public String getParentId() {
		return parentId;
	}

	public void setParentId(String parentId) {
		this.parentId = parentId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getMenuNo() {
		return menuNo;
	}

	public void setMenuNo(String menuNo) {
		this.menuNo = menuNo;
	}

	public String getLevel() {
		return level;
	}

	public void setLevel(String level) {
		this.level = level;
	}

	public Long getSeq() {
		return seq;
	}

	public void setSeq(Long seq) {
		this.seq = seq;
	}

	public Integer getWikiIdx() {
		return wikiIdx;
	}

	public void setWikiIdx(Integer wikiIdx) {
		this.wikiIdx = wikiIdx;
	}
}
