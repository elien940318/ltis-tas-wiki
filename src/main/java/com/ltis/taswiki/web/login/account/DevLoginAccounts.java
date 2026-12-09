package com.ltis.taswiki.web.login.account;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 로그인 화면에 보여 줄 개발용 시험 계정 목록 (R-076). 설정 taswiki.dev-login-accounts(환경 변수 TASWIKI_DEV_LOGIN_ACCOUNTS)가
 * 가리키는 JSON 파일([{userId, password, role}])을 요청마다 읽는다. 설정이 없으면(기본, 운영 prod 프로필은 강제로 비움) 빈 목록이다.
 * 개발 compose만 docker/app/dev-login-accounts.json을 지정한다. 파일을 읽지 못하면 빈 목록(로그인 화면은 그대로).
 */
@Component("devLoginAccounts")
public class DevLoginAccounts {

	private static final Logger logger = LoggerFactory.getLogger(DevLoginAccounts.class);
	private static final ObjectMapper MAPPER = new ObjectMapper();
	/** 화면이 감당할 수 있는 만큼만 */
	static final int MAX = 50;

	private final String path;

	public DevLoginAccounts(@Value("${taswiki.dev-login-accounts:}") String path) {
		this.path = path == null ? "" : path.trim();
		if (!this.path.isEmpty()) {
			logger.warn("로그인 화면에 개발용 시험 계정 목록을 보여 줍니다(taswiki.dev-login-accounts). 개발 환경에서만 켭니다");
		}
	}

	public boolean enabled() {
		return !path.isEmpty();
	}

	/** {userId, password, role} 목록. 문자열이 아닌 항목·빈 아이디는 건너뛴다 */
	public List<Map<String, String>> list() {
		if (!enabled()) {
			return Collections.emptyList();
		}
		try {
			JsonNode root = MAPPER.readTree(new File(path));
			List<Map<String, String>> out = new ArrayList<Map<String, String>>();
			if (root != null && root.isArray()) {
				for (JsonNode n : root) {
					String userId = text(n, "userId");
					if (userId.isEmpty() || out.size() >= MAX) {
						continue;
					}
					Map<String, String> row = new LinkedHashMap<String, String>();
					row.put("userId", userId);
					row.put("password", text(n, "password"));
					row.put("role", text(n, "role"));
					out.add(row);
				}
			}
			return out;
		} catch (Exception e) {
			logger.warn("개발용 시험 계정 목록을 읽지 못했습니다: {}", e.getMessage());
			return Collections.emptyList();
		}
	}

	private static String text(JsonNode n, String field) {
		JsonNode v = n == null ? null : n.get(field);
		return v != null && v.isTextual() ? v.asText().trim() : "";
	}
}
