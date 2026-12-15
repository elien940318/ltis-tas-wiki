package com.ltis.taswiki.web.user.dao;

import java.util.List;

import com.ltis.taswiki.web.vo.WikiFavoriteVo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 즐겨찾기 조회 매퍼(DQM): 내 즐겨찾기 공간·위키.
 * SQL은 {@code sql/UserFavorDQM.xml}(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface UserFavorDQM {

	List<WikiFavoriteVo> getMyFavoriteSpaceList(Integer weUserIdx);

	List<WikiFavoriteVo> getMyFavoriteWikiList(Integer weUserIdx);
}
