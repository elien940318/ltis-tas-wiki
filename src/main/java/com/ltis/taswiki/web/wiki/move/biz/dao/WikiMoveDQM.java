package com.ltis.taswiki.web.wiki.move.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 위키 이동 조회 매퍼(DQM): 위키 정보·글타래 잠금·순서·공간 그룹 관리자 확인·공간 목록.
 * SQL은 {@code WikiMoveDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WikiMoveDQM {

	Map<String, Object> info(int wikiIdx);

	List<Integer> lock(int wikiIdx);

	List<Map<String, Object>> threadRows(int threadIdx);

	Integer maxOrderExcept(@Param("threadIdx") int threadIdx, @Param("wikiIdxs") List<Integer> wikiIdxs);

	int managesSpaceGroup(@Param("userIdx") int userIdx, @Param("spaceIdx") int spaceIdx);

	List<Map<String, Object>> spaces();
}
