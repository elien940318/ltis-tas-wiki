package com.ltis.taswiki.web.main.dashboard.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 대시보드 조회 쿼리(DashboardDQM.xml, R-091 88). 공간이 있는 목록·수는 볼 수 있는 공간만 남긴다(CommonSQL.viewableSpace, R-043).
 * viewerIdx는 로그인 세션의 회원 번호. 목록은 offset·size(한 쪽 + 1건)로 자른다.
 */
@Mapper
public interface DashboardDQM {

	/** 위키 목록. order: recent(쓴 순서) | title(제목 순) */
	List<Map<String, Object>> listWikis(@Param("viewerIdx") int viewerIdx, @Param("order") String order,
			@Param("offset") int offset, @Param("size") int size);

	/** 최근 생성된 공간 */
	List<Map<String, Object>> listSpaces(@Param("viewerIdx") int viewerIdx, @Param("offset") int offset, @Param("size") int size);

	/** 최근 공지사항(대시보드 공개 공간의 게시판 새 글) */
	List<Map<String, Object>> listNotices(@Param("viewerIdx") int viewerIdx, @Param("offset") int offset, @Param("size") int size);

	/** 최근 업데이트(마지막으로 저장된 때 순서) */
	List<Map<String, Object>> listUpdates(@Param("viewerIdx") int viewerIdx, @Param("offset") int offset, @Param("size") int size);

	/** 볼 수 있는 공간 수 */
	int countSpaces(@Param("viewerIdx") int viewerIdx);

	/** 볼 수 있는 공간의 사용 중인 위키 수 */
	int countWikis(@Param("viewerIdx") int viewerIdx);

	/** 베스트 공감 Top 5 */
	List<Map<String, Object>> listTopAgree(@Param("viewerIdx") int viewerIdx);

	/** 베스트 즐겨찾기 Top 5 */
	List<Map<String, Object>> listTopFavorite(@Param("viewerIdx") int viewerIdx);

	/** 베스트 활동포인트 Top 5(공간과 무관) */
	List<Map<String, Object>> listTopPoint();
}
