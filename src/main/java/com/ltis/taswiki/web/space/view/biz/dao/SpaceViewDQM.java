package com.ltis.taswiki.web.space.view.biz.dao;

import java.util.List;
import java.util.Map;

import com.ltis.taswiki.api.SpaceListItemVo;
import com.ltis.taswiki.api.WikiTreeNodeVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 공간 보기 조회 매퍼(DQM): 공간 목록·상세·구성원·가입 상태·위키 트리.
 * SQL은 {@code SpaceViewDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface SpaceViewDQM {

	List<SpaceListItemVo> spaces(@Param("viewerIdx") int viewerIdx, @Param("scope") String scope);

	Map<String, Object> space(@Param("viewerIdx") int viewerIdx, @Param("spaceIdx") int spaceIdx);

	List<Map<String, Object>> members(@Param("spaceIdx") int spaceIdx, @Param("kind") String kind);

	Map<String, Object> joinState(@Param("viewerIdx") int viewerIdx, @Param("spaceIdx") int spaceIdx);

	List<WikiTreeNodeVo> wikiTreeRows(int spaceIdx);
}
