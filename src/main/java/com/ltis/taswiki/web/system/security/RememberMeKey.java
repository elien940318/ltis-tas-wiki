package com.ltis.taswiki.web.system.security;

import java.security.SecureRandom;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

/**
 * 자동 로그인(remember-me) 쿠키 서명 키 (R-018, 2026-11-24).
 * 설정 taswiki.security.remember-me-key(환경 변수 TASWIKI_REMEMBER_ME_KEY). 없으면 기동할 때 무작위 키를 만든다
 * (그러면 앱을 다시 시작할 때 자동 로그인이 풀린다). 키 값은 로그에 남기지 않는다.
 * 전에는 보안 설정에 "gliderWikiUser"로 하드코딩되어 있었고, 쿠키 서명의 비밀번호도 모든 회원이 같은 상수라 쿠키를 위조할 수 있었다.
 * 보안 XML의 remember-me key="#{rememberMeKey.value}"가 쓴다.
 */
public class RememberMeKey {

	private static final Logger logger = LoggerFactory.getLogger(RememberMeKey.class);

	/** 이보다 짧은 설정 키는 쓰지 않는다 */
	static final int MIN_LENGTH = 32;

	@Value("${taswiki.security.remember-me-key:}")
	private String configured;

	private String value;

	public synchronized String getValue() {
		if (value == null) {
			if (configured != null && configured.trim().length() >= MIN_LENGTH) {
				value = configured.trim();
			} else {
				if (configured != null && configured.trim().length() > 0) {
					logger.warn("자동 로그인 키(TASWIKI_REMEMBER_ME_KEY)가 {}자보다 짧아 쓰지 않습니다", MIN_LENGTH);
				}
				byte[] bytes = new byte[48];
				new SecureRandom().nextBytes(bytes);
				value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
				logger.warn("자동 로그인 키(TASWIKI_REMEMBER_ME_KEY)가 없어 무작위 키를 만들었습니다. 앱을 다시 시작하면 자동 로그인이 풀립니다");
			}
		}
		return value;
	}

	/** 단위 테스트용 */
	void setConfigured(String configured) {
		this.configured = configured;
		this.value = null;
	}
}
