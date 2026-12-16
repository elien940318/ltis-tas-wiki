package com.ltis.taswiki.web.main.biz.dao;

import org.apache.ibatis.annotations.Mapper;

/**
 * 첫 화면 수 조회 매퍼(DQM): 위키 수·태그 수.
 * SQL은 {@code MainDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface MainDQM {

	int getWikiCount();

	int getTagCount();
}
