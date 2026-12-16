package com.ltis.taswiki.web.main.dashboard.biz;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.main.dashboard.biz.dao.DashboardDQM;
import com.ltis.taswiki.web.main.dashboard.svc.impl.DashboardSVCImpl;

/**
 * 대시보드 업무 로직: 구간 고르기·쪽 나눔·요약(R-091 88, 처음 39-dashboard-screen). 트랜잭션은 DashboardSVCImpl.
 * 공간이 있는 목록·수는 쿼리가 볼 수 있는 공간만 남긴다(CommonSQL.viewableSpace, R-043).
 */
@Component
public class DashboardBIZ {

	/** 목록 한 쪽(옛 화면의 5건씩 펼치기와 같다) */
	public static final int PAGE_SIZE = 5;
	/** 최근 업데이트 요약 길이(옛 gf:cutAndRemoveTag(본문, 64)) */
	public static final int EXCERPT_MAX = 64;

	private static final Pattern TAG = Pattern.compile("<[^<>]*>");
	private static final Pattern SPACES = Pattern.compile("\\s+");

	/** 목록 구간. 다른 값은 400. order는 위키 목록에서만 쓴다 */
	enum Section {
		RECENT_WIKIS("recent-wikis", "recent"),
		ALL_WIKIS("all-wikis", "title"),
		SPACES("spaces", null),
		NOTICES("notices", null),
		UPDATES("updates", null);

		final String path;
		final String order;

		Section(String path, String order) {
			this.path = path;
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

	@Autowired
	private DashboardDQM dashboardDQM;

	/** 수와 랭킹 */
	public Map<String, Object> getSummary(int viewerIdx) {
		Map<String, Object> ranking = new LinkedHashMap<String, Object>();
		ranking.put("agree", dashboardDQM.listTopAgree(viewerIdx));
		ranking.put("favorite", dashboardDQM.listTopFavorite(viewerIdx));
		ranking.put("point", dashboardDQM.listTopPoint());
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("spaceCount", dashboardDQM.countSpaces(viewerIdx));
		data.put("wikiCount", dashboardDQM.countWikis(viewerIdx));
		data.put("ranking", ranking);
		return data;
	}

	/** 목록 한 쪽 {items, hasMore}. 0 이하는 1쪽 */
	public Map<String, Object> getSection(int viewerIdx, String path, Integer page) {
		Section section = Section.of(path);
		int p = page == null || page < 1 ? 1 : page;
		List<Map<String, Object>> rows = rows(section, viewerIdx, (p - 1) * PAGE_SIZE, PAGE_SIZE + 1);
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

	/** 구간에 맞는 조회 쿼리 */
	private List<Map<String, Object>> rows(Section section, int viewerIdx, int offset, int size) {
		switch (section) {
		case SPACES:
			return dashboardDQM.listSpaces(viewerIdx, offset, size);
		case NOTICES:
			return dashboardDQM.listNotices(viewerIdx, offset, size);
		case UPDATES:
			return dashboardDQM.listUpdates(viewerIdx, offset, size);
		default:
			return dashboardDQM.listWikis(viewerIdx, section.order, offset, size);
		}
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
