package com.ltis.taswiki.api;

import java.util.ArrayList;
import java.util.List;

import com.ltis.taswiki.web.common.biz.dao.vo.WikiFavoriteVo;

/**
 * 내 즐겨찾기 (GET /api/me/favorites, R-019). 화면에 필요한 값만 camelCase로 내보낸다.
 * 날짜(addedAt)는 쿼리가 만든 문자열(yyyy-MM-dd HH:mm:ss) 그대로다.
 */
public class FavoritesVo {
	private final List<Space> spaces = new ArrayList<Space>();
	private final List<Wiki> wikis = new ArrayList<Wiki>();

	public static FavoritesVo of(List<WikiFavoriteVo> spaceRows, List<WikiFavoriteVo> wikiRows) {
		FavoritesVo vo = new FavoritesVo();
		if (spaceRows != null) {
			for (WikiFavoriteVo row : spaceRows) {
				vo.spaces.add(new Space(row.getWeSpaceIdx(), row.getWeSpaceName(), row.getWeAddDate()));
			}
		}
		if (wikiRows != null) {
			for (WikiFavoriteVo row : wikiRows) {
				vo.wikis.add(new Wiki(row.getWeWikiIdx(), row.getWeSpaceIdx(), row.getWeWikiTitle(), row.getWeAddDate()));
			}
		}
		return vo;
	}

	public List<Space> getSpaces() {
		return spaces;
	}

	public List<Wiki> getWikis() {
		return wikis;
	}

	public static class Space {
		private final Integer spaceIdx;
		private final String name;
		private final String addedAt;

		Space(Integer spaceIdx, String name, String addedAt) {
			this.spaceIdx = spaceIdx;
			this.name = name;
			this.addedAt = addedAt;
		}

		public Integer getSpaceIdx() {
			return spaceIdx;
		}

		public String getName() {
			return name;
		}

		public String getAddedAt() {
			return addedAt;
		}
	}

	public static class Wiki {
		private final Integer wikiIdx;
		private final Integer spaceIdx;
		private final String title;
		private final String addedAt;

		Wiki(Integer wikiIdx, Integer spaceIdx, String title, String addedAt) {
			this.wikiIdx = wikiIdx;
			this.spaceIdx = spaceIdx;
			this.title = title;
			this.addedAt = addedAt;
		}

		public Integer getWikiIdx() {
			return wikiIdx;
		}

		public Integer getSpaceIdx() {
			return spaceIdx;
		}

		public String getTitle() {
			return title;
		}

		public String getAddedAt() {
			return addedAt;
		}
	}
}
