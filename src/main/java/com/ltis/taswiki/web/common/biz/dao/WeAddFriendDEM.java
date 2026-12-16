package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ltis.taswiki.web.common.biz.dao.vo.WeAddFriend;

/**
 * WE_ADD_FRIEND 테이블 매퍼(DEM): 인맥 추가·되살리기·끊기.
 * SQL은 {@code WeAddFriendDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeAddFriendDEM {

	int delRelationDWR(WeAddFriend friend);

	int insertFriend(@Param("userIdx") int userIdx, @Param("targetIdx") int targetIdx);

	int reactivateFriend(@Param("userIdx") int userIdx, @Param("targetIdx") int targetIdx);
}
