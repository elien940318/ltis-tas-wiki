package com.ltis.taswiki.install.migration;

import static org.junit.Assert.*;

import org.junit.Test;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * R-018: V2 마이그레이션의 비밀번호 변환(옛 PBEWithMD5AndDES 복호화 → BCrypt).
 * 전에는 SecretKeyPBECipherTest가 옛 방식 자체를 시험했다(클래스와 함께 삭제).
 */
public class V2__bcrypt_passwordsTest {

	/** 변환 전 개발 계정 값(docker/flyway-dev/R__dev_seed.sql의 옛 내용, 로컬 전용) */
	private static final String DEV_KEY = "taswiki-local-dev-key";
	private static final String DEV_ENCRYPTED = "gHvnq6nKvvqDuATPEASpdQ==";
	private static final String DEV_PASSWORD = "taswiki1234";

	private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

	@Test
	public void 옛_암호문을_복호화한다() {
		assertEquals(DEV_PASSWORD, V2__bcrypt_passwords.decryptLegacy(DEV_ENCRYPTED, DEV_KEY));
	}

	@Test
	public void 변환한_값은_bcrypt이고_원래_비밀번호와_맞는다() {
		String encoded = V2__bcrypt_passwords.convert(DEV_KEY, DEV_ENCRYPTED, encoder);

		assertTrue(encoded.startsWith("{bcrypt}$2a$"));
		assertTrue("WE_USER_PWD VARCHAR(100)에 들어감", encoded.length() <= 100);
		assertTrue(encoder.matches(DEV_PASSWORD, encoded));
		assertFalse(encoder.matches("wrong", encoded));
	}

	@Test
	public void 비었거나_복호화할_수_없으면_null() {
		assertNull(V2__bcrypt_passwords.convert("", "", encoder));
		assertNull(V2__bcrypt_passwords.convert(DEV_KEY, "", encoder));
		assertNull(V2__bcrypt_passwords.convert(null, DEV_ENCRYPTED, encoder));
		assertNull("Base64가 아닌 값", V2__bcrypt_passwords.decryptLegacy("not-base64!!", DEV_KEY));
	}

	@Test
	public void 다른_키로는_원래_비밀번호를_얻지_못한다() {
		assertNotEquals(DEV_PASSWORD, V2__bcrypt_passwords.decryptLegacy(DEV_ENCRYPTED, "wrong-key"));
	}
}
