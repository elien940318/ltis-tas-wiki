package com.ltis.taswiki.web.main.dashboard;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ltis.taswiki.api.ApiException;

/**
 * 대시보드 (39-dashboard-screen, R-019 9-3). 사용자 결정: 옛 화면의 상자를 모두 옮긴다.
 * 공간이 있는 목록·수는 쿼리가 볼 수 있는 공간만 남긴다(SpaceManage.viewableSpace, R-043).
 */
@Service("dashboardService")
@Transactional(readOnly = true)
public class DashboardService {

	/** 목록 한 쪽(옛 화면의 5건씩 펼치기와 같다) */
	public static final int PAGE_SIZE = 5;
	/** 최근 업데이트 요약 길이(옛 gf:cutAndRemoveTag(본문, 64)) */
	public static final int EXCERPT_MAX = 64;

	private static final Pattern TAG = Pattern.compile("<[^<>]*>");
	private static final Pattern SPACES = Pattern.compile("\\s+");

	/** 목록 구간과 쿼리. 다른 값은 400 */
	enum Section {
		RECENT_WIKIS("recent-wikis", "Dashboard.wikis", "recent"),
		ALL_WIKIS("all-wikis", "Dashboard.wikis", "title"),
		SPACES("spaces", "Dashboard.spaces", null),
		NOTICES("notices", "Dashboard.notices", null),
		UPDATES("updates", "Dashboard.updates", null);

		final String path;
		final String statement;
		final String order;

		Section(String path, String statement, String order) {
			this.path = path;
			this.statement = statement;
			this.order = order;
		}

		static Section of(String path) {
			for (Section s : values()) {
				if (s.path.equals(path)) {
					return s;
				}
			}
			throw ApiException.badRequest("알 수 없는 목록입니다.");
		}
	}

	@Resource(name = "dashboardDao")
	private DashboardDao dao;

	/** 수와 랭킹 */
	public Map<String, Object> summary(int viewerIdx) {
		Map<String, Object> ranking = new LinkedHashMap<String, Object>();
		ranking.put("agree", dao.top("Dashboard.topAgree", viewerIdx));
		ranking.put("favorite", dao.top("Dashboard.topFavorite", viewerIdx));
		ranking.put("point", dao.top("Dashboard.topPoint", viewerIdx));
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("spaceCount", dao.count("Dashboard.spaceCount", viewerIdx));
		data.put("wikiCount", dao.count("Dashboard.wikiCount", viewerIdx));
		data.put("ranking", ranking);
		return data;
	}

	/** 목록 한 쪽 {items, hasMore}. 0 이하는 1쪽 */
	public Map<String, Object> section(int viewerIdx, String path, Integer page) {
		Section section = Section.of(path);
		int p = page == null || page < 1 ? 1 : page;
		List<Map<String, Object>> rows = dao.list(section.statement, viewerIdx, section.order, (p - 1) * PAGE_SIZE, PAGE_SIZE + 1);
		boolean hasMore = rows.size() > PAGE_SIZE;
		List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
		for (int i = 0; i < Math.min(rows.size(), PAGE_SIZE); i++) {
			items.add(item(rows.get(i)));
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("page", p);
		data.put("items", items);
		data.put("hasMore", hasMore);
		return data;
	}

	/** 쿼리의 0·1을 참·거짓으로, 본문은 요약으로 바꾼다 */
	static Map<String, Object> item(Map<String, Object> row) {
		Map<String, Object> item = new LinkedHashMap<String, Object>(row);
		if (item.containsKey("favorited")) {
			Object f = item.get("favorited");
			item.put("favorited", f instanceof Number ? ((Number) f).intValue() != 0 : Boolean.TRUE.equals(f));
		}
		if (item.containsKey("text")) {
			Object text = item.remove("text");
			item.put("excerpt", excerpt(text == null ? null : text.toString()));
		}
		return item;
	}

	/** 태그를 지우고 공백을 하나로 줄여 앞 64자(넘치면 …). 화면은 글자로 출력한다 */
	static String excerpt(String text) {
		if (text == null) {
			return "";
		}
		String plain = SPACES.matcher(TAG.matcher(text).replaceAll(" ")).replaceAll(" ").trim();
		return plain.length() <= EXCERPT_MAX ? plain : plain.substring(0, EXCERPT_MAX) + "…";
	}
}
