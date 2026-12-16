package com.ltis.taswiki.web.common.biz.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_ALARM_INFO 테이블 매퍼(DEM): 알림 행의 공간 옮기기.
 * SQL은 {@code WeAlarmInfoDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeAlarmInfoDEM {

	int moveAlarms(@Param("wikiIdxs") List<Integer> wikiIdxs, @Param("spaceIdx") int spaceIdx);
}
