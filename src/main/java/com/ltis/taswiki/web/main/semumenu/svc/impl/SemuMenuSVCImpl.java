package com.ltis.taswiki.web.main.semumenu.svc.impl;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ltis.taswiki.api.SemuMenuNodeVo;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.main.semumenu.biz.SemuMenuBIZ;
import com.ltis.taswiki.web.main.semumenu.svc.SemuMenuSVC;

/**
 * 메뉴별 위키 서비스 구현(96-semu-menu-tree, R-096). 트랜잭션 경계이고 업무 로직은 SemuMenuBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class SemuMenuSVCImpl implements SemuMenuSVC {

	@Autowired
	private SemuMenuBIZ semuMenuBIZ;

	@Override
	@Transactional(readOnly = true)
	public List<SemuMenuNodeVo> getMenus(int viewerIdx) {
		return semuMenuBIZ.getMenus(viewerIdx);
	}

	@Override
	public Integer saveMenuWiki(MemberSessionVo user, String menuId, Integer wikiIdx) throws Throwable {
		return semuMenuBIZ.saveMenuWiki(user, menuId, wikiIdx);
	}
}
