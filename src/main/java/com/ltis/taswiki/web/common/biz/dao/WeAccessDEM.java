package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_ACCESS 테이블 매퍼(DEM): 접근 허용 IP 등록·사용 여부.
 * SQL은 {@code WeAccessDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeAccessDEM {

	int insertAccess(@Param("ip") String ip, @Param("adminIdx") int adminIdx);

	int setAccessUse(@Param("accessIdx") int accessIdx, @Param("useYn") String useYn, @Param("adminIdx") int adminIdx);
}
