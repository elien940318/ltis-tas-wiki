package com.ltis.taswiki.web.main.semumenu.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_SEMU_MENU 테이블 매퍼(DEM): 메뉴 키 조회(96-semu-menu-tree, R-096). SQL은 {@code WeSemuMenuDEM.xml}(resources 같은 경로).
 * 메뉴 데이터는 앱이 바꾸지 않는다(사내 DB에서 옮기거나 개발 시드).
 */
@Mapper
public interface WeSemuMenuDEM {

	/** 메뉴가 있으면 1 */
	int countMenu(@Param("menuId") String menuId);
}
