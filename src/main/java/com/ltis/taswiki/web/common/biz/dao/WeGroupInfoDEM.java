package com.ltis.taswiki.web.common.biz.dao;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_GROUP_INFO 테이블 매퍼(DEM): 그룹 등록·수정·삭제 표시.
 * SQL은 {@code WeGroupInfoDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeGroupInfoDEM {

	int insertGroup(Map<String, Object> group);

	int updateGroup(Map<String, Object> group);

	int deleteGroup(@Param("groupIdx") int groupIdx, @Param("adminIdx") int adminIdx);
}
