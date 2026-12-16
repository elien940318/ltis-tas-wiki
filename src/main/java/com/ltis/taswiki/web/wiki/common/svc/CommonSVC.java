package com.ltis.taswiki.web.wiki.common.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.FavorityType;
import com.ltis.taswiki.web.wiki.common.svc.impl.CommonSVCImpl;

/**
 * 공간 즐겨찾기 추가·즐겨찾기 삭제·인맥 삭제 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 CommonSVCImpl, 업무 로직은 CommonBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface CommonSVC {

	/**
	 * 공간이나 위키를 즐겨찾기에 추가한다
	 * @param weUserIdx 로그인 사용자 idx
	 * @param type   즐겨찾기 타입(공간:SPACE, 위키:WIKI)
	 * @param addIdx 추가할 공간번호나 위키번호
	 *
	 */
	int addFavorite(Integer weUserIdx, FavorityType type, int spaceIdx, int wikiIdx) throws Throwable;

	/**
	 * 삭제할 공간 및 위키 즐겨찾기  DWR
	 * @param weUserIdx
	 * @param type
	 * @param addIdx
	 * @return
	 * @throws Throwable
	 */
	int delFavoriteByType(Integer weUserIdx, String type, Integer addIdx) throws Throwable;

	/**
	 * 인맥 끊기
	 * @param weUserIdx
	 * @param targetUserIdx
	 * @return
	 * @throws Throwable
	 */
	int delRelation(Integer weUserIdx, Integer targetUserIdx) throws Throwable;
}
