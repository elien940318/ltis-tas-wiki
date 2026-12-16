package com.ltis.taswiki.web.login.account.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.util.Collections;

import org.junit.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.common.biz.dao.vo.WeUser;
import com.ltis.taswiki.web.login.controller.LoginController;
import com.ltis.taswiki.web.login.biz.LoginBIZ;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.main.controller.MainController;
import com.ltis.taswiki.web.system.security.UserAuthenticationFailureHandler;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.login.account.biz.dao.AccountDQM;

/** 가입 검사·중복, 아이디 찾기, 로그인 실패 이동, 첫 화면·옛 가입 주소 (41-login-join-screens) */
public class AccountBIZTest {

	private static final PasswordService PASSWORDS = new PasswordService(PasswordEncoderFactories.createDelegatingPasswordEncoder());

	static class FakeDao implements AccountDQM {
		boolean idTaken;
		boolean nickTaken;

		@Override
		public int idTaken(String userId) {
			return idTaken ? 1 : 0;
		}

		@Override
		public int nickTaken(String nick) {
			return nickTaken ? 1 : 0;
		}
	}

	/** 저장한 회원과 아이디 찾기 결과를 흉내 내는 LoginBIZ */
	static class FakeLogin extends LoginBIZ {
		WeUser saved;
		String masked;

		@Override
		public MemberSessionVo getRowWeUserById(String id) {
			return null;
		}

		@Override
		public String getLoginPassword(String userId) {
			return null;
		}

		@Override
		public int updatePassword(int userIdx, String encodedPassword, String resetYn) {
			return 0;
		}

		@Override
		public int registUser(WeUser weUser) {
			saved = weUser;
			return 1;
		}

		@Override
		public String findUserId(String userPassword, String userNick) {
			return masked;
		}

		@Override
		public void updateLastVisitDate(int userIdx) {
		}
	}

	private static void set(Object target, String name, Object value) throws Exception {
		Field f = AccountBIZ.class.getDeclaredField(name);
		f.setAccessible(true);
		f.set(target, value);
	}

	private static AccountBIZ service(FakeDao dao, FakeLogin login) throws Exception {
		AccountBIZ s = new AccountBIZ();
		set(s, "accountDQM", dao);
		set(s, "loginBIZ", login);
		set(s, "passwordService", PASSWORDS);
		return s;
	}

	interface Call {
		void run() throws Throwable;
	}

	private static void assertStatus(int status, Call r) throws Throwable {
		try {
			r.run();
			fail(status + "이어야 한다");
		} catch (ApiException e) {
			assertEquals(status, e.getStatus());
		}
	}

	@Test
	public void 가입은_아이디를_소문자로_승인_전_계정으로_비밀번호는_BCrypt로_저장한다() throws Throwable {
		FakeLogin login = new FakeLogin();
		service(new FakeDao(), login).join(" New.User@Taswiki.Test ", " 새 회원 ", " 새닉 ", "taswiki1234");
		assertEquals("new.user@taswiki.test", login.saved.getWe_user_id());
		assertEquals("새 회원", login.saved.getWe_user_name());
		assertEquals("새닉", login.saved.getWe_user_nick());
		assertEquals("N", login.saved.getWe_user_auth_yn());
		assertTrue(PASSWORDS.matches("taswiki1234", login.saved.getWe_user_pwd()));
	}

	@Test
	public void 가입_값_검사는_400() throws Throwable {
		FakeLogin login = new FakeLogin();
		AccountBIZ s = service(new FakeDao(), login);
		String nick31 = String.join("", Collections.nCopies(31, "가"));
		assertStatus(400, () -> s.join("ab", "이름", "닉", "taswiki1234")); // 아이디 3자
		assertStatus(400, () -> s.join("bad id!", "이름", "닉", "taswiki1234")); // 허용하지 않는 문자
		assertStatus(400, () -> s.join("gooduser", "  ", "닉", "taswiki1234"));
		assertStatus(400, () -> s.join("gooduser", "이름", nick31, "taswiki1234"));
		assertStatus(400, () -> s.join("gooduser", "이름", "닉", "12345"));
		assertNull(login.saved);
	}

	@Test
	public void 겹치는_아이디와_닉네임은_409() throws Throwable {
		FakeDao dao = new FakeDao();
		FakeLogin login = new FakeLogin();
		AccountBIZ s = service(dao, login);
		dao.idTaken = true;
		assertStatus(409, () -> s.join("gooduser", "이름", "닉", "taswiki1234"));
		dao.idTaken = false;
		dao.nickTaken = true;
		assertStatus(409, () -> s.join("gooduser", "이름", "닉", "taswiki1234"));
		assertNull(login.saved);
	}

	@Test
	public void 아이디_찾기는_맞지_않으면_같은_404() throws Throwable {
		FakeLogin login = new FakeLogin();
		AccountBIZ s = service(new FakeDao(), login);
		assertStatus(400, () -> s.findId(" ", "pw"));
		assertStatus(404, () -> s.findId("닉", "pw"));
		login.masked = "u***@taswiki.local";
		assertEquals("u***@taswiki.local", s.findId(" 닉 ", "pw"));
	}

	@Test
	public void 로그인_실패는_앱_안의_경로로만_이동한다() {
		BadCredentialsException bad = new BadCredentialsException("x");
		assertEquals("/app/login?error=bad", UserAuthenticationFailureHandler.failureUrl(null, null, bad));
		assertEquals("/app/login?error=disabled", UserAuthenticationFailureHandler.failureUrl("/app/login", null, new DisabledException("x")));
		assertEquals("/app/login?error=bad", UserAuthenticationFailureHandler.failureUrl("https://evil.test/", null, bad));
		assertEquals("/app/login?error=bad", UserAuthenticationFailureHandler.failureUrl("//evil.test/", null, bad));
		assertEquals("/app/login?error=bad", UserAuthenticationFailureHandler.failureUrl("/\\evil.test", null, bad));
		// 관리자 로그인 JSP
		assertEquals("/admin/wikiadminlogin?login_error=true&forwardUrl=/admin/index",
				UserAuthenticationFailureHandler.failureUrl("/admin/wikiadminlogin?login_error=true", "/admin/index", bad));
		assertEquals("/admin/wikiadminlogin?login_error=true",
				UserAuthenticationFailureHandler.failureUrl("/admin/wikiadminlogin?login_error=true", "https://evil.test", bad));
		assertFalse(UserAuthenticationFailureHandler.isLocalPath("/a\r\nSet-Cookie: x"));
	}

	@Test
	public void 첫_화면과_옛_가입_주소는_React_화면으로() {
		MainController main = new MainController();
		assertEquals("redirect:/app/login", main.home(MemberSessionVo.GUEST_USER));
		assertEquals("redirect:/app/dashboard", main.home(new MemberSessionVo(1, "admin@taswiki.local", "관리자")));
		assertEquals("redirect:/app/join", new LoginController().join());
	}
}
