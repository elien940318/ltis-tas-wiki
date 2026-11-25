package com.ltis.taswiki.web.space.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.space.controller.SpaceController;
import com.ltis.taswiki.web.space.view.SpaceViewService.JoinInfo;
import com.ltis.taswiki.web.space.view.SpaceViewService.JoinState;

/** 공간 목록 범위 값, 로고 주소, 가입 상태 판단, 옛 주소 이동 (35-space-view-screens) */
public class SpaceViewServiceTest {

	private static final int ME = 5;

	@Test
	public void 목록_범위는_all_joined_owned이고_비면_all() {
		assertEquals("all", SpaceViewService.checkScope(null));
		assertEquals("all", SpaceViewService.checkScope(""));
		assertEquals("joined", SpaceViewService.checkScope("joined"));
		assertEquals("owned", SpaceViewService.checkScope("owned"));
		try {
			SpaceViewService.checkScope("everything");
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	@Test
	public void 로고가_없으면_null() {
		assertNull(SpaceViewService.logoUrl(null, null));
		assertNull(SpaceViewService.logoUrl("/space/1", ""));
		assertEquals("/resource/real/space/1/logo.png", SpaceViewService.logoUrl("/space/1", "logo.png"));
	}

	private static Map<String, Object> row(String view, String edit, Integer admin, Object granted, String joinType, String joinStatus) {
		Map<String, Object> r = new HashMap<String, Object>();
		r.put("viewPrivacy", view);
		r.put("editPrivacy", edit);
		r.put("adminIdx", admin);
		r.put("granted", granted);
		r.put("joinType", joinType);
		r.put("joinStatus", joinStatus);
		return r;
	}

	@Test
	public void 비공개_공간에_기록이_없으면_신청할_수_있다() {
		JoinInfo info = JoinInfo.of(ME, false, row("GROUP", "GROUP", 1, 0L, null, null));
		assertEquals(JoinState.NONE, info.getState());
		assertTrue(info.isCanRequestJoin());
	}

	@Test
	public void 전체_공개_공간은_신청할_필요가_없다() {
		assertFalse(JoinInfo.of(ME, false, row("ALLGROUP", "USER", 1, 0L, null, null)).isCanRequestJoin());
		assertFalse(JoinInfo.of(ME, false, row("USER", "ALLGROUP", 1, 0L, null, null)).isCanRequestJoin());
		assertEquals("전체 공개 공간이라 가입 신청이 필요 없습니다.", JoinInfo.of(ME, false, row("ALLGROUP", "USER", 1, 0L, null, null)).reason());
	}

	@Test
	public void 관리자와_권한_행이_있는_회원은_구성원() {
		assertEquals(JoinState.MEMBER, JoinInfo.of(ME, false, row("USER", "USER", ME, 0L, null, null)).getState());
		assertEquals(JoinState.MEMBER, JoinInfo.of(ME, true, row("USER", "USER", 1, 0L, null, null)).getState());
		assertEquals(JoinState.MEMBER, JoinInfo.of(ME, false, row("USER", "USER", 1, 1L, null, null)).getState());
		assertFalse(JoinInfo.of(ME, false, row("USER", "USER", 1, 1L, null, null)).isCanRequestJoin());
	}

	@Test
	public void 신청_대기_초대_끝난_기록은_다시_신청할_수_없다() {
		JoinInfo requested = JoinInfo.of(ME, false, row("USER", "USER", 1, 0L, "REQUEST", "REQUEST"));
		assertEquals(JoinState.REQUESTED, requested.getState());
		assertFalse(requested.isCanRequestJoin());
		assertEquals(JoinState.REQUESTED, JoinInfo.of(ME, false, row("USER", "USER", 1, 0L, "REQUEST", "REAPPLICATION")).getState());
		assertEquals(JoinState.INVITED, JoinInfo.of(ME, false, row("USER", "USER", 1, 0L, "INVITE", "REQUEST")).getState());
		JoinInfo ended = JoinInfo.of(ME, false, row("USER", "USER", 1, 0L, "REQUEST", "REJECT"));
		assertEquals(JoinState.ENDED, ended.getState());
		assertFalse(ended.isCanRequestJoin());
		// 승인됐지만 권한 행이 빠진 경우도 끝난 기록이다
		assertEquals(JoinState.ENDED, JoinInfo.of(ME, false, row("USER", "USER", 1, 0L, "INVITE", "APPROVE")).getState());
	}

	@Test
	public void 권한_값은_숫자_불린_문자열을_모두_읽는다() {
		assertTrue(SpaceViewService.truthy(1L));
		assertTrue(SpaceViewService.truthy(Boolean.TRUE));
		assertTrue(SpaceViewService.truthy("1"));
		assertFalse(SpaceViewService.truthy(0));
		assertFalse(SpaceViewService.truthy(null));
	}

	@Test
	public void 옛_공간_주소는_React_화면으로_이동한다() {
		SpaceController c = new SpaceController();
		assertEquals("redirect:/app/spaces", c.list());
		assertEquals("redirect:/app/spaces?scope=joined", c.entryList());
		assertEquals("redirect:/app/spaces?scope=owned", c.openList());
		assertEquals("redirect:/app/spaces/3", c.main(3));
		assertEquals("redirect:/app/spaces/3/info", c.show(3));
		// 36: 공간 만들기·설정·가입 관리
		assertEquals("redirect:/app/spaces/new", c.createForm());
		assertEquals("redirect:/app/spaces/3/settings", c.updateForm(3));
		assertEquals("redirect:/app/spaces/3/members", c.joinManage(3));
	}
}
