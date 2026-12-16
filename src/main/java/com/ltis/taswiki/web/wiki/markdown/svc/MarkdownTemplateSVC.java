package com.ltis.taswiki.web.wiki.markdown.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.MarkdownTemplateSVCImpl;

/**
 * 마크다운 템플릿 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 MarkdownTemplateSVCImpl, 업무 로직은 MarkdownTemplateBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface MarkdownTemplateSVC {

	List<Map<String, Object>> list();

	/** 없거나 지운 것이면 404 */
	Map<String, Object> get(int templateIdx);

	int create(MemberSessionVo user, String name, String markdown);

	/** 이름·원문 고치기(81, R-082). 없거나 지운 것이면 404, 작성자·관리자가 아니면 403 */
	void update(MemberSessionVo user, int templateIdx, String name, String markdown);

	void delete(MemberSessionVo user, int templateIdx);
}
