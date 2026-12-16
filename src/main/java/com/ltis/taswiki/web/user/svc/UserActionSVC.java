package com.ltis.taswiki.web.user.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.BaseObjectBean;
import com.ltis.taswiki.web.user.svc.impl.UserActionSVCImpl;

/**
 * 공간 가입 신청·초대 상태 변경 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 UserActionSVCImpl, 업무 로직은 UserActionBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface UserActionSVC {

	/**
	 * 가입신청한 공간에 가입을 취소처리 한다. 
	 * @param we_user_idx
	 * @return
	 * @throws Throwable
	 */
	BaseObjectBean updateSpaceJoinStatus(Integer we_user_idx, Integer we_space_join_idx, Integer we_space_idx, String joinStatus) throws Throwable;
}
