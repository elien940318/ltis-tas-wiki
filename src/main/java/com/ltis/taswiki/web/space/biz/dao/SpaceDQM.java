package com.ltis.taswiki.web.space.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 공간 권한 조회 매퍼(DQM): 그룹·회원 권한 행 확인(SpacePermissionService, R-043).
 * SQL은 {@code SpaceDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface SpaceDQM {

	List<Map<String, Object>> checkGroupIntoMe(@Param("spaceIdx") int spaceIdx, @Param("userIdx") int userIdx, @Param("tranType") String tranType);

	Integer checkUserIntoMe(@Param("spaceIdx") int spaceIdx, @Param("userIdx") int userIdx, @Param("tranType") String tranType);
}
