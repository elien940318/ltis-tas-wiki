package com.ltis.taswiki.web.login.service;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 비밀번호 저장·비교와 아이디 규칙 (R-018, R-034).
 * 비밀번호는 PasswordEncoder(DelegatingPasswordEncoder, 기본 BCrypt) 저장 값으로만 다룬다. 평문·저장 값을 로그에 남기지 않는다.
 * 전에는 회원별 키(we_user_key)로 PBEWithMD5AndDES 암호화해서 복호화할 수 있었다(V2__bcrypt_passwords가 변환).
 */
@Service("passwordService")
public class PasswordService {

	/**
	 * 아이디 허용 문자·길이 (2026-11-24 사용자 결정: 형식은 정하지 않음, 예상 형식 meta_kcg_01).
	 * 특정 형식을 강제하지 않는다. '@'는 기존 이메일 아이디와 같은 모양을 허용하려고 넣었다.
	 */
	public static final Pattern USER_ID_PATTERN = Pattern.compile("^[a-z0-9._@-]{4,50}$");

	/** 새 비밀번호 최소 길이(가입 화면의 권장과 같음) */
	public static final int MIN_PASSWORD_LENGTH = 6;

	/** 임시 비밀번호 문자(헷갈리는 0·O·1·l·I 제외) */
	private static final char[] TEMP_CHARS = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

	private static final int TEMP_LENGTH = 12;

	private final SecureRandom random = new SecureRandom();

	@Autowired
	private PasswordEncoder passwordEncoder;

	public PasswordService() {
	}

	/** 단위 테스트용 */
	public PasswordService(PasswordEncoder passwordEncoder) {
		this.passwordEncoder = passwordEncoder;
	}

	/** 저장할 값({bcrypt}…) */
	public String encode(String rawPassword) {
		if (rawPassword == null || rawPassword.isEmpty()) {
			throw new IllegalArgumentException("비밀번호가 비어 있습니다");
		}
		return passwordEncoder.encode(rawPassword);
	}

	/** 입력한 비밀번호가 저장 값과 같은가. 저장 값이 비어 있거나(탈퇴·변환 실패) 형식이 다르면 false */
	public boolean matches(String rawPassword, String storedPassword) {
		if (rawPassword == null || rawPassword.isEmpty() || storedPassword == null || storedPassword.isEmpty()) {
			return false;
		}
		try {
			return passwordEncoder.matches(rawPassword, storedPassword);
		} catch (IllegalArgumentException e) {
			// {id}가 없는 옛 값 등
			return false;
		}
	}

	/** 관리자 초기화용 임시 비밀번호. 저장하거나 로그에 남기지 않는다 */
	public String generateTemporaryPassword() {
		StringBuilder sb = new StringBuilder(TEMP_LENGTH);
		for (int i = 0; i < TEMP_LENGTH; i++) {
			sb.append(TEMP_CHARS[random.nextInt(TEMP_CHARS.length)]);
		}
		return sb.toString();
	}

	/** 아이디를 저장·조회하는 모양으로(앞뒤 공백 제거, 소문자). 로그인도 소문자로 조회한다 */
	public static String normalizeUserId(String userId) {
		return userId == null ? null : userId.trim().toLowerCase(Locale.ROOT);
	}

	/** 정규화한 아이디가 허용 문자·길이인가 */
	public static boolean isValidUserId(String normalizedUserId) {
		return normalizedUserId != null && USER_ID_PATTERN.matcher(normalizedUserId).matches();
	}

	public static boolean isValidNewPassword(String rawPassword) {
		return rawPassword != null && rawPassword.length() >= MIN_PASSWORD_LENGTH;
	}
}
