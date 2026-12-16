package com.ltis.taswiki.web.wiki.delete.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.Map;
import com.ltis.taswiki.web.wiki.delete.svc.impl.WikiDeleteSVCImpl;

/**
 * 위키 삭제 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 WikiDeleteSVCImpl, 업무 로직은 WikiDeleteBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface WikiDeleteSVC {

	/** 하위 글 수(같은 글타래에서 이 문서 뒤, 이 문서보다 깊은 문서가 이어지는 동안). 없거나 지운 문서면 0 */
	int childCount(int wikiIdx);

	/** 삭제. 수정 권한이 없으면 403(requireEditWiki), 지울 수 없는 회원 403, 없거나 이미 지운 문서 404. data: {flag, msg} */
	Map<String, Object> delete(MemberSessionVo user, int wikiIdx, int revision) throws Throwable;
}
