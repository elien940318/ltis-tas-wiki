package com.ltis.taswiki.web.login.biz;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * R-034 아이디 찾기의 아이디 가리기(LoginBIZ.maskUserId). R-092에서 PasswordServiceTest에서 옮겼다(패키지 전용 메서드라 같은 패키지에 둔다).
 */
public class LoginBIZTest {

	@Test
	public void 아이디_찾기는_이메일이_아닌_아이디도_가린다() {
		assertEquals("meta_kc****", LoginBIZ.maskUserId("meta_kcg_01"));
		assertEquals("u***@taswiki.local", LoginBIZ.maskUserId("user@taswiki.local"));
		assertEquals("a***", LoginBIZ.maskUserId("abcd"));
	}
}
