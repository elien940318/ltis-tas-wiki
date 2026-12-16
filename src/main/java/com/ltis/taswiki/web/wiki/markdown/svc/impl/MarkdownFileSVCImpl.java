package com.ltis.taswiki.web.wiki.markdown.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.ltis.taswiki.web.wiki.markdown.biz.MarkdownFileBIZ;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownFileSVC;

/**
 * 마크다운 위키 첨부 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 MarkdownFileBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class MarkdownFileSVCImpl implements MarkdownFileSVC {

	@Autowired
	private MarkdownFileBIZ markdownFileBIZ;

	@Override
	public Map<String, Object> upload(MemberSessionVo user, MultipartFile file) throws Throwable {
		return markdownFileBIZ.upload(user, file);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> list(int wikiIdx) {
		return markdownFileBIZ.list(wikiIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> getWikiFile(int fileIdx) {
		return markdownFileBIZ.getWikiFile(fileIdx);
	}

	@Override
	public void disable(int fileIdx) {
		markdownFileBIZ.disable(fileIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public MarkdownFileBIZ.StoredFile find(MemberSessionVo user, String saveName) {
		return markdownFileBIZ.find(user, saveName);
	}
}
