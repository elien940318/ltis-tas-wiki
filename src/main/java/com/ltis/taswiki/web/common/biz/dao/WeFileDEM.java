package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;

/**
 * WE_FILE 테이블 매퍼(DEM): 저장 전 임시 파일 지우기.
 * SQL은 {@code WeFileDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeFileDEM {

	int deleteTempFile(int fileIdx);
}
