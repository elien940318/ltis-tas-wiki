package com.ltis.taswiki.web.wiki.markdown.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiComment;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.WikiCommentSVCImpl;

/**
 * 위키 댓글 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 WikiCommentSVCImpl, 업무 로직은 WikiCommentBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface WikiCommentSVC {

	List<Map<String, Object>> list(int wikiIdx);

	/** 이 위키의 사용 중인 댓글. 없거나 다른 위키의 것이면 404 */
	WeWikiComment get(int wikiIdx, int commentIdx) throws Throwable;

	void create(MemberSessionVo user, int wikiIdx, String text, String ip) throws Throwable;

	void update(WeWikiComment comment, String text) throws Throwable;

	void delete(WeWikiComment comment) throws Throwable;
}
