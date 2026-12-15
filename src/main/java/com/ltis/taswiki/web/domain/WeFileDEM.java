package com.ltis.taswiki.web.domain;

import org.apache.ibatis.annotations.Mapper;

/**
 * WE_FILE 테이블 매퍼(DEM): 저장 전 임시 파일 지우기.
 * SQL은 {@code sql/WeFileDEM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeFileDEM {

	int deleteTempFile(int fileIdx);
}
