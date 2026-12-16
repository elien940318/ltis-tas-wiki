package com.ltis.taswiki.admin.member.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 관리자 회원·그룹 조회 매퍼(DQM): 회원 목록·상세, 그룹·그룹 회원, 그룹 관리자 후보.
 * SQL은 {@code AdminMemberDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface AdminMemberDQM {

	List<Map<String, Object>> users(Map<String, Object> filter);

	Map<String, Object> user(int userIdx);

	List<Map<String, Object>> userGroups(int userIdx);

	List<Map<String, Object>> managers();

	int activeUserCount(List<Integer> userIdxs);

	List<Map<String, Object>> groups();

	List<Map<String, Object>> ownedGroups(int userIdx);

	Map<String, Object> group(int groupIdx);

	List<Map<String, Object>> groupUsers(int groupIdx);

	int activeGroupUser(@Param("groupIdx") int groupIdx, @Param("userIdx") int userIdx);
}
