package com.ltis.taswiki.web.wiki.move.biz;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.WikiTreeNodeVo;
import com.ltis.taswiki.framework.exception.SpaceAccessDeniedException;
import com.ltis.taswiki.web.common.biz.dao.WeAlarmInfoDEM;
import com.ltis.taswiki.web.common.biz.dao.WeFavoriteDEM;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.common.biz.dao.WeWikiDEM;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.MarkdownWikiDQM;
import com.ltis.taswiki.web.wiki.move.biz.dao.WikiMoveDQM;

/** 위키 이동: 권한, 하위 글 범위, 새 자리·깊이, 막는 경우 (65-wiki-move, R-066. 그룹 관리자 권한 66, R-067) */
public class WikiMoveBIZTest {

	private WikiMoveBIZ service;
	private WikiMoveDQM dao;
	private WeWikiDEM weWikiDEM;
	private WeFavoriteDEM weFavoriteDEM;
	private WeAlarmInfoDEM weAlarmInfoDEM;
	private MarkdownWikiDQM markdownWikiDQM;
	private SpacePermissionService permission;

	private static MemberSessionVo user(int idx, int grade) {
		MemberSessionVo vo = new MemberSessionVo(idx, "u" + idx, "회원" + idx);
		vo.setWeGrade(grade);
		return vo;
	}

	private static Map<String, Object> row(int wikiIdx, int order, int depth) {
		Map<String, Object> r = new LinkedHashMap<String, Object>();
		r.put("wikiIdx", wikiIdx);
		r.put("orderIdx", order);
		r.put("depthIdx", depth);
		return r;
	}

	private static Map<String, Object> info(int wikiIdx, int space, int author, int thread, int order, int depth) {
		Map<String, Object> r = row(wikiIdx, order, depth);
		r.put("spaceIdx", space);
		r.put("authorIdx", author);
		r.put("threadIdx", thread);
		return r;
	}

	private static WeSpace space(int idx) {
		WeSpace s = new WeSpace(idx);
		s.setWe_use_yn("Y");
		return s;
	}

	/** 공간 1의 글타래 10: 10(0) ─ 11(1) ─ 12(2), 13(1). 10·11은 회원 5, 12는 회원 7이 썼다. 공간 2에 맨 위 문서 20 */
	@Before
	public void setUp() throws Throwable {
		dao = mock(WikiMoveDQM.class);
		weWikiDEM = mock(WeWikiDEM.class);
		weFavoriteDEM = mock(WeFavoriteDEM.class);
		weAlarmInfoDEM = mock(WeAlarmInfoDEM.class);
		markdownWikiDQM = mock(MarkdownWikiDQM.class);
		permission = mock(SpacePermissionService.class);
		service = new WikiMoveBIZ();
		service.wikiMoveDQM = dao;
		service.weWikiDEM = weWikiDEM;
		service.weFavoriteDEM = weFavoriteDEM;
		service.weAlarmInfoDEM = weAlarmInfoDEM;
		service.markdownWikiDQM = markdownWikiDQM;
		service.spacePermissionService = permission;

		when(dao.info(99)).thenReturn(null); // Mockito 1.x는 Map도 기본값이 빈 맵이다
		when(dao.info(10)).thenReturn(info(10, 1, 5, 10, 0, 0));
		when(dao.info(11)).thenReturn(info(11, 1, 5, 10, 1, 1));
		when(dao.info(12)).thenReturn(info(12, 1, 7, 10, 2, 2));
		when(dao.info(20)).thenReturn(info(20, 2, 7, 20, 0, 0));
		// Mockito 1.x는 Integer를 돌려주는 메서드도 기본값이 0이라 "없음(null)"을 명시한다
		when(markdownWikiDQM.nextSiblingOrder(anyInt(), anyInt(), anyInt())).thenReturn(null);
		when(dao.maxOrderExcept(anyInt(), anyList())).thenReturn(null);
		when(dao.threadRows(10)).thenReturn(Arrays.asList(row(10, 0, 0), row(11, 1, 1), row(12, 2, 2), row(13, 3, 1)));
		when(permission.requireEdit(org.mockito.Matchers.any(MemberSessionVo.class), org.mockito.Matchers.eq(1))).thenReturn(space(1));
		when(permission.requireEdit(org.mockito.Matchers.any(MemberSessionVo.class), org.mockito.Matchers.eq(2))).thenReturn(space(2));
	}

	@Test
	public void 처음_쓴_사람과_등급_9만_옮길_수_있다() {
		assertTrue(WikiMoveBIZ.decideMove(user(5, 1), 5, true, false));
		assertTrue(WikiMoveBIZ.decideMove(user(5, 1), Long.valueOf(5), true, false)); // DB 숫자 형식이 달라도
		assertTrue(WikiMoveBIZ.decideMove(user(6, 9), 5, true, false));
		assertFalse(WikiMoveBIZ.decideMove(user(5, 1), 5, false, false)); // 원래 공간 수정 권한이 없으면
		assertFalse(WikiMoveBIZ.decideMove(user(6, 9), 5, false, false));
		for (int grade : new int[] { 1, 2, 3, 8 }) { // 그룹 공간이 아니면 등급 3·8도 남의 글을 옮기지 못한다
			assertFalse(WikiMoveBIZ.decideMove(user(6, grade), 5, true, false));
		}
		assertFalse(WikiMoveBIZ.decideMove(user(6, 1), null, true, false));
		assertFalse(WikiMoveBIZ.decideMove(MemberSessionVo.GUEST_USER, 0, true, true));
	}

	@Test
	public void 등급_3_8은_관리하는_그룹_공간이면_남의_글도() { // 66, R-067
		assertTrue(WikiMoveBIZ.decideMove(user(6, 3), 5, true, true));
		assertTrue(WikiMoveBIZ.decideMove(user(6, 8), 5, true, true));
		assertFalse(WikiMoveBIZ.decideMove(user(6, 3), 5, false, true)); // 원래 공간 수정 권한은 그대로 필요
		for (int grade : new int[] { 1, 2 }) { // 등급 1은 그룹 관리자여도 아니다
			assertFalse(WikiMoveBIZ.decideMove(user(6, grade), 5, true, true));
		}
	}

	@Test
	public void 그룹_공간_조회는_등급_3_8이_남의_글을_볼_때만() {
		when(dao.managesSpaceGroup(6, 1)).thenReturn(1);
		assertTrue(service.canMove(user(6, 3), 1, 5, true));
		assertTrue(service.canMove(user(6, 8), 1, 5, true));
		assertFalse(service.canMove(user(6, 3), 2, 5, true)); // 다른 공간
		assertFalse(service.canMove(user(6, 1), 1, 5, true));
		assertFalse(service.canMove(user(6, 3), 1, 5, false));
		assertTrue(service.canMove(user(5, 1), 1, 5, true)); // 처음 쓴 사람
		assertTrue(service.canMove(user(7, 9), 1, 5, true));
		verify(dao, never()).managesSpaceGroup(5, 1);
		verify(dao, never()).managesSpaceGroup(7, 1);
		verify(dao, times(2)).managesSpaceGroup(6, 1); // 등급 3·8만. 등급 1·수정 권한 없음은 조회하지 않는다
	}

	@Test
	public void 그룹_관리자는_그룹_공간의_남의_글을_옮긴다() throws Throwable {
		when(dao.managesSpaceGroup(8, 1)).thenReturn(1);
		service.move(user(8, 3), 12, 2, 20); // 12는 회원 7이 공간 1에 썼다
		verify(weWikiDEM).updatePosition(12, 2, 20, 1, 1);
	}

	@Test
	public void 범위는_뒤에_이어지는_더_깊은_문서까지() {
		List<Map<String, Object>> rows = Arrays.asList(row(10, 0, 0), row(11, 1, 1), row(12, 2, 2), row(13, 3, 1));
		assertEquals(4, WikiMoveBIZ.subtree(10, rows).size());
		assertEquals(2, WikiMoveBIZ.subtree(11, rows).size());
		assertEquals(1, WikiMoveBIZ.subtree(13, rows).size());
		assertEquals(0, WikiMoveBIZ.subtree(99, rows).size());
	}

	@Test
	public void 지금_부모는_앞의_가장_가까운_얕은_문서() {
		// 10(0) ─ 12(2): 깊이 1 문서가 지워져 12는 트리에서 10 아래에 보인다(WikiTree와 같은 기준)
		List<Map<String, Object>> rows = Arrays.asList(row(10, 0, 0), row(11, 1, 1), row(14, 2, 2), row(13, 3, 1));
		assertNull(WikiMoveBIZ.currentParent(10, rows));
		assertEquals(Integer.valueOf(10), WikiMoveBIZ.currentParent(11, rows));
		assertEquals(Integer.valueOf(11), WikiMoveBIZ.currentParent(14, rows));
		assertEquals(Integer.valueOf(10), WikiMoveBIZ.currentParent(13, rows));
		assertEquals(Integer.valueOf(10), WikiMoveBIZ.currentParent(12, Arrays.asList(row(10, 0, 0), row(12, 2, 2))));
	}

	@Test
	public void 새_자리는_시작_순서부터_상대_깊이를_유지한다() {
		List<int[]> p = WikiMoveBIZ.positions(Arrays.asList(row(11, 1, 1), row(12, 2, 2), row(15, 3, 3), row(16, 4, 2)), 7, 3);
		assertArrayEquals(new int[] { 11, 7, 3 }, p.get(0));
		assertArrayEquals(new int[] { 12, 8, 4 }, p.get(1));
		assertArrayEquals(new int[] { 15, 9, 5 }, p.get(2));
		assertArrayEquals(new int[] { 16, 10, 4 }, p.get(3));
	}

	@Test
	public void 다른_공간의_문서_아래로_하위_글과_함께_옮긴다() throws Throwable {
		when(markdownWikiDQM.nextSiblingOrder(20, 0, 0)).thenReturn(null);
		when(markdownWikiDQM.lastOrder(20)).thenReturn(3);
		Map<String, Object> data = service.move(user(5, 1), 11, 2, 20);
		assertEquals(2, data.get("spaceIdx"));
		assertEquals(2, data.get("moved"));
		verify(weWikiDEM).updatePosition(11, 2, 20, 4, 1);
		verify(weWikiDEM).updatePosition(12, 2, 20, 5, 2);
		verify(weWikiDEM, never()).shiftOrdersBy(anyInt(), anyInt(), anyInt());
		verify(weFavoriteDEM).moveFavorites(Arrays.asList(11, 12), 2);
		verify(weAlarmInfoDEM).moveAlarms(Arrays.asList(11, 12), 2);
		verify(permission).requireEdit(org.mockito.Matchers.any(MemberSessionVo.class), org.mockito.Matchers.eq(2));
		verify(dao).lock(10);
		verify(dao).lock(20);
	}

	@Test
	public void 부모_뒤에_형제가_있으면_옮길_수만큼_민다() throws Throwable {
		when(markdownWikiDQM.nextSiblingOrder(20, 0, 0)).thenReturn(5);
		service.move(user(5, 1), 11, null, 20);
		verify(weWikiDEM).shiftOrdersBy(20, 5, 2);
		verify(weWikiDEM).updatePosition(11, 2, 20, 5, 1);
		verify(weWikiDEM).updatePosition(12, 2, 20, 6, 2);
	}

	@Test
	public void 맨_위로_옮기면_새_글타래의_맨_위가_된다() throws Throwable {
		when(dao.maxOrderExcept(11, Arrays.asList(11, 12))).thenReturn(null);
		Map<String, Object> data = service.move(user(5, 1), 11, 1, null);
		assertEquals(1, data.get("spaceIdx"));
		verify(weWikiDEM).updatePosition(11, 1, 11, 0, 0);
		verify(weWikiDEM).updatePosition(12, 1, 11, 1, 1);
		verify(weFavoriteDEM, never()).moveFavorites(anyList(), anyInt()); // 같은 공간이면 즐겨찾기는 그대로
		verify(weAlarmInfoDEM, never()).moveAlarms(anyList(), anyInt());
	}

	@Test
	public void 맨_위였던_문서는_남은_지운_행_뒤에서_시작한다() throws Throwable {
		when(dao.maxOrderExcept(11, Arrays.asList(11, 12))).thenReturn(6);
		service.move(user(5, 1), 11, 2, null);
		verify(weWikiDEM).updatePosition(11, 2, 11, 7, 0);
		verify(weFavoriteDEM).moveFavorites(Arrays.asList(11, 12), 2);
		verify(weAlarmInfoDEM).moveAlarms(Arrays.asList(11, 12), 2);
	}

	@Test
	public void 자기_하위_글_아래나_지금_자리는_400() throws Throwable {
		assertStatus(400, 11, 1, 12);
		assertStatus(400, 11, 1, 11);
		assertStatus(400, 11, 1, 10); // 지금 부모
		assertStatus(400, 10, 1, null); // 이미 맨 위
		assertStatus(400, 11, 2, 10); // 부모가 고른 공간에 없음
		assertStatus(400, 11, null, null); // 공간 없음
		verify(weWikiDEM, never()).updatePosition(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	public void 처음_쓴_사람도_관리자도_아니면_403() throws Throwable {
		assertStatus(403, 12, 2, 20); // 12는 회원 7이 썼다
		try {
			service.move(user(8, 3), 11, 2, 20);
			fail();
		} catch (ApiException e) {
			assertEquals(403, e.getStatus());
		}
		service.move(user(9, 9), 12, 2, 20); // 관리자는 남의 글도
		verify(weWikiDEM).updatePosition(12, 2, 20, 1, 1);
	}

	@Test(expected = SpaceAccessDeniedException.class)
	public void 옮길_공간에_수정_권한이_없으면_거부() throws Throwable {
		when(permission.requireEdit(org.mockito.Matchers.any(MemberSessionVo.class), org.mockito.Matchers.eq(2)))
				.thenThrow(new SpaceAccessDeniedException("no"));
		service.move(user(5, 1), 11, 2, 20);
	}

	@Test
	public void 없거나_지운_문서는_404() throws Throwable {
		try {
			service.move(user(5, 1), 99, 1, null);
			fail();
		} catch (ApiException e) {
			assertEquals(404, e.getStatus());
		}
	}

	@Test
	public void 부모_후보는_트리_순서이고_옮기는_문서와_그_아래는_뺀다() {
		WikiTreeNodeVo a = node(10, "A");
		WikiTreeNodeVo b = node(11, "B");
		WikiTreeNodeVo c = node(12, "C");
		WikiTreeNodeVo d = node(13, "D");
		a.getChildren().add(b);
		b.getChildren().add(c);
		a.getChildren().add(d);
		List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
		WikiMoveBIZ.flatten(Arrays.asList(a), 0, 11, out);
		assertEquals(2, out.size());
		assertEquals(10, out.get(0).get("wikiIdx"));
		assertEquals(0, out.get(0).get("level"));
		assertEquals(13, out.get(1).get("wikiIdx"));
		assertEquals(1, out.get(1).get("level"));
	}

	private static WikiTreeNodeVo node(int idx, String title) {
		WikiTreeNodeVo n = new WikiTreeNodeVo();
		n.setWikiIdx(idx);
		n.setTitle(title);
		return n;
	}

	private void assertStatus(int status, int wikiIdx, Integer spaceIdx, Integer parentIdx) throws Throwable {
		try {
			service.move(user(5, 1), wikiIdx, spaceIdx, parentIdx);
			fail("예외가 나야 한다: " + wikiIdx + " → " + spaceIdx + "/" + parentIdx);
		} catch (ApiException e) {
			assertEquals(status, e.getStatus());
		}
	}
}
