package com.ltis.taswiki.web.domain;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

/**
 * WE_MENU 테이블 매퍼(DEM): 헤더 메뉴 등록·수정·삭제.
 * SQL은 {@code sql/WeMenuDEM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeMenuDEM {

	int insertMenu(Map<String, Object> menu);

	int updateMenu(Map<String, Object> menu);

	int deleteMenu(int menuIdx);
}
