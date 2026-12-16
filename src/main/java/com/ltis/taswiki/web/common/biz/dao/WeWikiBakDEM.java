package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiBak;

/**
 * WE_WIKI_BAK 테이블 매퍼(DEM): 위키 이전 판 보관.
 * SQL은 {@code WeWikiBakDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeWikiBakDEM {

	int insertSelectedWikiBak(WeWikiBak bak);
}
