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
 * [옛 구조] 관리자 공간 수정·삭제 서비스 인터페이스. 관리자 콘텐츠 서비스가 쓴다.
 *
 * @author yion
 *
 */
public interface AdminSpaceService {

	
	int updateSpaceByAdmin(Integer spaceIdx, String spaceName, String spaceDesc, Integer spaceAdminIdx, String spaceExposed, Integer weUserIdx) throws Throwable;
	
	Object[] deleteSpaceInfo(Integer weSpaceIdx,  Integer weUserIdx) throws Throwable;

}
