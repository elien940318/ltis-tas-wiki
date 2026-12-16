package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWiki;

/**
 * WE_WIKI 테이블 매퍼(DEM): 위키 등록·수정·삭제 표시·조회 수·글타래 순서·위치.
 * SQL은 {@code WeWikiDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiDEM {

	int updateWeWikiByAdmin(WeWiki wiki);

	int updateWikiUseYn(@Param("weSpaceIdx") Integer weSpaceIdx, @Param("weUserIdx") Integer weUserIdx);

	int insertWiki(WeWiki wiki);

	int setSelfParent(int wikiIdx);

	int updateWiki(WeWiki wiki);

	int increaseViewCount(int wikiIdx);

	int shiftOrders(@Param("threadIdx") int threadIdx, @Param("orderIdx") int orderIdx);

	int shiftOrdersBy(@Param("threadIdx") int threadIdx, @Param("fromOrder") int fromOrder, @Param("count") int count);

	int updatePosition(@Param("wikiIdx") int wikiIdx, @Param("spaceIdx") int spaceIdx, @Param("threadIdx") int threadIdx, @Param("orderIdx") int orderIdx, @Param("depthIdx") int depthIdx);
}
