package com.ltis.taswiki.admin.system.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 관리자 시스템 조회 매퍼(DQM): 헤더 메뉴, 접근 허용 IP.
 * SQL은 {@code AdminSystemDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface AdminSystemDQM {

	List<Map<String, Object>> menus(@Param("grade") Integer grade);

	Map<String, Object> menu(int menuIdx);

	int childCount(int menuIdx);

	List<Map<String, Object>> accessList();

	List<String> activeIps();

	Map<String, Object> accessByIp(String ip);

	Map<String, Object> access(int accessIdx);
}
