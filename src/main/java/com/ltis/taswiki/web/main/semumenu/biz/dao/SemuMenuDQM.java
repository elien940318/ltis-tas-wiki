package com.ltis.taswiki.web.main.semumenu.biz.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ltis.taswiki.api.SemuMenuNodeVo;

/**
 * 메뉴별 위키 조회 쿼리(SemuMenuDQM.xml, resources 같은 경로, 96-semu-menu-tree, R-096).
 * 연결 위키는 볼 수 있는 공간만 남긴다(CommonSQL.viewableSpace, R-043). viewerIdx는 로그인 세션의 회원 번호.
 */
@Mapper
public interface SemuMenuDQM {

	/** 사용 중이고 표시하는 메뉴 전체와 연결 위키 번호(볼 수 없거나 없으면 null) */
	List<SemuMenuNodeVo> listMenus(@Param("viewerIdx") int viewerIdx);

	/** 사용 중인 위키면 1 */
	int countUsableWiki(@Param("wikiIdx") int wikiIdx);
}
