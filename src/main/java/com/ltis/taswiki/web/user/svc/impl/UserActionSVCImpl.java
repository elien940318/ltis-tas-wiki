package com.ltis.taswiki.web.user.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.BaseObjectBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.user.biz.UserActionBIZ;
import com.ltis.taswiki.web.user.svc.UserActionSVC;

/**
 * 공간 가입 신청·초대 상태 변경 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 UserActionBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class UserActionSVCImpl implements UserActionSVC {

	@Autowired
	private UserActionBIZ userActionBIZ;

	@Override
	public BaseObjectBean updateSpaceJoinStatus(Integer we_user_idx, Integer we_space_join_idx, Integer we_space_idx, String joinStatus) throws Throwable {
		return userActionBIZ.updateSpaceJoinStatus(we_user_idx, we_space_join_idx, we_space_idx, joinStatus);
	}
}
