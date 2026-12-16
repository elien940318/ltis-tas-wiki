package com.ltis.taswiki.web.space.board.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 공간 게시판 조회 매퍼(DQM): 글 수·글 목록·글·댓글.
 * SQL은 {@code SpaceBoardDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface SpaceBoardDQM {

	int count(int spaceIdx);

	List<Map<String, Object>> posts(@Param("spaceIdx") int spaceIdx, @Param("offset") int offset, @Param("size") int size);

	Map<String, Object> post(@Param("spaceIdx") int spaceIdx, @Param("postIdx") int postIdx);

	List<Map<String, Object>> comments(int postIdx);

	Map<String, Object> comment(@Param("postIdx") int postIdx, @Param("commentIdx") int commentIdx);
}
