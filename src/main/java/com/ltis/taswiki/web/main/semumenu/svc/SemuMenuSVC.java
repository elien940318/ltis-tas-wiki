package com.ltis.taswiki.web.main.semumenu.svc;

import java.util.List;

import com.ltis.taswiki.api.SemuMenuNodeVo;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 메뉴별 위키 서비스(96-semu-menu-tree, R-096). 컨트롤러는 이 인터페이스만 부른다. 회원은 로그인 세션에서(R-022).
 */
public interface SemuMenuSVC {

	/** 사용 중이고 표시하는 메뉴 전체(평평한 목록). 연결 위키는 viewerIdx가 조회할 수 있을 때만 */
	List<SemuMenuNodeVo> getMenus(int viewerIdx);

	/** 메뉴의 위키 연결을 바꾼다. wikiIdx가 null이면 지운다. 저장한 위키 번호를 돌려준다 */
	Integer saveMenuWiki(MemberSessionVo user, String menuId, Integer wikiIdx) throws Throwable;
}
