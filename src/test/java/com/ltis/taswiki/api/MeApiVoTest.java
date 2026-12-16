package com.ltis.taswiki.api;

import static org.junit.Assert.*;

import java.util.Arrays;

import org.junit.Test;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.common.biz.dao.vo.WikiFavoriteVo;

/**
 * R-019: React 화면용 새 API의 응답 VO (camelCase, 필요한 값만).
 */
public class MeApiVoTest {

	@Test
	public void 회원_요약은_관리자_여부와_비밀번호_변경_필요만_담는다() {
		MemberSessionVo user = user(9, "N");
		MeVo me = MeVo.of(user);
		assertEquals(Integer.valueOf(7), me.getUserIdx());
		assertEquals("meta_kcg_01", me.getUserId());
		assertEquals("닉", me.getNick());
		assertTrue(me.isAdmin());
		assertFalse(me.isPasswordChangeRequired());

		MeVo normal = MeVo.of(user(1, "Y"));
		assertFalse(normal.isAdmin());
		assertTrue(normal.isPasswordChangeRequired());
	}

	@Test
	public void 즐겨찾기는_공간과_위키로_나눠_필요한_값만() {
		WikiFavoriteVo space = new WikiFavoriteVo();
		space.setWeSpaceIdx(3);
		space.setWeSpaceName("공간");
		space.setWeAddDate("2026-11-24 10:00:00");
		WikiFavoriteVo wiki = new WikiFavoriteVo();
		wiki.setWeWikiIdx(21);
		wiki.setWeSpaceIdx(3);
		wiki.setWeWikiTitle("위키");
		wiki.setWeAddDate("2026-11-24 11:00:00");

		FavoritesVo vo = FavoritesVo.of(Arrays.asList(space), Arrays.asList(wiki));
		assertEquals(1, vo.getSpaces().size());
		assertEquals(Integer.valueOf(3), vo.getSpaces().get(0).getSpaceIdx());
		assertEquals("공간", vo.getSpaces().get(0).getName());
		assertEquals("2026-11-24 10:00:00", vo.getSpaces().get(0).getAddedAt());
		assertEquals(Integer.valueOf(21), vo.getWikis().get(0).getWikiIdx());
		assertEquals(Integer.valueOf(3), vo.getWikis().get(0).getSpaceIdx());
		assertEquals("위키", vo.getWikis().get(0).getTitle());
	}

	@Test
	public void 즐겨찾기_목록이_없으면_빈_배열() {
		FavoritesVo vo = FavoritesVo.of(null, null);
		assertTrue(vo.getSpaces().isEmpty());
		assertTrue(vo.getWikis().isEmpty());
	}

	private static MemberSessionVo user(int grade, String resetYn) {
		MemberSessionVo user = new MemberSessionVo();
		user.setWeUserIdx(7);
		user.setWeUserId("meta_kcg_01");
		user.setWeUserNick("닉");
		user.setWeGrade(grade);
		user.setWeUserPwdResetYn(resetYn);
		return user;
	}
}
