package com.ltis.taswiki.web.common.biz.dao;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_WIKI_FILE 테이블 매퍼(DEM): 위키 첨부 등록·사용 여부.
 * SQL은 {@code WeWikiFileDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiFileDEM {

	int insertWikiFile(Map<String, Object> file);

	int disableWikiFile(int fileIdx);

	int updateWikiFile(@Param("weWikiIdx") Integer weWikiIdx, @Param("weWikiRevision") int weWikiRevision, @Param("weUseYn") String weUseYn);
}
