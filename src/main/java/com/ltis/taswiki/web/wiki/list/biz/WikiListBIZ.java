package com.ltis.taswiki.web.wiki.list.biz;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.TagCountVo;
import com.ltis.taswiki.api.WikiListItemVo;
import com.ltis.taswiki.web.wiki.list.biz.dao.WikiListDQM;
import com.ltis.taswiki.web.wiki.list.svc.WikiListSVC;
import com.ltis.taswiki.web.wiki.list.svc.impl.WikiListSVCImpl;

/**
 * 내 위키·검색·키워드 목록 (34-wiki-list-screens, R-019 9-1). 공간 권한은 쿼리가 거른다(R-043).
 * R-091 90에서 옛 {@code WikiListService}의 이름을 바꿨다. 트랜잭션은 {@code WikiListSVCImpl}(컨트롤러 → WikiListSVC → WikiListSVCImpl → 이 클래스).
 */
@Component
public class WikiListBIZ {

	/** 검색 결과 최대 건수. 하나 더 읽어 더 있는지(truncated) 안다 */
	public static final int SEARCH_LIMIT = 200;
	public static final int TAG_LIMIT = 100;
	public static final int TAG_WIKI_LIMIT = 200;
	public static final int QUERY_MAX = 100;

	@Autowired
	private WikiListDQM wikiListDQM;

	public List<WikiListItemVo> myWikis(int viewerIdx) {
		return wikiListDQM.myWikis(viewerIdx);
	}

	public SearchResult search(int viewerIdx, String query) {
		String q = cleanQuery(query, "검색어");
		List<WikiListItemVo> rows = wikiListDQM.search(viewerIdx, likePattern(q), SEARCH_LIMIT + 1);
		return SearchResult.of(q, rows, SEARCH_LIMIT);
	}

	public List<TagCountVo> tags(int viewerIdx) {
		return wikiListDQM.tags(viewerIdx, TAG_LIMIT);
	}

	public SearchResult tagWikis(int viewerIdx, String tag) {
		String t = cleanQuery(tag, "키워드");
		List<WikiListItemVo> rows = wikiListDQM.tagWikis(viewerIdx, t, TAG_WIKI_LIMIT + 1);
		return SearchResult.of(t, rows, TAG_WIKI_LIMIT);
	}

	/** 앞뒤 공백을 빼고 1~100자. 아니면 400 */
	static String cleanQuery(String value, String label) {
		String v = value == null ? "" : value.trim();
		if (v.isEmpty()) {
			throw ApiException.badRequest(label + "를 입력하세요.");
		}
		if (v.length() > QUERY_MAX) {
			throw ApiException.badRequest(label + "는 " + QUERY_MAX + "자까지 쓸 수 있습니다.");
		}
		return v;
	}

	/** LIKE 부분 일치 패턴. MySQL 기본 이스케이프 문자(\)로 \, %, _를 글자 그대로 찾게 한다 */
	static String likePattern(String q) {
		StringBuilder sb = new StringBuilder(q.length() + 8).append('%');
		for (int i = 0; i < q.length(); i++) {
			char c = q.charAt(i);
			if (c == '\\' || c == '%' || c == '_') {
				sb.append('\\');
			}
			sb.append(c);
		}
		return sb.append('%').toString();
	}

	/** 검색·태그 결과: 찾은 말, 항목(최대 limit건), 더 있는지 */
	public static class SearchResult {
		private final String query;
		private final List<WikiListItemVo> items;
		private final boolean truncated;

		SearchResult(String query, List<WikiListItemVo> items, boolean truncated) {
			this.query = query;
			this.items = items;
			this.truncated = truncated;
		}

		static SearchResult of(String query, List<WikiListItemVo> rows, int limit) {
			boolean more = rows.size() > limit;
			return new SearchResult(query, more ? rows.subList(0, limit) : rows, more);
		}

		public String getQuery() {
			return query;
		}

		public List<WikiListItemVo> getItems() {
			return items;
		}

		public boolean isTruncated() {
			return truncated;
		}
	}
}
