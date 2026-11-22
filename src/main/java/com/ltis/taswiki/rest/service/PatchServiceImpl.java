/**
 * @FileName  : PatchServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 10. 19. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.rest.service;

import java.util.List;

import com.ltis.taswiki.rest.dao.PatchServiceDao;
import com.ltis.taswiki.web.domain.WeFunction;
import com.ltis.taswiki.web.domain.WeInstallUser;
import com.ltis.taswiki.web.domain.WePatch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * @author yion
 *
 */
@Service("patchService")
public class PatchServiceImpl implements PatchService {

	@Autowired
	private PatchServiceDao patchServiceDao;
	
	@Override
	public WeFunction[] getCurrentFunctionList(String version, String extendYn) throws Throwable {

		return patchServiceDao.getCurrentFunctionList(version, extendYn);
	}

	@Override
	public WePatch getWePatchInfo(WePatch wePatchModel) throws Throwable {
		return patchServiceDao.getWePatchInfo(wePatchModel);
	}

	@Override
	public WeInstallUser getInstallUserInfo(WeInstallUser installVo) throws Throwable {
		return patchServiceDao.getInstallUserInfo(installVo);
	}

}
