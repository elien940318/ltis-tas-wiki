package com.ltis.taswiki.web.main.dashboard.svc;

import java.util.Map;

/**
 * 대시보드 서비스(R-091 88). 컨트롤러는 이 인터페이스만 부른다. viewerIdx는 로그인 세션의 회원 번호(R-022).
 */
public interface DashboardSVC {

	/** 수와 랭킹 {spaceCount, wikiCount, ranking:{agree, favorite, point}} */
	Map<String, Object> getSummary(int viewerIdx);

	/** 목록 한 쪽 {page, items, hasMore}. section: recent-wikis | all-wikis | spaces | notices | updates(다른 값은 400) */
	Map<String, Object> getSection(int viewerIdx, String section, Integer page);
}
