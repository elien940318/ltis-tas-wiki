package com.ltis.taswiki.web.user.myinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.util.Collections;

import org.junit.Test;

import com.ltis.taswiki.MapperFakes;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.UploadedImage;
import com.ltis.taswiki.web.domain.WeAddFriendDEM;
import com.ltis.taswiki.web.domain.WeProfileDEM;
import com.ltis.taswiki.web.domain.WeUserDEM;
import com.ltis.taswiki.web.user.controller.MyInfoController;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/** 내 정보 입력 검사·닉네임 중복·사진 주소·옛 주소 (40-my-info-screens) */
public class MyInfoServiceTest {

	/** 프로필 저장 인자를 기록하는 가짜 매퍼(MyInfoDQM·WeUserDEM·WeProfileDEM·WeAddFriendDEM). taken이면 닉네임이 다른 회원 것 */
	static class FakeDao {
		boolean taken;
		int savedUser = -1;
		String savedName;
		String savedNick;
		String savedSite;

		public int nickTaken(int userIdx, String nick) {
			return taken ? 1 : 0;
		}

		public int updateUser(int userIdx, String name, String nick) {
			savedUser = userIdx;
			savedName = name;
			savedNick = nick;
			return 1;
		}

		public int updateSite(int userIdx, String site) {
			savedSite = site;
			return 1;
		}
	}

	private static MyInfoService service(FakeDao dao) throws Exception {
		MyInfoService s = new MyInfoService();
		inject(s, dao);
		return s;
	}

	private static void inject(MyInfoService s, FakeDao dao) throws Exception {
		set(s, "myInfoDQM", MapperFakes.of(MyInfoDQM.class, dao));
		set(s, "weUserDEM", MapperFakes.of(WeUserDEM.class, dao));
		set(s, "weProfileDEM", MapperFakes.of(WeProfileDEM.class, dao));
		set(s, "weAddFriendDEM", MapperFakes.of(WeAddFriendDEM.class, dao));
	}

	private static void set(MyInfoService s, String name, Object value) throws Exception {
		Field f = MyInfoService.class.getDeclaredField(name);
		f.setAccessible(true);
		f.set(s, value);
	}

	private static MemberSessionVo me() {
		MemberSessionVo vo = new MemberSessionVo(7, "me@taswiki.local", "옛이름");
		vo.setWeUserNick("옛닉");
		return vo;
	}

	private static void assertStatus(int status, Runnable r) {
		try {
			r.run();
			fail(status + "이어야 한다");
		} catch (ApiException e) {
			assertEquals(status, e.getStatus());
		}
	}

	private static String repeat(String s, int n) {
		return String.join("", Collections.nCopies(n, s));
	}

	@Test
	public void 프로필은_세션_회원에게_저장하고_세션도_바꾼다() throws Exception {
		FakeDao dao = new FakeDao();
		MemberSessionVo me = me();
		service(dao).updateProfile(me, "  홍길동 ", " 길동 ", " https://example.test ");
		assertEquals(7, dao.savedUser);
		assertEquals("홍길동", dao.savedName);
		assertEquals("길동", dao.savedNick);
		assertEquals("https://example.test", dao.savedSite);
		assertEquals("길동", me.getWeUserNick());
		assertEquals("홍길동", me.getWeUserName());

		service(dao).updateProfile(me, "이름", "닉", null);
		assertEquals("", dao.savedSite);
	}

	@Test
	public void 다른_회원의_닉네임이면_409_세션은_그대로() throws Exception {
		FakeDao dao = new FakeDao();
		dao.taken = true;
		MemberSessionVo me = me();
		MyInfoService s = service(dao);
		assertStatus(409, () -> s.updateProfile(me, "이름", "남의닉", ""));
		assertEquals(-1, dao.savedUser);
		assertEquals("옛닉", me.getWeUserNick());
	}

	@Test
	public void 이름_닉네임_사이트_길이() throws Exception {
		MyInfoService s = service(new FakeDao());
		MemberSessionVo me = me();
		assertStatus(400, () -> s.updateProfile(me, " ", "닉", ""));
		assertStatus(400, () -> s.updateProfile(me, "이름", null, ""));
		assertStatus(400, () -> s.updateProfile(me, repeat("가", MyInfoService.NAME_MAX + 1), "닉", ""));
		assertStatus(400, () -> s.updateProfile(me, "이름", repeat("가", MyInfoService.NICK_MAX + 1), ""));
		assertStatus(400, () -> s.updateProfile(me, "이름", "닉", repeat("a", MyInfoService.SITE_MAX + 1)));
		s.updateProfile(me, repeat("가", MyInfoService.NAME_MAX), repeat("나", MyInfoService.NICK_MAX), repeat("a", MyInfoService.SITE_MAX));
	}

	@Test
	public void 사진_주소와_원래_이름() {
		assertNull(MyInfoService.photoUrl(null, "a.png"));
		assertNull(MyInfoService.photoUrl("", "a.png"));
		assertNull(MyInfoService.photoUrl("/profile/7/", ""));
		assertEquals("/resource/real/profile/7/a.png", MyInfoService.photoUrl("/profile/7/", "a.png"));
		assertEquals("/resource/real/2/20261123/thumb/t.png", MyInfoService.photoUrl("/2/20261123/thumb/", "t.png")); // 옛 저장 값
		assertEquals(50, MyInfoService.shortName(repeat("a", 60) + ".png").length());
		assertEquals("", MyInfoService.shortName(null));
	}

	@Test
	public void 사진은_그림만() {
		assertStatus(400, () -> UploadedImage.check("사진", "a.html", new byte[] { 1 }));
		assertStatus(400, () -> UploadedImage.check("사진", "a.png", "<html>".getBytes()));
		assertStatus(400, () -> UploadedImage.check("사진", "a.png", new byte[(int) UploadedImage.MAX_BYTES + 1]));
	}

	/** 인맥 추가: 지운 인맥(N)은 다시 켠다(옛 로직은 다시 추가할 수 없었다, 40 검증에서 찾음). 포인트는 처음 추가할 때만 */
	@Test
	public void 인맥_추가는_지운_관계를_다시_켠다() throws Throwable {
		final String[] row = { "N" };
		final java.util.List<String> calls = new java.util.ArrayList<String>();
		FakeDao dao = new FakeDao() {
			public int activeUser(int userIdx) {
				return userIdx != 99 ? 1 : 0;
			}

			public String friendRow(int userIdx, int targetIdx) {
				return row[0];
			}

			public int insertFriend(int userIdx, int targetIdx) {
				calls.add("insert " + userIdx + "->" + targetIdx);
				return 1;
			}

			public int reactivateFriend(int userIdx, int targetIdx) {
				calls.add("reactivate " + userIdx + "->" + targetIdx);
				return 1;
			}
		};
		MyInfoService s = new MyInfoService();
		inject(s, dao);
		com.ltis.taswiki.web.wiki.common.service.CommonService common = org.mockito.Mockito.mock(com.ltis.taswiki.web.wiki.common.service.CommonService.class);
		Field c = MyInfoService.class.getDeclaredField("commonService");
		c.setAccessible(true);
		c.set(s, common);

		assertEquals("관심인맥으로 등록했습니다.", s.addFriend(2, 1));
		assertEquals("reactivate 2->1", calls.get(0));
		org.mockito.Mockito.verifyZeroInteractions(common); // 다시 켤 때는 포인트 없음

		row[0] = null;
		assertEquals("관심인맥으로 등록했습니다.", s.addFriend(2, 1));
		assertEquals("insert 2->1", calls.get(1));
		org.mockito.Mockito.verify(common).updateUserPoint(1, com.ltis.taswiki.web.domain.WePoint.ADD_FRIEND.point);

		row[0] = "Y";
		assertEquals("이미 관심인맥으로 등록되어 있습니다.", s.addFriend(2, 1));
		assertEquals("본인을 관심인맥으로 추가할 수 없습니다.", s.addFriend(2, 2));
		assertEquals(2, calls.size());
		try {
			s.addFriend(2, 99);
			fail("404여야 한다");
		} catch (ApiException e) {
			assertEquals(404, e.getStatus());
		}
		try {
			s.addFriend(2, null);
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	@Test
	public void 옛_내_정보_주소는_새_화면으로() {
		MyInfoController c = new MyInfoController();
		assertEquals("redirect:/app/my/profile", c.profile());
		assertEquals("redirect:/app/my/password", c.passwordForm());
		assertEquals("redirect:/app/my/wikis", c.userAction()); // 활동 내역은 내 위키로 합침(사용자 결정)
		assertEquals("redirect:/app/my/friends", c.userConnection());
		assertEquals("redirect:/app/my/spaces", c.userSpace());
		assertEquals("redirect:/app/favorites", c.userFavorite());
	}
}
