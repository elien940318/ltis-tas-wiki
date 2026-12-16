package com.ltis.taswiki.web.wiki.move.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.move.biz.WikiMoveBIZ;
import com.ltis.taswiki.web.wiki.move.svc.WikiMoveSVC;

/**
 * 위키 이동 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 WikiMoveBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class WikiMoveSVCImpl implements WikiMoveSVC {

	@Autowired
	private WikiMoveBIZ wikiMoveBIZ;

	@Override
	public boolean canMove(MemberSessionVo user, int sourceSpaceIdx, Object authorIdx, boolean canEditSource) {
		return wikiMoveBIZ.canMove(user, sourceSpaceIdx, authorIdx, canEditSource);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> spaces(MemberSessionVo user, int wikiIdx) throws Throwable {
		return wikiMoveBIZ.spaces(user, wikiIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> parents(MemberSessionVo user, int wikiIdx, Integer spaceIdx) throws Throwable {
		return wikiMoveBIZ.parents(user, wikiIdx, spaceIdx);
	}

	@Override
	public Map<String, Object> move(MemberSessionVo user, int wikiIdx, Integer spaceIdx, Integer parentIdx) throws Throwable {
		return wikiMoveBIZ.move(user, wikiIdx, spaceIdx, parentIdx);
	}
}
