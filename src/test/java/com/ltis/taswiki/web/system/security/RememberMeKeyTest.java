package com.ltis.taswiki.web.system.security;

import static org.junit.Assert.*;

import org.junit.Test;

/**
 * R-018: 자동 로그인 쿠키 서명 키. 설정 값(32자 이상)을 쓰고, 없거나 짧으면 무작위 키(하드코딩 키 없음).
 */
public class RememberMeKeyTest {

	@Test
	public void 설정한_키를_쓴다() {
		RememberMeKey key = new RememberMeKey();
		key.setConfigured("0123456789abcdef0123456789abcdef-configured");

		assertEquals("0123456789abcdef0123456789abcdef-configured", key.getValue());
	}

	@Test
	public void 없거나_짧으면_무작위_키이고_한_번_정하면_같다() {
		RememberMeKey key = new RememberMeKey();
		key.setConfigured("");
		String first = key.getValue();

		assertTrue(first.length() >= RememberMeKey.MIN_LENGTH);
		assertNotEquals("gliderWikiUser", first);
		assertEquals("같은 실행 안에서는 같은 키", first, key.getValue());

		RememberMeKey other = new RememberMeKey();
		other.setConfigured("short");
		assertNotEquals(first, other.getValue());
	}
}
