package com.ltis.taswiki.web.space.view.svc;

import com.ltis.taswiki.api.SpaceListItemVo;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.space.view.biz.SpaceViewBIZ;
import com.ltis.taswiki.web.space.view.biz.dao.vo.WikiTree;
import com.ltis.taswiki.web.space.view.svc.impl.SpaceViewSVCImpl;

/**
 * 공간 보기 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 SpaceViewSVCImpl, 업무 로직은 SpaceViewBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface SpaceViewSVC {

	List<SpaceListItemVo> spaces(int viewerIdx, String scope);

	/** 공간 정보(권한 판정 값 canEdit·canManage는 컨트롤러가 넣는다). 사용 중인 공간이 아니면 404 */
	Map<String, Object> space(int viewerIdx, int spaceIdx);

	/** 가입 상태와 신청할 수 있는지. 사용 중인 공간이 아니면 404 */
	SpaceViewBIZ.JoinInfo joinInfo(int viewerIdx, boolean siteAdmin, int spaceIdx);

	/** 가입 신청. 신청할 수 없으면 409 */
	void requestJoin(int viewerIdx, boolean siteAdmin, int spaceIdx) throws Throwable;

	WikiTree.Page wikiTree(int spaceIdx, int page, Integer size);
}
