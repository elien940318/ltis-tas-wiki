package com.ltis.taswiki.web.space.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import com.ltis.taswiki.framework.exception.ResourceNotFoundException;
import com.ltis.taswiki.framework.exception.SpaceAccessDeniedException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.AuthorityType;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.space.biz.dao.SpaceDQM;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 공간 권한 판정 규칙 (R-043).
 */
@RunWith(MockitoJUnitRunner.class)
public class SpacePermissionServiceTest {

	private static final int SPACE = 10;
	private static final int OWNER = 3;
	private static final int MEMBER = 4;
	private static final int STRANGER = 5;

	@Mock
	SpaceDQM spaceDQM;

	@SuppressWarnings("rawtypes")
	@Mock
	EntityService entityService;

	SpacePermissionService service;

	@Before
	public void setUp() {
		service = new SpacePermissionService();
		service.spaceDQM = spaceDQM;
		service.entityService = entityService;
		when(spaceDQM.checkUserIntoMe(anyInt(), anyInt(), anyString())).thenReturn(0);
		when(spaceDQM.checkGroupIntoMe(anyInt(), anyInt(), anyString())).thenReturn(Collections.<Map<String, Object>>emptyList());
	}

	private static WeSpace space(AuthorityType view, AuthorityType edit) {
		WeSpace s = new WeSpace(SPACE);
		s.setWe_view_privacy(view);
		s.setWe_edit_privacy(edit);
		s.setWe_admin_idx(OWNER);
		return s;
	}

	private static MemberSessionVo user(int idx, int grade) {
		MemberSessionVo u = new MemberSessionVo();
		u.setWeUserIdx(idx);
		u.setWeGrade(grade);
		return u;
	}

	@Test
	public void 공개_공간은_로그인한_모두가_보고_고친다() {
		WeSpace s = space(AuthorityType.ALLGROUP, AuthorityType.ALLGROUP);
		assertTrue(service.canView(user(STRANGER, 1), s));
		assertTrue(service.canEdit(user(STRANGER, 1), s));
		assertFalse(service.canManage(user(STRANGER, 1), s));
		assertFalse(service.canView(null, s));
	}

	@Test
	public void 지정_회원_공간은_권한_행이_있는_사람만() {
		WeSpace s = space(AuthorityType.USER, AuthorityType.USER);
		when(spaceDQM.checkUserIntoMe(SPACE, MEMBER, "view")).thenReturn(1);

		assertTrue(service.canView(user(MEMBER, 1), s));
		assertFalse(service.canEdit(user(MEMBER, 1), s));
		assertFalse(service.canView(user(STRANGER, 1), s));
		assertFalse(service.canEdit(user(STRANGER, 1), s));
	}

	@Test
	public void 수정_권한이_있으면_조회도_된다() {
		WeSpace s = space(AuthorityType.USER, AuthorityType.USER);
		when(spaceDQM.checkUserIntoMe(SPACE, MEMBER, "edit")).thenReturn(1);

		assertTrue(service.canEdit(user(MEMBER, 1), s));
		assertTrue(service.canView(user(MEMBER, 1), s));
	}

	@Test
	public void 지정_그룹_공간은_그룹_행으로_판정() {
		WeSpace s = space(AuthorityType.GROUP, AuthorityType.GROUP);
		Map<String, Object> row = new HashMap<String, Object>();
		row.put("we_group_idx", 1);
		List<Map<String, Object>> rows = Collections.singletonList(row);
		when(spaceDQM.checkGroupIntoMe(eq(SPACE), eq(MEMBER), eq("edit"))).thenReturn(rows);

		assertTrue(service.canEdit(user(MEMBER, 1), s));
		assertFalse(service.canEdit(user(STRANGER, 1), s));
	}

	@Test
	public void 지정_그룹_공간도_회원_행을_인정한다() {
		// 36(2026-11-25 사용자 결정): 가입 승인·초대 수락으로 들어온 회원은 그룹 밖이어도 본다
		WeSpace s = space(AuthorityType.GROUP, AuthorityType.GROUP);
		when(spaceDQM.checkUserIntoMe(SPACE, MEMBER, "view")).thenReturn(1);

		assertTrue(service.canView(user(MEMBER, 1), s));
		assertFalse(service.canEdit(user(MEMBER, 1), s));
		assertFalse(service.canView(user(STRANGER, 1), s));
	}

	@Test
	public void 개설자와_등급9는_항상_관리한다() {
		WeSpace s = space(AuthorityType.USER, AuthorityType.USER);
		assertTrue(service.canManage(user(OWNER, 1), s));
		assertTrue(service.canEdit(user(OWNER, 1), s));
		assertTrue(service.canView(user(OWNER, 1), s));
		assertTrue(service.canManage(user(STRANGER, 9), s));
		// 전에는 회원 1번을 관리자로 보았다(AuthorityCheckService). 이제는 등급으로만
		assertFalse(service.canManage(user(1, 1), s));
	}

	@SuppressWarnings("unchecked")
	@Test(expected = SpaceAccessDeniedException.class)
	public void 권한이_없으면_403_예외() throws Throwable {
		when(entityService.getRowEntity(org.mockito.Matchers.any(WeSpace.class))).thenReturn(space(AuthorityType.USER, AuthorityType.USER));
		service.requireView(user(STRANGER, 1), SPACE);
	}

	@Test(expected = ResourceNotFoundException.class)
	public void 없는_공간은_404_예외() throws Throwable {
		service.requireView(user(STRANGER, 1), 999);
	}

	/** 번호가 없으면 조회 조건이 비어 아무 행이나 돌아올 수 있으므로 조회하기 전에 404 */
	@Test(expected = ResourceNotFoundException.class)
	public void 공간_번호가_없으면_404_예외() throws Throwable {
		service.requireEdit(user(STRANGER, 9), null);
	}

	@Test(expected = ResourceNotFoundException.class)
	public void 위키_번호가_없으면_404_예외() throws Throwable {
		service.spaceOfWiki(null);
	}
}
