package com.ltis.taswiki.web.system.interceptor;

import static org.junit.Assert.*;

import java.util.Collections;

import org.junit.After;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ltis.taswiki.web.system.security.MetanetUserDetails;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * R-034: 관리자가 비밀번호를 초기화한 회원은 바꾸기 전까지 /user/password·오류 화면 외에는 쓸 수 없다.
 */
public class PasswordChangeRequiredInterceptorTest {

	private final PasswordChangeRequiredInterceptor interceptor = new PasswordChangeRequiredInterceptor();

	@After
	public void tearDown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	public void 변경이_필요_없으면_통과() throws Exception {
		login("N");
		assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET", "/dashboard"), new MockHttpServletResponse(), null));
	}

	@Test
	public void 비로그인은_통과() throws Exception {
		assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET", "/dashboard"), new MockHttpServletResponse(), null));
	}

	@Test
	public void 변경이_필요하면_화면은_변경_화면으로_이동() throws Exception {
		login("Y");
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertFalse(interceptor.preHandle(new MockHttpServletRequest("GET", "/dashboard"), response, null));
		assertEquals("/app/my/password", response.getRedirectedUrl()); // 40: React 비밀번호 화면
	}

	@Test
	public void 변경이_필요하면_API는_403_JSON() throws Exception {
		login("Y");
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertFalse(interceptor.preHandle(new MockHttpServletRequest("POST", "/api/wikis/1/agree"), response, null));
		assertEquals(403, response.getStatus());
		assertTrue(response.getContentAsString().contains("PASSWORD_CHANGE_REQUIRED"));
	}

	@Test
	public void 변경이_필요하면_그_밖의_요청은_403() throws Exception {
		login("Y");
		MockHttpServletResponse response = new MockHttpServletResponse();

		assertFalse(interceptor.preHandle(new MockHttpServletRequest("POST", "/wiki/new"), response, null));
		assertEquals(403, response.getStatus());
	}

	@Test
	public void 변경_화면과_그_화면이_부르는_API_오류_화면은_허용() throws Exception {
		login("Y");
		for (String[] ok : new String[][] { { "GET", "/app/my/password" }, { "GET", "/app/assets/index-abc.js" }, { "GET", "/api/me" },
				{ "POST", "/api/me/password" }, { "GET", "/user/password" }, { "POST", "/error" } }) {
			assertTrue(ok[0] + " " + ok[1], interceptor.preHandle(new MockHttpServletRequest(ok[0], ok[1]), new MockHttpServletResponse(), null));
		}
	}

	@Test
	public void 변경_중에는_다른_내_정보_API와_화면도_막힌다() throws Exception {
		login("Y");
		for (String[] no : new String[][] { { "GET", "/api/me/profile" }, { "POST", "/api/me/away" }, { "GET", "/app/my/profile" },
				{ "POST", "/user/password" }, { "GET", "/api/me/password" }, { "GET", "/app/dashboard" }, { "GET", "/menu/headerMenu" } }) {
			assertFalse(no[0] + " " + no[1], interceptor.preHandle(new MockHttpServletRequest(no[0], no[1]), new MockHttpServletResponse(), null));
		}
	}

	private static void login(String resetYn) {
		MemberSessionVo vo = new MemberSessionVo(2, "user@taswiki.local", "user");
		vo.setWeUserPwdResetYn(resetYn);
		MetanetUserDetails details = new MetanetUserDetails("user@taswiki.local", "", true, true, true, true,
				Collections.<GrantedAuthority> emptyList(), vo);
		SecurityContextHolder.getContext()
				.setAuthentication(new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
	}
}
