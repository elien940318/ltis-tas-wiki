/**
 * @FileName  : AdminWikiService.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeWiki;


/**
 * [옛 구조] 위키 삭제(여러 개·한 개)와 상태 변경 서비스 인터페이스. 관리자 화면과 위키 삭제 API가 쓴다.
 *
 * @author yion
 *
 */
public interface AdminWikiService {

	/**
	 * 선택된 위키 삭제 업데이트 
	 * @param wikiIdx
	 * @param weUserIdx
	 * @return
	 * @throws Throwable
	 */
	int arrayDeleteWiki(String wikiIdx, Integer weUserIdx) throws Throwable;
	
	/**
	 * 단일 위키 삭제 업데이트(상세화면에서 사용) 
	 * @param wikiIdx
	 * @param weUserIdx
	 * @return
	 * @throws Throwable
	 */
	Map<String, Object> entityDeleteWiki(Integer wikiIdx, Integer wikiRevision, Integer weUserIdx) throws Throwable;
	
	/**
	 * 위키 상태 업데이트 
	 * @param wikiIdx
	 * @param weUserIdx
	 * @return
	 * @throws Throwable
	 */
	int updateWikiStatus(Integer wikiIdx, Integer weUserIdx, String status) throws Throwable;
	
}
