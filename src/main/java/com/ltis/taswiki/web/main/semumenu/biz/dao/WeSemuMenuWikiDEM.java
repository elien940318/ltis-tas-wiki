package com.ltis.taswiki.web.main.semumenu.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_SEMU_MENU_WIKI 테이블 매퍼(DEM): 메뉴-위키 연결 삭제·추가(96-semu-menu-tree, R-096). SQL은 {@code WeSemuMenuWikiDEM.xml}(resources 같은 경로).
 * 테이블에 키가 없어 저장은 그 메뉴의 행을 모두 지우고 하나 넣는다.
 */
@Mapper
public interface WeSemuMenuWikiDEM {

	int deleteMenuWiki(@Param("menuId") String menuId);

	int insertMenuWiki(@Param("menuId") String menuId, @Param("wikiIdx") int wikiIdx);
}
