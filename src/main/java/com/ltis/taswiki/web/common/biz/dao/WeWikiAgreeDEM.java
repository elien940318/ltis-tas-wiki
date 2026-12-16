package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiAgree;

/**
 * WE_WIKI_AGREE 테이블 매퍼(DEM): 위키 추천 기록.
 * SQL은 {@code WeWikiAgreeDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiAgreeDEM {

	int insertWeAgree(WeWikiAgree agree);
}
