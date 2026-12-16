package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_WIKI_SUMMARY 테이블 매퍼(DEM): 위키 요약 행 사용 여부.
 * SQL은 {@code WeWikiSummaryDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiSummaryDEM {

	int delWeWikiSummary(@Param("weWikiIdx") Integer weWikiIdx, @Param("weWikiRevision") int weWikiRevision, @Param("weUseYn") String weUseYn);
}
