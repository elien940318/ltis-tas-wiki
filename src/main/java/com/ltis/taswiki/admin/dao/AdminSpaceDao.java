/**
 * @FileName  : AdminSpaceDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 10. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.Date;
import java.util.List;

import com.ltis.taswiki.web.domain.WeBbs;
import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeWiki;


/**
 * [옛 구조] 관리자 공간 수정과 공간 위키 사용 안 함 쿼리 인터페이스(AdminManage.xml).
 *
 * @author yion
 *
 */
public interface AdminSpaceDao {

	/**
	 * @param space
	 * @return
	 */
	int updateSpaceByAdmin(WeSpace space) throws Throwable;

	/**
	 * @param weSpaceIdx
	 * @param weUserIdx
	 */
	int updateWikiUseYn(Integer weSpaceIdx, Integer weUserIdx) throws Throwable;


}
