/**
 * @FileName  : UserActionService.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 활동 내역 
 */
package com.ltis.taswiki.web.user.service;

import java.util.List;

import com.ltis.taswiki.web.domain.JoinStatus;
import com.ltis.taswiki.web.domain.WeSpaceJoin;
import com.ltis.taswiki.web.vo.BaseObjectBean;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiLogVo;


/**
 * [옛 구조] 공간 가입 신청·초대 상태 변경 서비스 인터페이스.
 *
 * @author yion
 *
 */
public interface UserActionService {

	/**
	 * 가입신청한 공간에 가입을 취소처리 한다. 
	 * @param we_user_idx
	 * @return
	 * @throws Throwable
	 */
	BaseObjectBean updateSpaceJoinStatus(Integer we_user_idx, Integer we_space_join_idx, Integer we_space_idx, String joinStatus) throws Throwable;
	
}
