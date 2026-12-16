package com.ltis.taswiki.web.wiki.markdown.biz.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 마크다운 위키 조회 매퍼(DQM): 위키·잠금·글타래 위치·첨부·서식·개정판·댓글.
 * SQL은 {@code MarkdownWikiDQM.xml}(resources 같은 경로)(namespace = 이 인터페이스, id = 메서드 이름). R-091 89에서 옛 DAO를 옮겼다.
 */
@Mapper
public interface MarkdownWikiDQM {

	Map<String, Object> getWiki(int wikiIdx);

	Map<String, Object> lockWiki(int wikiIdx);

	List<Map<String, Object>> getComments(int wikiIdx);

	Map<String, Object> getThreadPosition(int wikiIdx);

	Integer lockThread(int threadIdx);

	Integer nextSiblingOrder(@Param("threadIdx") int threadIdx, @Param("orderIdx") int orderIdx, @Param("depthIdx") int depthIdx);

	int lastOrder(int threadIdx);

	Map<String, Object> getTempFile(String saveName);

	Map<String, Object> getWikiFileBySaveName(String saveName);

	Map<String, Object> getWikiFile(int fileIdx);

	List<Map<String, Object>> getWikiFiles(int wikiIdx);

	List<Map<String, Object>> getTemplates();

	Map<String, Object> getTemplate(int templateIdx);

	List<Map<String, Object>> getRevisions(int wikiIdx);

	Map<String, Object> getRevision(@Param("wikiIdx") int wikiIdx, @Param("revision") int revision);
}
