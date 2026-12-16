package com.ltis.taswiki.web.user.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.WikiFavoriteVo;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.user.biz.UserFavorBIZ;
import com.ltis.taswiki.web.user.svc.UserFavorSVC;

/**
 * 내 즐겨찾기 목록 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 UserFavorBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class UserFavorSVCImpl implements UserFavorSVC {

	@Autowired
	private UserFavorBIZ userFavorBIZ;

	@Override
	public List<WikiFavoriteVo> getMyFavoriteSpaceList(Integer weUserIdx) throws Throwable {
		return userFavorBIZ.getMyFavoriteSpaceList(weUserIdx);
	}

	@Override
	public List<WikiFavoriteVo> getMyFavoriteWikiList(Integer weUserIdx) throws Throwable {
		return userFavorBIZ.getMyFavoriteWikiList(weUserIdx);
	}
}
