package com.ltis.taswiki.web.wiki.markdown;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import com.ltis.taswiki.web.domain.WeWiki;

/** 마크다운 위키 쿼리(MarkdownWiki.xml). WE_WIKI_FORMAT은 여기서만 다룬다 */
@Repository("markdownWikiDao")
public class MarkdownWikiDao extends AutowiredSqlSessionDaoSupport {

	public Map<String, Object> getWiki(int wikiIdx) {
		return getSqlSession().selectOne("MarkdownWiki.getWiki", wikiIdx);
	}

	public Map<String, Object> lockWiki(int wikiIdx) {
		return getSqlSession().selectOne("MarkdownWiki.lockWiki", wikiIdx);
	}

	/** 맨 위 글. 넣은 뒤 wiki.we_wiki_idx에 새 번호가 들어간다 */
	public void insertWiki(WeWiki wiki) {
		wiki.setWe_wiki_parent_idx(0);
		wiki.setWe_wiki_order_idx(0);
		wiki.setWe_wiki_depth_idx(0);
		getSqlSession().insert("MarkdownWiki.insertWiki", wiki);
		getSqlSession().update("MarkdownWiki.setSelfParent", wiki.getWe_wiki_idx());
	}

	/** 하위 글(32). 글타래·순서·깊이는 wiki에 넣어 온다 */
	public void insertChildWiki(WeWiki wiki) {
		getSqlSession().insert("MarkdownWiki.insertWiki", wiki);
	}

	public Map<String, Object> getThreadPosition(int wikiIdx) {
		return getSqlSession().selectOne("MarkdownWiki.getThreadPosition", wikiIdx);
	}

	public void lockThread(int threadIdx) {
		getSqlSession().selectOne("MarkdownWiki.lockThread", threadIdx);
	}

	public Integer nextSiblingOrder(int threadIdx, int orderIdx, int depthIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("threadIdx", threadIdx);
		p.put("orderIdx", orderIdx);
		p.put("depthIdx", depthIdx);
		return getSqlSession().selectOne("MarkdownWiki.nextSiblingOrder", p);
	}

	public int lastOrder(int threadIdx) {
		Integer v = getSqlSession().selectOne("MarkdownWiki.lastOrder", threadIdx);
		return v == null ? 0 : v;
	}

	public int shiftOrders(int threadIdx, int fromOrder) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("threadIdx", threadIdx);
		p.put("orderIdx", fromOrder);
		return getSqlSession().update("MarkdownWiki.shiftOrders", p);
	}

	// ----- 첨부 (32)

	public Map<String, Object> getTempFile(String saveName) {
		return getSqlSession().selectOne("MarkdownWiki.getTempFile", saveName);
	}

	public Map<String, Object> getWikiFileBySaveName(String saveName) {
		return getSqlSession().selectOne("MarkdownWiki.getWikiFileBySaveName", saveName);
	}

	public Map<String, Object> getWikiFile(int fileIdx) {
		return getSqlSession().selectOne("MarkdownWiki.getWikiFile", fileIdx);
	}

	public List<Map<String, Object>> getWikiFiles(int wikiIdx) {
		return getSqlSession().selectList("MarkdownWiki.getWikiFiles", wikiIdx);
	}

	public void insertWikiFile(Map<String, Object> file) {
		getSqlSession().insert("MarkdownWiki.insertWikiFile", file);
	}

	public void deleteTempFile(int fileIdx) {
		getSqlSession().delete("MarkdownWiki.deleteTempFile", fileIdx);
	}

	public int disableWikiFile(int fileIdx) {
		return getSqlSession().update("MarkdownWiki.disableWikiFile", fileIdx);
	}

	// ----- 템플릿 (32)

	public List<Map<String, Object>> getTemplates() {
		return getSqlSession().selectList("MarkdownWiki.getTemplates");
	}

	public Map<String, Object> getTemplate(int templateIdx) {
		return getSqlSession().selectOne("MarkdownWiki.getTemplate", templateIdx);
	}

	/** 돌려주는 값은 새 템플릿 번호 */
	public int insertTemplate(String name, String markdown, int userIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("name", name);
		p.put("markdown", markdown);
		p.put("userIdx", userIdx);
		getSqlSession().insert("MarkdownWiki.insertTemplate", p);
		return ((Number) p.get("templateIdx")).intValue();
	}

	/** 이름·원문 고치기(81). 돌려주는 값은 바뀐 행 수(지운 것이면 0) */
	public int updateTemplate(int templateIdx, String name, String markdown, int userIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("templateIdx", templateIdx);
		p.put("name", name);
		p.put("markdown", markdown);
		p.put("userIdx", userIdx);
		return getSqlSession().update("MarkdownWiki.updateTemplate", p);
	}

	public int disableTemplate(int templateIdx, int userIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("templateIdx", templateIdx);
		p.put("userIdx", userIdx);
		return getSqlSession().update("MarkdownWiki.disableTemplate", p);
	}

	// ----- 리비전 (32)

	public List<Map<String, Object>> getRevisions(int wikiIdx) {
		return getSqlSession().selectList("MarkdownWiki.getRevisions", wikiIdx);
	}

	public Map<String, Object> getRevision(int wikiIdx, int revision) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("wikiIdx", wikiIdx);
		p.put("revision", revision);
		return getSqlSession().selectOne("MarkdownWiki.getRevision", p);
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
