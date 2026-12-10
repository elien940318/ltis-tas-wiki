package com.ltis.taswiki.web.user.myinfo;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.ltis.taswiki.web.vo.MemberSessionVo;

/** 그룹 관리자 판정 (82, R-083): 그룹 관리자 본인이고 등급 3 이상일 때만 자기 그룹 회원을 다룬다 */
public class MyGroupServiceTest {

	private static MemberSessionVo user(int userIdx, Integer grade) {
		MemberSessionVo u = new MemberSessionVo();
		u.setWeUserIdx(userIdx);
		u.setWeGrade(grade);
		return u;
	}

	@Test
	public void 그룹_관리자_본인이고_등급_3_이상이면_다룬다() {
		assertTrue(MyGroupService.canManage(user(7, 3), 7));
		assertTrue(MyGroupService.canManage(user(7, 8), Long.valueOf(7)));
		assertTrue(MyGroupService.canManage(user(1, 9), 1));
	}

	@Test
	public void 남의_그룹_등급_1_비로그인은_못_다룬다() {
		assertFalse(MyGroupService.canManage(user(8, 3), 7));
		assertFalse(MyGroupService.canManage(user(1, 9), 7)); // 관리자도 남의 그룹은 관리자 화면에서
		assertFalse(MyGroupService.canManage(user(7, 1), 7)); // 등급을 내린 그룹 관리자
		assertFalse(MyGroupService.canManage(user(7, null), 7));
		assertFalse(MyGroupService.canManage(user(7, 3), null));
		assertFalse(MyGroupService.canManage(null, 7));
	}
}
