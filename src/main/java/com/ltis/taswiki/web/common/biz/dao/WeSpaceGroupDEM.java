package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_SPACE_GROUP 테이블 매퍼(DEM): 공간 그룹 권한 행 바꾸기.
 * SQL은 {@code WeSpaceGroupDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeSpaceGroupDEM {

	int deleteGroupRows(@Param("spaceIdx") int spaceIdx, @Param("kind") String kind);

	int insertGroupRow(@Param("spaceIdx") int spaceIdx, @Param("kind") String kind, @Param("targetIdx") int targetIdx);
}
