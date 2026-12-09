/**
 * @FileName  : WikiFunctionDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 16. 
 * @작성자      : @author inamhui

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.parser.dao;

import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.domain.WeWikiAgree;

/**
 * [옛 구조] 위키 공감과 보호 상태 변경 쿼리 인터페이스(WikiManage.xml).
 *
 * @author inamhui
 *
 */
public interface WikiFunctionDao {

	/**
	 * @param weWiki
	 * @return
	 */
	int updateWikiByUser(WeWiki weWiki) throws Throwable;

	/**
	 * @param wewikiagree
	 * @return
	 */
	int insertWeAgree(WeWikiAgree wewikiagree) throws Throwable;

}
