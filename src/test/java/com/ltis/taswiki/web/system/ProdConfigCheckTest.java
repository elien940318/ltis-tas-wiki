package com.ltis.taswiki.web.system;

import static org.junit.Assert.*;

import org.junit.Test;
import org.springframework.mock.env.MockEnvironment;

/**
 * R-028 (51): 운영 필수 설정이 없거나 비었거나 짧으면 기동을 멈춘다. 메시지에 값은 넣지 않는다.
 */
public class ProdConfigCheckTest {

	private static MockEnvironment full() {
		return new MockEnvironment().withProperty("DB_HOST", "db").withProperty("DB_USERNAME", "taswiki")
				.withProperty("DB_PASSWORD", "s3cret-value").withProperty("TASWIKI_REMEMBER_ME_KEY", "k23456789012345678901234567890123");
	}

	@Test
	public void 모두_있으면_통과() {
		ProdConfigCheck check = new ProdConfigCheck();
		check.setEnvironment(full());
		check.check();
		assertTrue(ProdConfigCheck.problems(full()).isEmpty());
	}

	@Test
	public void 빈_값과_없는_값은_이름만_알린다() {
		MockEnvironment env = full().withProperty("DB_PASSWORD", "  ");
		env.setProperty("TASWIKI_REMEMBER_ME_KEY", "");
		ProdConfigCheck check = new ProdConfigCheck();
		check.setEnvironment(new MockEnvironment().withProperty("DB_HOST", "db").withProperty("DB_PASSWORD", "s3cret-value"));
		try {
			check.check();
			fail("기동을 멈춰야 한다");
		} catch (IllegalStateException e) {
			assertTrue(e.getMessage().contains("DB_USERNAME 없음"));
			assertTrue(e.getMessage().contains("TASWIKI_REMEMBER_ME_KEY 없음"));
			assertFalse("값을 메시지에 넣지 않는다", e.getMessage().contains("s3cret-value"));
		}
		assertEquals(2, ProdConfigCheck.problems(env).size());
	}

	@Test
	public void 자동_로그인_키가_짧으면_막는다() {
		MockEnvironment env = full().withProperty("TASWIKI_REMEMBER_ME_KEY", "short");
		assertEquals("[TASWIKI_REMEMBER_ME_KEY 32자 미만]", ProdConfigCheck.problems(env).toString());
	}
}
