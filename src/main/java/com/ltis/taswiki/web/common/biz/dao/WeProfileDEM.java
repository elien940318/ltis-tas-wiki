package com.ltis.taswiki.web.common.biz.dao;

import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ltis.taswiki.web.common.biz.dao.vo.WeProfile;

/**
 * WE_PROFILE 테이블 매퍼(DEM): 등급·점수·탈퇴·사이트·사진 수정.
 * SQL은 {@code WeProfileDEM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WeProfileDEM {

	int updateProfile(Map<String, Object> profile);

	int updateUserPoint(WeProfile profile);

	int updateAwayProfile(Integer weUserIdx);

	int updateSite(@Param("userIdx") int userIdx, @Param("site") String site);

	int updatePhoto(@Param("userIdx") int userIdx, @Param("realName") String realName, @Param("path") String path, @Param("name") String name);
}
