/**
 * @FileName  : WikiFunctionDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 16. 
 * @작성자      : @author inamhui

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.parser.dao;

import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.domain.WeWikiAgree;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * [옛 구조] WikiFunctionDao 구현.
 *
 * @author inamhui
 *
 */
@Repository("wikiFunctionDao")
public class WikiFunctionDaoImpl extends AutowiredSqlSessionDaoSupport implements WikiFunctionDao  {

	@Override
	public int updateWikiByUser(WeWiki weWiki) throws Throwable {
		return getSqlSession().update("WikiManage.updateWikiByUser", weWiki);
	}

	@Override
	public int insertWeAgree(WeWikiAgree wewikiagree) throws Throwable {
		return getSqlSession().update("WikiManage.insertWeAgree", wewikiagree);
	}
	
}
