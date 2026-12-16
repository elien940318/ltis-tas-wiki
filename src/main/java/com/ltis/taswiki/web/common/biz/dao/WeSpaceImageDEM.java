package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_SPACE_IMAGE 테이블 매퍼(DEM): 공간 로고 등록·수정.
 * SQL은 {@code WeSpaceImageDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeSpaceImageDEM {

	int insertImage(@Param("spaceIdx") int spaceIdx, @Param("path") String path, @Param("name") String name, @Param("width") Integer width, @Param("height") Integer height);

	int updateImage(@Param("imageIdx") int imageIdx, @Param("path") String path, @Param("name") String name, @Param("width") Integer width, @Param("height") Integer height);
}
