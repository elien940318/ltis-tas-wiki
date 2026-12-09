/**
 * @FileName  : AdminWikiDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * [옛 구조] AdminWikiDao 구현.
 *
 * @author yion
 *
 */
@Repository("adminWikiDao")
public class AdminWikiDaoImpl extends AutowiredSqlSessionDaoSupport implements AdminWikiDao{


	

	@Override
	public int updateWeWikiByAdmin(WeWiki domain) throws Throwable {
		int result = getSqlSession().update("AdminManage.updateWeWikiByAdmin", domain);
		return result;
	}


}
