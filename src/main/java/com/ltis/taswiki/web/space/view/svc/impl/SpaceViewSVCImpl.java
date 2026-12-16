package com.ltis.taswiki.web.space.view.svc.impl;

import com.ltis.taswiki.api.SpaceListItemVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.space.view.biz.SpaceViewBIZ;
import com.ltis.taswiki.web.space.view.biz.dao.vo.WikiTree;
import com.ltis.taswiki.web.space.view.svc.SpaceViewSVC;

/**
 * 공간 보기 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 SpaceViewBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class SpaceViewSVCImpl implements SpaceViewSVC {

	@Autowired
	private SpaceViewBIZ spaceViewBIZ;

	@Override
	@Transactional(readOnly = true)
	public List<SpaceListItemVo> spaces(int viewerIdx, String scope) {
		return spaceViewBIZ.spaces(viewerIdx, scope);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> space(int viewerIdx, int spaceIdx) {
		return spaceViewBIZ.space(viewerIdx, spaceIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public SpaceViewBIZ.JoinInfo joinInfo(int viewerIdx, boolean siteAdmin, int spaceIdx) {
		return spaceViewBIZ.joinInfo(viewerIdx, siteAdmin, spaceIdx);
	}

	@Override
	public void requestJoin(int viewerIdx, boolean siteAdmin, int spaceIdx) throws Throwable {
		spaceViewBIZ.requestJoin(viewerIdx, siteAdmin, spaceIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public WikiTree.Page wikiTree(int spaceIdx, int page, Integer size) {
		return spaceViewBIZ.wikiTree(spaceIdx, page, size);
	}
}
