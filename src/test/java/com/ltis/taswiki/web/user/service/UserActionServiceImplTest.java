package com.ltis.taswiki.web.user.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.ltis.taswiki.web.domain.JoinStatus;
import com.ltis.taswiki.web.domain.JoinType;

/** 본인이 바꿀 수 있는 가입 기록 상태 (36-space-manage-screens) */
public class UserActionServiceImplTest {

	@Test
	public void 대기_중인_초대만_수락_거절한다() {
		assertTrue(UserActionServiceImpl.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "APPROVE"));
		assertTrue(UserActionServiceImpl.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "REJECT"));
		assertFalse(UserActionServiceImpl.allowedTransition(JoinType.INVITE, JoinStatus.REJECT, "APPROVE")); // 거절한 초대
		assertFalse(UserActionServiceImpl.allowedTransition(JoinType.REQUEST, JoinStatus.REQUEST, "APPROVE")); // 내 신청을 내가 승인
	}

	@Test
	public void 대기_중인_가입_신청만_취소한다() {
		assertTrue(UserActionServiceImpl.allowedTransition(JoinType.REQUEST, JoinStatus.REQUEST, "CANCEL"));
		assertTrue(UserActionServiceImpl.allowedTransition(JoinType.REQUEST, JoinStatus.REAPPLICATION, "CANCEL"));
		assertFalse(UserActionServiceImpl.allowedTransition(JoinType.REQUEST, JoinStatus.APPROVE, "CANCEL"));
		assertFalse(UserActionServiceImpl.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "CANCEL"));
		assertFalse(UserActionServiceImpl.allowedTransition(JoinType.INVITE, JoinStatus.REQUEST, "DELETE"));
	}
}
