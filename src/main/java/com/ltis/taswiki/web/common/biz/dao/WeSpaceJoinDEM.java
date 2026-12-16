package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_SPACE_JOIN 테이블 매퍼(DEM): 가입 요청 처리·초대.
 * SQL은 {@code WeSpaceJoinDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeSpaceJoinDEM {

	int setJoinStatus(@Param("joinIdx") int joinIdx, @Param("status") String status);

	int insertInvite(@Param("spaceIdx") int spaceIdx, @Param("userIdx") int userIdx, @Param("inviterIdx") int inviterIdx);
}
