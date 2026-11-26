package com.ltis.taswiki.web.system;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 운영(prod 프로필) 필수 설정 검사 (R-028, 2026-11-26 51).
 *
 * application.yml의 prod 프로필은 기본값 없는 자리 표시자라 환경 변수가 아예 없으면 기동하지 않는다. 그런데 환경 변수 파일에
 * 값을 비워 두면(DB_PASSWORD=) 빈 문자열로 들어와 그 검사를 빠져나가고, 자동 로그인 키는 무작위 키로 넘어가 재시작할 때마다
 * 자동 로그인이 풀린다. 비었거나 짧은 값도 기동을 멈추고 이름만 알린다(값은 로그에 남기지 않는다).
 */
@Component
@Profile("prod")
public class ProdConfigCheck {

	static final String[] REQUIRED = { "DB_HOST", "DB_USERNAME", "DB_PASSWORD", "TASWIKI_REMEMBER_ME_KEY" };
	static final int REMEMBER_ME_KEY_MIN = 32;

	@Autowired
	private Environment environment;

	@PostConstruct
	public void check() {
		List<String> problems = problems(environment);
		if (!problems.isEmpty()) {
			throw new IllegalStateException("운영 설정이 빠졌습니다(prod 프로필): " + String.join(", ", problems)
					+ ". docker/prod/.env.example을 보고 채우세요");
		}
	}

	static List<String> problems(Environment env) {
		List<String> problems = new ArrayList<String>();
		for (String name : REQUIRED) {
			String value = env.getProperty(name);
			if (value == null || value.trim().isEmpty()) {
				problems.add(name + " 없음");
			}
		}
		String key = env.getProperty("TASWIKI_REMEMBER_ME_KEY");
		if (key != null && !key.trim().isEmpty() && key.trim().length() < REMEMBER_ME_KEY_MIN) {
			problems.add("TASWIKI_REMEMBER_ME_KEY " + REMEMBER_ME_KEY_MIN + "자 미만");
		}
		return problems;
	}

	void setEnvironment(Environment environment) {
		this.environment = environment;
	}
}
