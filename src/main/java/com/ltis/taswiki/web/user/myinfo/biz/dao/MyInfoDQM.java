package com.ltis.taswiki.web.user.myinfo.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 내 정보 조회 매퍼(DQM): 프로필·별명 중복·가입 요청·인맥.
 * SQL은 {@code MyInfoDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface MyInfoDQM {

	Map<String, Object> profile(int userIdx);

	int nickTaken(@Param("userIdx") int userIdx, @Param("nick") String nick);

	List<Map<String, Object>> joins(@Param("userIdx") int userIdx, @Param("type") String type);

	List<Map<String, Object>> myFriends(int userIdx);

	List<Map<String, Object>> friendsToMe(int userIdx);

	int activeUser(int userIdx);

	String friendRow(@Param("userIdx") int userIdx, @Param("targetIdx") int targetIdx);
}
