package com.ltis.taswiki.web.wiki.list.svc.impl;

import com.ltis.taswiki.api.TagCountVo;
import com.ltis.taswiki.api.WikiListItemVo;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.wiki.list.biz.WikiListBIZ;
import com.ltis.taswiki.web.wiki.list.svc.WikiListSVC;

/**
 * 내 위키·검색·키워드 목록 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 WikiListBIZ에 맡긴다.
 */
@Service
@Transactional(readOnly = true)
public class WikiListSVCImpl implements WikiListSVC {

	@Autowired
	private WikiListBIZ wikiListBIZ;

	@Override
	public List<WikiListItemVo> myWikis(int viewerIdx) {
		return wikiListBIZ.myWikis(viewerIdx);
	}

	@Override
	public WikiListBIZ.SearchResult search(int viewerIdx, String query) {
		return wikiListBIZ.search(viewerIdx, query);
	}

	@Override
	public List<TagCountVo> tags(int viewerIdx) {
		return wikiListBIZ.tags(viewerIdx);
	}

	@Override
	public WikiListBIZ.SearchResult tagWikis(int viewerIdx, String tag) {
		return wikiListBIZ.tagWikis(viewerIdx, tag);
	}
}
