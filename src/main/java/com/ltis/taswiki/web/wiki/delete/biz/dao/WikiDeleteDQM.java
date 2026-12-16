package com.ltis.taswiki.web.wiki.delete.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

/**
 * 위키 삭제 조회 매퍼(DQM): 위키 정보·같은 글타래 행.
 * SQL은 {@code WikiDeleteDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WikiDeleteDQM {

	Map<String, Object> info(int wikiIdx);

	List<Map<String, Object>> threadRows(int threadIdx);
}
