package com.ltis.taswiki.web.main.semumenu.biz;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.SemuMenuNodeVo;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.main.semumenu.biz.dao.SemuMenuDQM;
import com.ltis.taswiki.web.main.semumenu.biz.dao.WeSemuMenuDEM;
import com.ltis.taswiki.web.main.semumenu.biz.dao.WeSemuMenuWikiDEM;
import com.ltis.taswiki.web.space.service.SpacePermissionService;

/**
 * 메뉴별 위키 업무 로직: 메뉴 목록, 메뉴-위키 연결 저장(96-semu-menu-tree, R-096). 트랜잭션은 SemuMenuSVCImpl.
 * 목록의 연결 위키는 쿼리가 볼 수 있는 공간만 남긴다(CommonSQL.viewableSpace). 연결을 저장하려면 그 위키를 조회할 수 있어야 한다(R-043).
 */
@Component
public class SemuMenuBIZ {

	/** 메뉴 ID(WE_SEMU_MENU.MENU_ID VARCHAR(20))로 받는 글자 */
	static final Pattern MENU_ID = Pattern.compile("[0-9A-Za-z_-]{1,20}");

	@Autowired
	SemuMenuDQM semuMenuDQM;

	@Autowired
	WeSemuMenuDEM weSemuMenuDEM;

	@Autowired
	WeSemuMenuWikiDEM weSemuMenuWikiDEM;

	@Autowired
	SpacePermissionService spacePermissionService;

	public List<SemuMenuNodeVo> getMenus(int viewerIdx) {
		return semuMenuDQM.listMenus(viewerIdx);
	}

	public Integer saveMenuWiki(MemberSessionVo user, String menuId, Integer wikiIdx) throws Throwable {
		if (menuId == null || !MENU_ID.matcher(menuId).matches()) {
			throw ApiException.badRequest("메뉴 ID가 올바르지 않습니다.");
		}
		if (weSemuMenuDEM.countMenu(menuId) == 0) {
			throw ApiException.notFound("메뉴가 없습니다.");
		}
		if (wikiIdx != null) {
			if (wikiIdx <= 0 || semuMenuDQM.countUsableWiki(wikiIdx) == 0) {
				throw ApiException.notFound("위키가 없습니다.");
			}
			spacePermissionService.requireViewWiki(user, wikiIdx);
		}
		weSemuMenuWikiDEM.deleteMenuWiki(menuId);
		if (wikiIdx != null) {
			weSemuMenuWikiDEM.insertMenuWiki(menuId, wikiIdx);
		}
		return wikiIdx;
	}
}
