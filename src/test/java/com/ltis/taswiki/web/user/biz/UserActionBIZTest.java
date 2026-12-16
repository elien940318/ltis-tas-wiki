package com.ltis.taswiki.web.user.biz;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.ltis.taswiki.web.common.biz.dao.vo.JoinStatus;
import com.ltis.taswiki.web.common.biz.dao.vo.JoinType;

/** 본인이 바꿀 수 있는 가입 기록 상태 (36-space-manage-screens) */
public class UserActionBIZTest {

	@Test
	public void 대기_중인_초대만_수락_거절한다() {
		assertTrue(UserActionBIZ.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "APPROVE"));
		assertTrue(UserActionBIZ.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "REJECT"));
		assertFalse(UserActionBIZ.allowedTransition(JoinType.INVITE, JoinStatus.REJECT, "APPROVE")); // 거절한 초대
		assertFalse(UserActionBIZ.allowedTransition(JoinType.REQUEST, JoinStatus.REQUEST, "APPROVE")); // 내 신청을 내가 승인
	}

	@Test
	public void 대기_중인_가입_신청만_취소한다() {
		assertTrue(UserActionBIZ.allowedTransition(JoinType.REQUEST, JoinStatus.REQUEST, "CANCEL"));
		assertTrue(UserActionBIZ.allowedTransition(JoinType.REQUEST, JoinStatus.REAPPLICATION, "CANCEL"));
		assertFalse(UserActionBIZ.allowedTransition(JoinType.REQUEST, JoinStatus.APPROVE, "CANCEL"));
		assertFalse(UserActionBIZ.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "CANCEL"));
		assertFalse(UserActionBIZ.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "DELETE"));
	}
}
