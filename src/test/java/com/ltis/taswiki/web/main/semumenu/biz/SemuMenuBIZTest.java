package com.ltis.taswiki.web.main.semumenu.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InOrder;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.framework.exception.SpaceAccessDeniedException;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.main.semumenu.biz.dao.SemuMenuDQM;
import com.ltis.taswiki.web.main.semumenu.biz.dao.WeSemuMenuDEM;
import com.ltis.taswiki.web.main.semumenu.biz.dao.WeSemuMenuWikiDEM;
import com.ltis.taswiki.web.space.service.SpacePermissionService;

/** 메뉴별 위키 연결 저장: 메뉴 ID 검사, 없는 메뉴·위키, 조회 권한, 지우고 넣기 (96-semu-menu-tree, R-096) */
public class SemuMenuBIZTest {

	private SemuMenuBIZ biz;
	private SemuMenuDQM dqm;
	private WeSemuMenuDEM menuDEM;
	private WeSemuMenuWikiDEM linkDEM;
	private SpacePermissionService permission;
	private final MemberSessionVo user = new MemberSessionVo(5, "u5", "회원5");

	@Before
	public void setUp() throws Throwable {
		dqm = mock(SemuMenuDQM.class);
		menuDEM = mock(WeSemuMenuDEM.class);
		linkDEM = mock(WeSemuMenuWikiDEM.class);
		permission = mock(SpacePermissionService.class);
		biz = new SemuMenuBIZ();
		biz.semuMenuDQM = dqm;
		biz.weSemuMenuDEM = menuDEM;
		biz.weSemuMenuWikiDEM = linkDEM;
		biz.spacePermissionService = permission;

		when(menuDEM.countMenu("M1")).thenReturn(1);
		when(dqm.countUsableWiki(30)).thenReturn(1);
	}

	private static void expectStatus(int status, ThrowingRunnable r) throws Throwable {
		try {
			r.run();
			fail("ApiException " + status + "이 나야 한다");
		} catch (ApiException e) {
			assertEquals(status, e.getStatus());
		}
	}

	interface ThrowingRunnable {
		void run() throws Throwable;
	}

	@Test
	public void 연결을_지우고_새로_넣는다() throws Throwable {
		assertEquals(Integer.valueOf(30), biz.saveMenuWiki(user, "M1", 30));
		verify(permission).requireViewWiki(user, 30);
		InOrder order = inOrder(linkDEM);
		order.verify(linkDEM).deleteMenuWiki("M1");
		order.verify(linkDEM).insertMenuWiki("M1", 30);
	}

	@Test
	public void 위키_번호가_없으면_연결만_지운다() throws Throwable {
		assertNull(biz.saveMenuWiki(user, "M1", null));
		verify(linkDEM).deleteMenuWiki("M1");
		verify(linkDEM, never()).insertMenuWiki(anyString(), anyInt());
	}

	@Test
	public void 메뉴_ID_글자가_틀리면_400_없는_메뉴는_404() throws Throwable {
		expectStatus(400, () -> biz.saveMenuWiki(user, "M1;drop", 30));
		expectStatus(400, () -> biz.saveMenuWiki(user, "123456789012345678901", 30));
		expectStatus(404, () -> biz.saveMenuWiki(user, "NOPE", 30));
		verify(linkDEM, never()).deleteMenuWiki(anyString());
	}

	@Test
	public void 없거나_지운_위키는_404() throws Throwable {
		expectStatus(404, () -> biz.saveMenuWiki(user, "M1", 99));
		expectStatus(404, () -> biz.saveMenuWiki(user, "M1", 0));
		verify(linkDEM, never()).deleteMenuWiki(anyString());
	}

	@Test
	public void 조회_권한이_없는_위키는_저장하지_않는다() throws Throwable {
		doThrow(new SpaceAccessDeniedException("거부")).when(permission).requireViewWiki(user, 30);
		try {
			biz.saveMenuWiki(user, "M1", 30);
			fail("권한 예외가 나야 한다");
		} catch (SpaceAccessDeniedException expected) {
			// 403
		}
		verify(linkDEM, never()).deleteMenuWiki(anyString());
	}
}
