package com.ltis.taswiki.web.wiki.markdown.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiTag;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.vo.WikiDraft;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.MarkdownWikiSVCImpl;

/**
 * 마크다운 위키 문서 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 MarkdownWikiSVCImpl, 업무 로직은 MarkdownWikiBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface MarkdownWikiSVC {

	/** 화면용 조회 값(사용 중인 위키만). 없으면 null */
	Map<String, Object> getWiki(int wikiIdx);

	List<WeWikiTag> getTags(int wikiIdx, int revision) throws Throwable;

	/** 새 마크다운 위키(공간의 맨 위 글). 돌려주는 값은 위키 번호 */
	int create(MemberSessionVo user, int spaceIdx, WikiDraft draft, String ip) throws Throwable;

	/**
	 * 새 마크다운 위키. parentIdx가 있으면 그 위키의 하위 글(32): 부모는 같은 공간의 사용 중인 위키여야 하고(아니면 400),
	 * 자리는 옛 하위 글 저장과 같게 계산한다(부모 뒤의 첫 형제 자리에 끼우거나 글타래 끝, 깊이 = 부모 + 1).
	 * uploads는 본문에 넣은 임시 첨부의 저장 이름(올린 사람 본인 것만).
	 */
	int create(MemberSessionVo user, int spaceIdx, Integer parentIdx, WikiDraft draft, List<String> uploads, String ip) throws Throwable;

	/**
	 * 마크다운 위키 수정. baseRevision이 지금 리비전과 다르면 409(다른 사람이 먼저 저장).
	 * 돌려주는 값은 새 리비전.
	 */
	int update(MemberSessionVo user, int wikiIdx, WikiDraft draft, int baseRevision, String ip) throws Throwable;

	/**
	 * 수정. uploads는 이번에 본문에 넣은 임시 첨부(새 리비전에 붙는다).
	 * 47: 옛 형식(GLIDER) 문서도 받는다. 저장하면 마크다운 문서가 되고 옛 본은 리비전 백업에 남는다(사용자 결정, 옛 태그 파서는 지웠다)
	 */
	int update(MemberSessionVo user, int wikiIdx, WikiDraft draft, List<String> uploads, int baseRevision, String ip) throws Throwable;

	/** 조회수 +1 */
	void increaseViewCount(int wikiIdx);

	/** 리비전 목록(새 것부터, 32) */
	List<Map<String, Object>> getRevisions(int wikiIdx);

	/** 리비전 하나(제목·형식·원문). 없으면 null */
	Map<String, Object> getRevision(int wikiIdx, int revision);

	/**
	 * 리비전 되돌리기(32): 그 리비전의 제목·원문으로 새 리비전을 만든다. 태그는 지금 것을 둔다.
	 * 마크다운 리비전만(옛 형식 리비전은 400). 리비전 충돌 검사는 update와 같다.
	 */
	int restore(MemberSessionVo user, int wikiIdx, int revision, int baseRevision, String ip) throws Throwable;
}
