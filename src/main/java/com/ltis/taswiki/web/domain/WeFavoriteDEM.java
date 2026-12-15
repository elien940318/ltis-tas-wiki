package com.ltis.taswiki.web.domain;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_FAVORITE 테이블 매퍼(DEM): 즐겨찾기 등록·해제·공간 옮기기.
 * SQL은 {@code sql/WeFavoriteDEM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeFavoriteDEM {

	int delFavorite(WeFavorite favorite);

	int updateFavorite(WeFavorite favorite);

	int moveFavorites(@Param("wikiIdxs") List<Integer> wikiIdxs, @Param("spaceIdx") int spaceIdx);
}
