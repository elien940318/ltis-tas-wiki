package com.ltis.taswiki.web.wiki.list.svc;

import com.ltis.taswiki.api.TagCountVo;
import com.ltis.taswiki.api.WikiListItemVo;
import java.util.List;
import com.ltis.taswiki.web.wiki.list.biz.WikiListBIZ;
import com.ltis.taswiki.web.wiki.list.svc.impl.WikiListSVCImpl;

/**
 * 내 위키·검색·키워드 목록 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 WikiListSVCImpl, 업무 로직은 WikiListBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface WikiListSVC {

	List<WikiListItemVo> myWikis(int viewerIdx);

	WikiListBIZ.SearchResult search(int viewerIdx, String query);

	List<TagCountVo> tags(int viewerIdx);

	WikiListBIZ.SearchResult tagWikis(int viewerIdx, String tag);
}
