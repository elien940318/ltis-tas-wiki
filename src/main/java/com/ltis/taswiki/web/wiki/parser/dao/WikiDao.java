/**
 * @FileName  : WikiDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 28. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.parser.dao;

import java.util.List;

import com.ltis.taswiki.web.domain.WeTemplate;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.domain.WeWikiBak;
import com.ltis.taswiki.web.domain.WeWikiLog;


/**
 * [옛 구조] 위키 리비전 백업, 파생 데이터(링크·목차·각주·태그) 삭제, 활동 기록 쿼리 인터페이스(WikiManage.xml). 마크다운 저장이 쓴다.
 *
 * @author yion
 *
 */
public interface WikiDao {

	/**
	 * 위키 수정시 원본 위키를 백업 테이블에 저장한다. 
	 * @param wikiBak
	 * @return
	 */
	public int insertSelectedWikiBak(WeWikiBak wikiBak) throws Throwable;

	
	/**
	 * 위키 수정시 기존 링크들을 제거한다. 
	 * @param weWikiIdx
	 * @param weWikiRevision
	 * @param weUseYn
	 * @return
	 * @throws Throwable
	 */
	public int delWeWikiLink(Integer weWikiIdx, int weWikiRevision, String weUseYn) throws Throwable;
	
	
	/**
	 * 위키 수정시 기존 섬머리들을 제거한다.
	 * @param weWikiIdx
	 * @param weWikiRevision
	 * @param weUseYn
	 * @return
	 * @throws Throwable
	 */
	public int delWeWikiSummary(Integer weWikiIdx, int weWikiRevision, String weUseYn) throws Throwable;
	
	/**
	 * 위키 수정시 기존 주석들을 제거한다.
	 * @param weWikiIdx
	 * @param weWikiRevision
	 * @param weUseYn
	 * @return
	 * @throws Throwable
	 */
	public int delWeWikiNote(Integer weWikiIdx, int weWikiRevision, String weUseYn) throws Throwable;
	
	/**
	 * 위키 수정시 기존 태그들을 제거한다.
	 * @param weWikiIdx
	 * @param weWikiRevision
	 * @param weUseYn
	 * @return
	 * @throws Throwable
	 */
	public int delWeWikiTag(Integer weWikiIdx, int weWikiRevision, String weUseYn) throws Throwable;
	
	/**
	 * 위키 파일 목록을 버전 업 한다 
	 * @param weWikiIdx
	 * @param weWikiRevision
	 * @param weUseYn
	 * @return
	 * @throws Throwable
	 */
	public int updateWikiFile(Integer weWikiIdx, int weWikiRevision, String weUseYn) throws Throwable;
	
	/**
	 * @param wikiLog
	 * @return
	 */
	public int insertWikiLog(WeWikiLog wikiLog) throws Throwable;

	
}
