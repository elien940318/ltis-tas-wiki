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

import com.ltis.taswiki.web.system.security.GliderwikiUserDetails;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * R-034: 관리자가 비밀번호를 초기화한 회원은 바꾸기 전까지 /user/password·/menu/** 외에는 쓸 수 없다.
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
		assertEquals("/user/password", response.getRedirectedUrl());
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
	public void 변경_화면과_레이아웃_조각은_허용() throws Exception {
		login("Y");
		assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET", "/user/password"), new MockHttpServletResponse(), null));
		assertTrue(interceptor.preHandle(new MockHttpServletRequest("POST", "/user/password"), new MockHttpServletResponse(), null));
		assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET", "/menu/headerMenu"), new MockHttpServletResponse(), null));
	}

	private static void login(String resetYn) {
		MemberSessionVo vo = new MemberSessionVo(2, "user@taswiki.local", "user");
		vo.setWeUserPwdResetYn(resetYn);
		GliderwikiUserDetails details = new GliderwikiUserDetails("user@taswiki.local", "", true, true, true, true,
				Collections.<GrantedAuthority> emptyList(), vo);
		SecurityContextHolder.getContext()
				.setAuthentication(new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
	}
}
