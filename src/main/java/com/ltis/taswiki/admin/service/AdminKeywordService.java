/**
 * @FileName  : AdminKeywordService.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 12. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import java.util.List;

import com.ltis.taswiki.web.vo.KeywordVo;


/**
 * [옛 구조] 키워드(태그) 삭제 서비스 인터페이스. 관리자 콘텐츠 서비스가 쓴다.
 *
 * @author yion
 *
 */
public interface AdminKeywordService {

	/**
	 * 키워드(태그) 삭제( 위키태그정보를 가지고 삭제시 )
	 * @param weWikiTagIdx
	 * @param weUserIdx
	 * @return
	 * @throws Throwable
	 */
	int deleteKeyword(Integer weWikiTagIdx, Integer weUserIdx) throws Throwable;

	/**
	 * 키워드(태그) 삭제(위키idx 와 위키리비전정보를 가지고 삭제)
	 * @param wikiIdx
	 * @param wikiRevision
	 * @param weUserIdx
	 * @return
	 * @throws Throwable
	 */
	int deleteKeywordWiki(Integer wikiIdx, Integer wikiRevision, Integer weUserIdx) throws Throwable;
}
