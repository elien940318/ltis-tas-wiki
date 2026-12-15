package com.ltis.taswiki.web.domain;

import org.apache.ibatis.annotations.Mapper;

/**
 * WE_WIKI_BAK 테이블 매퍼(DEM): 위키 이전 판 보관.
 * SQL은 {@code sql/WeWikiBakDEM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiBakDEM {

	int insertSelectedWikiBak(WeWikiBak bak);
}
