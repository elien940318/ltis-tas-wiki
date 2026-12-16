package com.ltis.taswiki.web.common.biz.dao;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_TEMPLATE 테이블 매퍼(DEM): 마크다운 서식 등록·수정·삭제 표시.
 * SQL은 {@code WeTemplateDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeTemplateDEM {

	int insertTemplate(Map<String, Object> template);

	int updateTemplate(@Param("templateIdx") int templateIdx, @Param("name") String name, @Param("markdown") String markdown, @Param("userIdx") int userIdx);

	int disableTemplate(@Param("templateIdx") int templateIdx, @Param("userIdx") int userIdx);
}
