package com.ltis.taswiki.web.wiki.markdown;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import com.ltis.taswiki.web.domain.WeWiki;

/** 마크다운 위키 쿼리(MarkdownWiki.xml). WE_WIKI_FORMAT은 여기서만 다룬다 */
@Repository("markdownWikiDao")
public class MarkdownWikiDao extends AutowiredSqlSessionDaoSupport {

	public String getFormat(int wikiIdx) {
		return getSqlSession().selectOne("MarkdownWiki.getFormat", wikiIdx);
	}

	public Map<String, Object> getWiki(int wikiIdx) {
		return getSqlSession().selectOne("MarkdownWiki.getWiki", wikiIdx);
	}

	public Map<String, Object> lockWiki(int wikiIdx) {
		return getSqlSession().selectOne("MarkdownWiki.lockWiki", wikiIdx);
	}

	/** 넣은 뒤 wiki.we_wiki_idx에 새 번호가 들어간다 */
	public void insertWiki(WeWiki wiki) {
		getSqlSession().insert("MarkdownWiki.insertWiki", wiki);
		getSqlSession().update("MarkdownWiki.setSelfParent", wiki.getWe_wiki_idx());
	}

	public int updateWiki(WeWiki wiki) {
		return getSqlSession().update("MarkdownWiki.updateWiki", wiki);
	}

	public int increaseViewCount(int wikiIdx) {
		return getSqlSession().update("MarkdownWiki.increaseViewCount", wikiIdx);
	}

	public List<Map<String, Object>> getComments(int wikiIdx) {
		return getSqlSession().selectList("MarkdownWiki.getComments", wikiIdx);
	}
}
