package com.ltis.taswiki.web.common.biz.dao;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;

/**
 * WE_SPACE 테이블 매퍼(DEM): 공간 등록·수정.
 * SQL은 {@code WeSpaceDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeSpaceDEM {

	int updateSpaceByAdmin(WeSpace space);

	int insertSpace(Map<String, Object> space);

	int updateSpace(Map<String, Object> space);
}
