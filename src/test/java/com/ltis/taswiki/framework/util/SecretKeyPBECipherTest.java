package com.ltis.taswiki.framework.util;

import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

import org.junit.Test;

/**
 * 현재 비밀번호 저장 방식(PBEWithMD5AndDES + Base64, 사용자별 키)의 특성 테스트.
 * 로드맵 6단계(BCrypt 일괄 전환)는 기존 값을 이 방식으로 복호화할 수 있다는 것에 의존한다.
 */
public class SecretKeyPBECipherTest {

	/** docker/mysql/initdb/02-dev-users.sql의 개발 계정 값 (로컬 전용) */
	private static final String DEV_KEY = "taswiki-local-dev-key";
	private static final String DEV_ENCRYPTED = "gHvnq6nKvvqDuATPEASpdQ==";
	private static final String DEV_PASSWORD = "taswiki1234";

	@Test
	public void 개발계정_시드값을_복호화한다() {
		assertThat(SecretKeyPBECipher.getUserPassword(DEV_ENCRYPTED, DEV_KEY), is(DEV_PASSWORD));
	}

	@Test
	public void 같은_키와_비밀번호는_같은_암호문이_된다() {
		// salt가 고정이라 결과가 결정적이다. 그래서 시드 SQL에 미리 계산한 값을 넣을 수 있다.
		assertThat(SecretKeyPBECipher.setUserPassword(DEV_PASSWORD, DEV_KEY), is(DEV_ENCRYPTED));
	}

	@Test
	public void 암호화한_값을_같은_키로_복호화하면_원래_값이다() {
		String key = "another-test-key";
		for (String plain : new String[] { "a", "P@ssw0rd!", "한글비밀번호" }) {
			String encrypted = SecretKeyPBECipher.setUserPassword(plain, key);
			assertTrue(encrypted.length() > 0);
			assertThat(encrypted, not(plain));
			assertThat(SecretKeyPBECipher.getUserPassword(encrypted, key), is(plain));
		}
	}

	@Test
	public void 다른_키로는_원래_값을_얻지_못한다() {
		String encrypted = SecretKeyPBECipher.setUserPassword(DEV_PASSWORD, DEV_KEY);
		// 키가 다르면 패딩 오류로 빈 문자열이 되거나(예외를 삼킴) 다른 값이 나온다
		assertThat(SecretKeyPBECipher.getUserPassword(encrypted, "wrong-key"), not(DEV_PASSWORD));
	}
}
