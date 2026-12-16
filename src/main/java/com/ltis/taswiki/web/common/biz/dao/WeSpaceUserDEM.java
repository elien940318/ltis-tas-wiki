package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_SPACE_USER 테이블 매퍼(DEM): 공간 회원 권한 행 바꾸기·조회 권한 주기.
 * SQL은 {@code WeSpaceUserDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeSpaceUserDEM {

	int deleteUserRows(@Param("spaceIdx") int spaceIdx, @Param("kind") String kind);

	int insertUserRow(@Param("spaceIdx") int spaceIdx, @Param("kind") String kind, @Param("targetIdx") int targetIdx);

	int grantViewIfAbsent(@Param("spaceIdx") int spaceIdx, @Param("userIdx") int userIdx);
}
