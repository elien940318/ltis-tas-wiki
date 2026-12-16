package com.ltis.taswiki.web.wiki.markdown.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.markdown.biz.MarkdownTemplateBIZ;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownTemplateSVC;

/**
 * 마크다운 템플릿 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 MarkdownTemplateBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class MarkdownTemplateSVCImpl implements MarkdownTemplateSVC {

	@Autowired
	private MarkdownTemplateBIZ markdownTemplateBIZ;

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> list() {
		return markdownTemplateBIZ.list();
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> get(int templateIdx) {
		return markdownTemplateBIZ.get(templateIdx);
	}

	@Override
	public int create(MemberSessionVo user, String name, String markdown) {
		return markdownTemplateBIZ.create(user, name, markdown);
	}

	@Override
	public void update(MemberSessionVo user, int templateIdx, String name, String markdown) {
		markdownTemplateBIZ.update(user, templateIdx, name, markdown);
	}

	@Override
	public void delete(MemberSessionVo user, int templateIdx) {
		markdownTemplateBIZ.delete(user, templateIdx);
	}
}
