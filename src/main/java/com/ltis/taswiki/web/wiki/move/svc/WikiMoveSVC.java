package com.ltis.taswiki.web.wiki.move.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.wiki.move.svc.impl.WikiMoveSVCImpl;

/**
 * 위키 이동 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 WikiMoveSVCImpl, 업무 로직은 WikiMoveBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface WikiMoveSVC {

	/** 위키 조회 API와 이동 API가 쓰는 판정. 그룹 공간 조회는 등급 9·처음 쓴 사람이 아닌 등급 3·8일 때만 한다 */
	boolean canMove(MemberSessionVo user, int sourceSpaceIdx, Object authorIdx, boolean canEditSource);

	/** 옮길 수 있는 공간(사용 중, 수정 권한). current는 지금 공간 */
	List<Map<String, Object>> spaces(MemberSessionVo user, int wikiIdx) throws Throwable;

	/** 그 공간에서 부모로 고를 수 있는 문서(트리 순서, level은 트리에서의 깊이). 옮기는 문서와 그 아래는 뺀다 */
	List<Map<String, Object>> parents(MemberSessionVo user, int wikiIdx, Integer spaceIdx) throws Throwable;

	/**
	 * 옮기기. parentIdx가 있으면 그 문서 아래(옮길 공간은 그 문서의 공간, spaceIdx가 다르면 400), 없으면 spaceIdx 공간의 맨 위.
	 * data: {wikiIdx, spaceIdx, parentIdx, moved}
	 */
	Map<String, Object> move(MemberSessionVo user, int wikiIdx, Integer spaceIdx, Integer parentIdx) throws Throwable;
}
