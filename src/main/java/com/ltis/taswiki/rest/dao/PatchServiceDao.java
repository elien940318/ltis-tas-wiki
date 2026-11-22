/**
 * @FileName  : PatchServiceDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 10. 19. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.rest.dao;

import java.util.List;

import com.ltis.taswiki.web.domain.WeFunction;
import com.ltis.taswiki.web.domain.WeInstallUser;
import com.ltis.taswiki.web.domain.WePatch;


/**
 * @author yion
 *
 */
public interface PatchServiceDao {

	
	WeFunction[] getCurrentFunctionList(String version, String extendYn) throws Throwable;

	/**
	 * @param wePatchModel
	 * @return
	 */
	WePatch getWePatchInfo(WePatch wePatchModel) throws Throwable;

	/**
	 * @param installVo
	 * @return
	 */
	WeInstallUser getInstallUserInfo(WeInstallUser installVo) throws Throwable;
}
