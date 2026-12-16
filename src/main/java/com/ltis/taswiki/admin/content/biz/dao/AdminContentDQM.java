package com.ltis.taswiki.admin.content.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

/**
 * 관리자 콘텐츠 조회 매퍼(DQM): 현황 수, 공간·위키·키워드·게시글 목록과 상세.
 * SQL은 {@code AdminContentDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface AdminContentDQM {

	Map<String, Object> counts();

	List<Map<String, Object>> spaces(Map<String, Object> filter);

	List<Map<String, Object>> spaceNames();

	Map<String, Object> space(int spaceIdx);

	List<Map<String, Object>> wikis(Map<String, Object> filter);

	List<Map<String, Object>> keywords(Map<String, Object> page);

	List<Map<String, Object>> posts(Map<String, Object> filter);

	Map<String, Object> post(int postIdx);

	int wikiExists(int wikiIdx);

	int activeUser(int userIdx);
}
