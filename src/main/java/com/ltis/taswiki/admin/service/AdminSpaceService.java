/**
 * @FileName  : AdminSpaceService.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 21. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import java.util.Date;
import java.util.List;

import com.ltis.taswiki.web.domain.WeBbs;
import com.ltis.taswiki.web.domain.WeSpace;


/**
 * @author yion
 *
 */
public interface AdminSpaceService {

	
	int updateSpaceByAdmin(Integer spaceIdx, String spaceName, String spaceDesc, Integer spaceAdminIdx, String spaceExposed, Integer weUserIdx) throws Throwable;
	
	Object[] deleteSpaceInfo(Integer weSpaceIdx,  Integer weUserIdx) throws Throwable;

}
