package com.ltis.taswiki.web.space.settings.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 공간 설정 조회 매퍼(DQM): 이름 중복, 권한 행, 그룹·회원 고르기, 로고, 가입 요청·초대.
 * SQL은 {@code SpaceSettingsDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface SpaceSettingsDQM {

	int nameTaken(@Param("name") String name, @Param("excludeIdx") int excludeIdx);

	List<Integer> existingGroups(@Param("ids") List<Integer> ids);

	List<Integer> existingUsers(@Param("ids") List<Integer> ids);

	Map<String, Object> space(int spaceIdx);

	List<Map<String, Object>> selectedGroups(@Param("spaceIdx") int spaceIdx, @Param("kind") String kind);

	List<Map<String, Object>> selectedUsers(@Param("spaceIdx") int spaceIdx, @Param("kind") String kind);

	List<Map<String, Object>> groups();

	List<Map<String, Object>> users(@Param("pattern") String pattern, @Param("limit") int limit);

	Map<String, Object> imageRow(int spaceIdx);

	List<Map<String, Object>> pendingRequests(int spaceIdx);

	List<Map<String, Object>> invites(int spaceIdx);

	Map<String, Object> join(int joinIdx);
}
