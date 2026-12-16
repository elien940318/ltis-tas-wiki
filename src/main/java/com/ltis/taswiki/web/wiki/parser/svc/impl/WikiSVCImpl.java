package com.ltis.taswiki.web.wiki.parser.svc.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.parser.biz.WikiBIZ;
import com.ltis.taswiki.web.wiki.parser.svc.WikiSVC;

/**
 * 위키 즐겨찾기 추가 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 WikiBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class WikiSVCImpl implements WikiSVC {

	@Autowired
	private WikiBIZ wikiBIZ;

	@Override
	public int addFavorite(int loginUserIdx, int spaceIdx, int wikiIdx) {
		return wikiBIZ.addFavorite(loginUserIdx, spaceIdx, wikiIdx);
	}
}
