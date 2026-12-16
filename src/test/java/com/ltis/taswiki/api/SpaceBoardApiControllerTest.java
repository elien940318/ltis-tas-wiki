package com.ltis.taswiki.api;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/** 게시판 작성자 판정 (38-space-board-screens). 공간 관리 권한은 SpacePermissionServiceTest가 본다 */
public class SpaceBoardApiControllerTest {

	@Test
	public void 작성자는_세션_회원_번호로_판정한다() {
		MemberSessionVo me = new MemberSessionVo();
		me.setWeUserIdx(5);
		assertTrue(SpaceBoardApiController.isAuthor(me, 5));
		assertTrue(SpaceBoardApiController.isAuthor(me, Long.valueOf(5))); // 쿼리 결과의 숫자 종류와 상관없이
		assertFalse(SpaceBoardApiController.isAuthor(me, 6));
		assertFalse(SpaceBoardApiController.isAuthor(me, null)); // 작성자가 없는 옛 글
		assertFalse(SpaceBoardApiController.isAuthor(me, "5"));
	}
}
