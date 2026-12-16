package com.ltis.taswiki.web.wiki.delete.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.delete.biz.WikiDeleteBIZ;
import com.ltis.taswiki.web.wiki.delete.svc.WikiDeleteSVC;

/**
 * 위키 삭제 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 WikiDeleteBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class WikiDeleteSVCImpl implements WikiDeleteSVC {

	@Autowired
	private WikiDeleteBIZ wikiDeleteBIZ;

	@Override
	public int childCount(int wikiIdx) {
		return wikiDeleteBIZ.childCount(wikiIdx);
	}

	@Override
	public Map<String, Object> delete(MemberSessionVo user, int wikiIdx, int revision) throws Throwable {
		return wikiDeleteBIZ.delete(user, wikiIdx, revision);
	}
}
