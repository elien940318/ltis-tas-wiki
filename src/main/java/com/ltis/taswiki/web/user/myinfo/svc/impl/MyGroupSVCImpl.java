package com.ltis.taswiki.web.user.myinfo.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.user.myinfo.biz.MyGroupBIZ;
import com.ltis.taswiki.web.user.myinfo.svc.MyGroupSVC;

/**
 * 그룹 관리자의 자기 그룹 회원 관리 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 MyGroupBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class MyGroupSVCImpl implements MyGroupSVC {

	@Autowired
	private MyGroupBIZ myGroupBIZ;

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> groups(MemberSessionVo user) {
		return myGroupBIZ.groups(user);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> members(MemberSessionVo user, int groupIdx) {
		return myGroupBIZ.members(user, groupIdx);
	}

	@Override
	public int add(MemberSessionVo user, int groupIdx, List<Integer> userIdxs) {
		return myGroupBIZ.add(user, groupIdx, userIdxs);
	}

	@Override
	public int remove(MemberSessionVo user, int groupIdx, List<Integer> userIdxs) {
		return myGroupBIZ.remove(user, groupIdx, userIdxs);
	}
}
