package com.ltis.taswiki.web.common.biz.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WE_USER 테이블 매퍼(DEM): 승인·비밀번호·탈퇴·이름 수정.
 * SQL은 {@code WeUserDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeUserDEM {

	int approve(int userIdx);

	int updatePassword(@Param("userIdx") int userIdx, @Param("pwd") String pwd, @Param("resetYn") String resetYn);

	int updateAwayUser(Integer weUserIdx);

	int updateUser(@Param("userIdx") int userIdx, @Param("name") String name, @Param("nick") String nick);
}
