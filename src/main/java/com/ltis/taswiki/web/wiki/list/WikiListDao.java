package com.ltis.taswiki.web.wiki.list;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.api.TagCountVo;
import com.ltis.taswiki.api.WikiListItemVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 여러 공간을 가로지르는 위키 목록 쿼리(WikiList.xml). 모두 viewerIdx로 공간 권한을 거른다(R-043) */
@Repository("wikiListDao")
public class WikiListDao extends AutowiredSqlSessionDaoSupport {

	public List<WikiListItemVo> myWikis(int viewerIdx) {
		return getSqlSession().selectList("WikiList.myWikis", params(viewerIdx));
	}

	public List<WikiListItemVo> search(int viewerIdx, String pattern, int limit) {
		Map<String, Object> p = params(viewerIdx);
		p.put("pattern", pattern);
		p.put("limit", limit);
		return getSqlSession().selectList("WikiList.search", p);
	}

	public List<TagCountVo> tags(int viewerIdx, int limit) {
		Map<String, Object> p = params(viewerIdx);
		p.put("limit", limit);
		return getSqlSession().selectList("WikiList.tags", p);
	}

	public List<WikiListItemVo> tagWikis(int viewerIdx, String tag, int limit) {
		Map<String, Object> p = params(viewerIdx);
		p.put("tag", tag);
		p.put("limit", limit);
		return getSqlSession().selectList("WikiList.tagWikis", p);
	}

	private static Map<String, Object> params(int viewerIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("viewerIdx", viewerIdx);
		return p;
	}
}
