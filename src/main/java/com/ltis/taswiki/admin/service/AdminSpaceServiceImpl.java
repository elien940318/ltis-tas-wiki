/**
 * @FileName  : AdminSpaceServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 21. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import java.util.Date;
import java.util.List;

import com.ltis.taswiki.web.domain.WeSpaceDEM;
import com.ltis.taswiki.web.domain.WeWikiDEM;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeBbs;
import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * [옛 구조] AdminSpaceService 구현.
 *
 * @author yion
 *
 */
@Service("adminSpaceService")
public class AdminSpaceServiceImpl implements AdminSpaceService {
	
	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Autowired
	private EntityService entityService;
		
	@Autowired
	private WeSpaceDEM weSpaceDEM;

	@Autowired
	private WeWikiDEM weWikiDEM;
	
	@Autowired
	private CommonService commonService;
	
	

	@Override
	public int updateSpaceByAdmin(Integer spaceIdx, String spaceName, String spaceDesc,
			Integer spaceAdminIdx, String spaceExposed, Integer weUserIdx) throws Throwable {
		
		WeSpace space = new WeSpace();
		space.setWe_space_name(spaceName);
		space.setWe_space_idx(spaceIdx);		
		space.setWe_space_desc(spaceDesc);
		space.setWe_admin_idx(spaceAdminIdx);
		space.setWe_space_exposed(spaceExposed);
		space.setWe_upd_user(weUserIdx);
		
		return weSpaceDEM.updateSpaceByAdmin(space);
	}

	
	@Override
	public Object[] deleteSpaceInfo(Integer weSpaceIdx, Integer weUserIdx) throws Throwable {
		WeSpace space = commonService.getWikiSpaceInfoDWR(weSpaceIdx); 
		space.setWe_use_yn("N");
		space.setWe_upd_user(weUserIdx);
		space.setWe_upd_date(new Date());
		
		int result = entityService.updateEntity(space);
		
	 	if(result > 0) { 
	 		weWikiDEM.updateWikiUseYn(weSpaceIdx, weUserIdx);
	 	}
		
		Object[] returnArrayObject = new Object[2];
		
		returnArrayObject[0] = result;		// 결과 
		returnArrayObject[1] = weSpaceIdx;	// 순번   
		return returnArrayObject;		
	}


}
