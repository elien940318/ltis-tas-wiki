package com.ltis.taswiki.web.domain;

import org.apache.ibatis.annotations.Mapper;

/**
 * WE_WIKI_AGREE 테이블 매퍼(DEM): 위키 추천 기록.
 * SQL은 {@code sql/WeWikiAgreeDEM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiAgreeDEM {

	int insertWeAgree(WeWikiAgree agree);
}
