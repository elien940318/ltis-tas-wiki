package com.ltis.taswiki.web.wiki.markdown.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiTag;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.markdown.biz.MarkdownWikiBIZ;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.vo.WikiDraft;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownWikiSVC;

/**
 * 마크다운 위키 문서 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 MarkdownWikiBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class MarkdownWikiSVCImpl implements MarkdownWikiSVC {

	@Autowired
	private MarkdownWikiBIZ markdownWikiBIZ;

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> getWiki(int wikiIdx) {
		return markdownWikiBIZ.getWiki(wikiIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<WeWikiTag> getTags(int wikiIdx, int revision) throws Throwable {
		return markdownWikiBIZ.getTags(wikiIdx, revision);
	}

	@Override
	public int create(MemberSessionVo user, int spaceIdx, WikiDraft draft, String ip) throws Throwable {
		return markdownWikiBIZ.create(user, spaceIdx, draft, ip);
	}

	@Override
	public int create(MemberSessionVo user, int spaceIdx, Integer parentIdx, WikiDraft draft, List<String> uploads, String ip) throws Throwable {
		return markdownWikiBIZ.create(user, spaceIdx, parentIdx, draft, uploads, ip);
	}

	@Override
	public int update(MemberSessionVo user, int wikiIdx, WikiDraft draft, int baseRevision, String ip) throws Throwable {
		return markdownWikiBIZ.update(user, wikiIdx, draft, baseRevision, ip);
	}

	@Override
	public int update(MemberSessionVo user, int wikiIdx, WikiDraft draft, List<String> uploads, int baseRevision, String ip) throws Throwable {
		return markdownWikiBIZ.update(user, wikiIdx, draft, uploads, baseRevision, ip);
	}

	@Override
	public void increaseViewCount(int wikiIdx) {
		markdownWikiBIZ.increaseViewCount(wikiIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> getRevisions(int wikiIdx) {
		return markdownWikiBIZ.getRevisions(wikiIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> getRevision(int wikiIdx, int revision) {
		return markdownWikiBIZ.getRevision(wikiIdx, revision);
	}

	@Override
	public int restore(MemberSessionVo user, int wikiIdx, int revision, int baseRevision, String ip) throws Throwable {
		return markdownWikiBIZ.restore(user, wikiIdx, revision, baseRevision, ip);
	}
}
