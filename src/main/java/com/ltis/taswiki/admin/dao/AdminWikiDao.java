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
 * [옛 구조] 관리자 위키 상태 변경 쿼리 인터페이스(AdminManage.xml).
 *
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
