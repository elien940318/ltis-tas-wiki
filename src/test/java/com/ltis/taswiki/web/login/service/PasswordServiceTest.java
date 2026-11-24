package com.ltis.taswiki.web.login.service;

import static org.junit.Assert.*;

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

/**
 * R-018 비밀번호 저장·비교, R-034 아이디 규칙·임시 비밀번호·아이디 가리기.
 */
public class PasswordServiceTest {

	private final PasswordService service = new PasswordService(PasswordEncoderFactories.createDelegatingPasswordEncoder());

	@Test
	public void 저장_값은_bcrypt이고_같은_비밀번호와_맞는다() {
		String stored = service.encode("taswiki1234");

		assertTrue(stored.startsWith("{bcrypt}"));
		assertTrue(service.matches("taswiki1234", stored));
		assertFalse(service.matches("taswiki12345", stored));
		assertNotEquals("salt가 매번 달라 저장 값이 다르다", stored, service.encode("taswiki1234"));
	}

	@Test
	public void 저장_값이_비었거나_옛_형식이면_맞지_않는다() {
		assertFalse("탈퇴·변환 실패 회원", service.matches("x", ""));
		assertFalse(service.matches("x", null));
		assertFalse(service.matches("", service.encode("x")));
		assertFalse("{id}가 없는 옛 PBE 암호문", service.matches("taswiki1234", "gHvnq6nKvvqDuATPEASpdQ=="));
	}

	@Test
	public void 아이디는_허용_문자와_길이만_검사한다() {
		for (String ok : new String[] { "meta_kcg_01", "user@taswiki.local", "abcd", "a.b-c_d", "META_KCG_01" }) {
			assertTrue(ok, PasswordService.isValidUserId(PasswordService.normalizeUserId(ok)));
		}
		for (String ng : new String[] { "abc", "한글아이디", "a b c d", "abc'd", "<script>", "", null }) {
			assertFalse(String.valueOf(ng), PasswordService.isValidUserId(PasswordService.normalizeUserId(ng)));
		}
		assertFalse("51자", PasswordService.isValidUserId(new String(new char[51]).replace('\0', 'a')));
		assertEquals("meta_kcg_01", PasswordService.normalizeUserId("  META_KCG_01 "));
	}

	@Test
	public void 임시_비밀번호는_12자이고_매번_다르다() {
		Set<String> seen = new HashSet<String>();
		for (int i = 0; i < 20; i++) {
			String temp = service.generateTemporaryPassword();
			assertEquals(12, temp.length());
			assertTrue(temp.matches("[A-Za-z2-9]+"));
			assertTrue(PasswordService.isValidNewPassword(temp));
			seen.add(temp);
		}
		assertEquals(20, seen.size());
	}

	@Test
	public void 아이디_찾기는_이메일이_아닌_아이디도_가린다() {
		assertEquals("meta_kc****", LoginServiceImpl.maskUserId("meta_kcg_01"));
		assertEquals("u***@taswiki.local", LoginServiceImpl.maskUserId("user@taswiki.local"));
		assertEquals("a***", LoginServiceImpl.maskUserId("abcd"));
	}
}
