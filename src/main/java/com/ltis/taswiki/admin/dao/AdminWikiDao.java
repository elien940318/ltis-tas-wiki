/**
 * @FileName  : AdminWikiDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.Date;
import java.util.List;

import com.ltis.taswiki.web.domain.WeWiki;


/**
 * @author yion
 *
 */
public interface AdminWikiDao {

	/**
	 * @param domain
	 * @return
	 */
	int updateWeWikiByAdmin(WeWiki domain) throws Throwable;

}
