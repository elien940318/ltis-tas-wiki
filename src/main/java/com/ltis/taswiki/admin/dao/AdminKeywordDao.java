/**
 * @FileName  : AdminKeywordDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 12. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.List;

import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.vo.KeywordVo;


/**
 * @author yion
 *
 */
public interface AdminKeywordDao {

	/**
	 * @param keyword
	 * @return
	 */
	List<KeywordVo> getKeywordList(KeywordVo keyword) throws Throwable;
	
	/**
	 * 위키번호, 위키리비전 정보를 가지고 위키태그(키워드)삭제
	 * @param weWikiTag
	 * @return
	 * @throws Throwable
	 */
	Integer updateKeywordWiki(WeWikiTag weWikiTag) throws Throwable;
	 
}
