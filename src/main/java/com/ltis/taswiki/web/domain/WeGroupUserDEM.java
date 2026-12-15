package com.ltis.taswiki.web.domain;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_GROUP_USER 테이블 매퍼(DEM): 그룹 회원 넣기·되살리기·빼기.
 * SQL은 {@code sql/WeGroupUserDEM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeGroupUserDEM {

	int reviveGroupUser(@Param("groupIdx") int groupIdx, @Param("userIdx") int userIdx, @Param("adminIdx") int adminIdx);

	int insertGroupUser(@Param("groupIdx") int groupIdx, @Param("userIdx") int userIdx, @Param("adminIdx") int adminIdx);

	int removeGroupUsers(@Param("groupIdx") int groupIdx, @Param("userIdxs") List<Integer> userIdxs, @Param("adminIdx") int adminIdx);
}
