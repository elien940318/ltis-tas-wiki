package com.ltis.taswiki.web.wiki.markdown.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiComment;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.markdown.biz.WikiCommentBIZ;
import com.ltis.taswiki.web.wiki.markdown.svc.WikiCommentSVC;

/**
 * 위키 댓글 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 WikiCommentBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class WikiCommentSVCImpl implements WikiCommentSVC {

	@Autowired
	private WikiCommentBIZ wikiCommentBIZ;

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> list(int wikiIdx) {
		return wikiCommentBIZ.list(wikiIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public WeWikiComment get(int wikiIdx, int commentIdx) throws Throwable {
		return wikiCommentBIZ.get(wikiIdx, commentIdx);
	}

	@Override
	public void create(MemberSessionVo user, int wikiIdx, String text, String ip) throws Throwable {
		wikiCommentBIZ.create(user, wikiIdx, text, ip);
	}

	@Override
	public void update(WeWikiComment comment, String text) throws Throwable {
		wikiCommentBIZ.update(comment, text);
	}

	@Override
	public void delete(WeWikiComment comment) throws Throwable {
		wikiCommentBIZ.delete(comment);
	}
}
