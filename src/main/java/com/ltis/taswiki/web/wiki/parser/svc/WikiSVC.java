package com.ltis.taswiki.web.wiki.parser.svc;

import com.ltis.taswiki.web.wiki.parser.svc.impl.WikiSVCImpl;

/**
 * 위키 즐겨찾기 추가 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 WikiSVCImpl, 업무 로직은 WikiBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface WikiSVC {

	/**
	 * 위키 즐겨찾기 추가. 이미 있으면 -1
	 */
	int addFavorite(int loginUserIdx, int spaceIdx, int wikiIdx);
}
