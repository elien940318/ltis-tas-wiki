package com.ltis.taswiki.web.user.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.WikiFavoriteVo;
import java.util.List;
import com.ltis.taswiki.web.user.svc.impl.UserFavorSVCImpl;

/**
 * 내 즐겨찾기 목록 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 UserFavorSVCImpl, 업무 로직은 UserFavorBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface UserFavorSVC {

	/**
	 * 내 즐겨찾기 목록 (공간)
	 * @param memberSessionVo
	 * @return
	 * @throws Throwable
	 */
	List<WikiFavoriteVo> getMyFavoriteSpaceList(Integer weUserIdx) throws Throwable;

	/**
	 * 내 즐겨찾기 목록 (위키)
	 * @param memberSessionVo
	 * @return
	 * @throws Throwable
	 */
	List<WikiFavoriteVo> getMyFavoriteWikiList(Integer weUserIdx) throws Throwable;
}
