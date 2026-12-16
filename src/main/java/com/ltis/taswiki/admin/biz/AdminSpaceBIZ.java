/**
 * @FileName  : AdminSpaceBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 21. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.biz;

import java.util.Date;
import java.util.List;

import com.ltis.taswiki.web.common.biz.dao.WeSpaceDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiDEM;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.WeBbs;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWiki;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


/**
 * [옛 구조] 관리자 공간 수정·삭제 업무 로직. 관리자 콘텐츠가 쓴다.
 *
 * R-091 90에서 옛 {@code AdminSpaceService}·{@code AdminSpaceServiceImpl}의 이름을 바꿨다. 다른 BIZ가 부르며 트랜잭션은 부른 쪽 SVCImpl의 것을 쓴다.
 * @author yion
 *
 */
@Component
public class AdminSpaceBIZ {
	
	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Autowired
	private EntityService entityService;
		
	@Autowired
	private WeSpaceDEM weSpaceDEM;

	@Autowired
	private WeWikiDEM weWikiDEM;
	
	@Autowired
	private CommonBIZ commonBIZ;
	
	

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

	
	public Object[] deleteSpaceInfo(Integer weSpaceIdx, Integer weUserIdx) throws Throwable {
		WeSpace space = commonBIZ.getWikiSpaceInfoDWR(weSpaceIdx); 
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
