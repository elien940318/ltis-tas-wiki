package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiTag;

/**
 * WE_WIKI_TAG 테이블 매퍼(DEM): 태그 사용 여부 수정.
 * SQL은 {@code WeWikiTagDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiTagDEM {

	int updateKeywordWiki(WeWikiTag tag);

	int delWeWikiTag(@Param("weWikiIdx") Integer weWikiIdx, @Param("weWikiRevision") int weWikiRevision, @Param("weUseYn") String weUseYn);
}
