package com.ltis.taswiki.web.common.biz.dao;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_BBS 테이블 매퍼(DEM): 공간 게시글 등록·수정·삭제 표시·조회 수.
 * SQL은 {@code WeBbsDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeBbsDEM {

	int insertPost(Map<String, Object> post);

	int updatePost(@Param("spaceIdx") int spaceIdx, @Param("postIdx") int postIdx, @Param("title") String title, @Param("text") String text, @Param("userIdx") int userIdx);

	int deletePost(@Param("spaceIdx") int spaceIdx, @Param("postIdx") int postIdx, @Param("userIdx") int userIdx);

	int addHit(@Param("spaceIdx") int spaceIdx, @Param("postIdx") int postIdx);
}
