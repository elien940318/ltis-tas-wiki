package com.ltis.taswiki.web.wiki.common.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.FavorityType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import com.ltis.taswiki.web.wiki.common.svc.CommonSVC;

/**
 * 공간 즐겨찾기 추가·즐겨찾기 삭제·인맥 삭제 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 CommonBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class CommonSVCImpl implements CommonSVC {

	@Autowired
	private CommonBIZ commonBIZ;

	@Override
	public int addFavorite(Integer weUserIdx, FavorityType type, int spaceIdx, int wikiIdx) throws Throwable {
		return commonBIZ.addFavorite(weUserIdx, type, spaceIdx, wikiIdx);
	}

	@Override
	public int delFavoriteByType(Integer weUserIdx, String type, Integer addIdx) throws Throwable {
		return commonBIZ.delFavoriteByType(weUserIdx, type, addIdx);
	}

	@Override
	public int delRelation(Integer weUserIdx, Integer targetUserIdx) throws Throwable {
		return commonBIZ.delRelation(weUserIdx, targetUserIdx);
	}
}
