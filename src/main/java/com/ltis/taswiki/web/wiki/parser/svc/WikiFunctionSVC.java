package com.ltis.taswiki.web.wiki.parser.svc;

import com.ltis.taswiki.web.wiki.parser.svc.impl.WikiFunctionSVCImpl;

/**
 * 위키 공감·신고 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 WikiFunctionSVCImpl, 업무 로직은 WikiFunctionBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface WikiFunctionSVC {

	/**
	 * 현재 위치한 위키 공감 숫자를 증가후 사용자 목록 추가한다.
	 * @param WikiId 위키 ID
	 * @return
	 * @throws Exception
	 */
	int updateAgreeUserInsert(Integer weWikiIdx, Integer weUserIdx) throws Exception;

	/**
	 * 현재 위치한 위키를 신고횟수를 추가한다.
	 * @param WikiId 위키번호
	 * @return
	 * @throws Exception
	 */
	String addWikiQuota(Integer WikiId) throws Exception;
}
