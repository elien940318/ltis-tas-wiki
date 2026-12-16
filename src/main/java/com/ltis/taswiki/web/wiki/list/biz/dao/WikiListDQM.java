package com.ltis.taswiki.web.wiki.list.biz.dao;

import java.util.List;

import com.ltis.taswiki.api.TagCountVo;
import com.ltis.taswiki.api.WikiListItemVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 여러 공간을 가로지르는 위키 목록 조회 매퍼(DQM): 내 위키·검색·태그(R-043 viewableSpace).
 * SQL은 {@code WikiListDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface WikiListDQM {

	List<WikiListItemVo> myWikis(@Param("viewerIdx") int viewerIdx);

	List<WikiListItemVo> search(@Param("viewerIdx") int viewerIdx, @Param("pattern") String pattern, @Param("limit") int limit);

	List<TagCountVo> tags(@Param("viewerIdx") int viewerIdx, @Param("limit") int limit);

	List<WikiListItemVo> tagWikis(@Param("viewerIdx") int viewerIdx, @Param("tag") String tag, @Param("limit") int limit);
}
