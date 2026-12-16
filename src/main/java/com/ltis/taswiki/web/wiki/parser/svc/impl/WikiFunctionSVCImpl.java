package com.ltis.taswiki.web.wiki.parser.svc.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.parser.biz.WikiFunctionBIZ;
import com.ltis.taswiki.web.wiki.parser.svc.WikiFunctionSVC;

/**
 * 위키 공감·신고 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 WikiFunctionBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class WikiFunctionSVCImpl implements WikiFunctionSVC {

	@Autowired
	private WikiFunctionBIZ wikiFunctionBIZ;

	@Override
	public int updateAgreeUserInsert(Integer weWikiIdx, Integer weUserIdx) throws Exception {
		return wikiFunctionBIZ.updateAgreeUserInsert(weWikiIdx, weUserIdx);
	}

	@Override
	public String addWikiQuota(Integer WikiId) throws Exception {
		return wikiFunctionBIZ.addWikiQuota(WikiId);
	}
}
