/**
 * @FileName  : UserProfileService.java
 * @Project   : NightHawk
 * @Date      : 2012. 5. 29. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.service;

import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import com.ltis.taswiki.web.domain.WeFile;
import com.ltis.taswiki.web.vo.BaseObjectBean;
import com.ltis.taswiki.web.vo.ProfileVo;


/**
 * [옛 구조] 회원 탈퇴 서비스 인터페이스. 내 정보 API가 쓴다.
 *
 * @author yion
 *
 */
public interface UserProfileService {

	/**
	 * @param weUserIdx
	 * @return
	 */
	int updateAwayUser(Integer weUserIdx) throws Throwable;
	
	/**
	 * @param weUserIdx
	 * @return
	 */	
}
