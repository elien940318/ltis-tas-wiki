package com.ltis.taswiki.install;

import javax.annotation.PostConstruct;
import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;

import com.ltis.taswiki.framework.util.SecretKeyPBECipher;
import com.ltis.taswiki.framework.util.StringUtil;

/**
 * 초기 관리자 계정을 만든다 (웹 인스톨러를 대체, R-023).
 *
 * 앱이 시작될 때 WE_USER에 사용자가 한 명도 없으면, 환경 변수 TASWIKI_ADMIN_ID / TASWIKI_ADMIN_PASSWORD
 * (없으면 JVM 시스템 속성 taswiki.admin.id / taswiki.admin.password)로 관리자를 1번 사용자로 만든다.
 * 기본 데이터(Flyway V1__baseline.sql)가 1번 사용자를 공간·그룹을 만든 사람과 기본 그룹 회원으로 쓰기 때문에 1번이어야 한다.
 * 사용자가 한 명이라도 있으면 아무것도 하지 않는다.
 *
 * Flyway가 스키마를 만든 뒤에 실행되도록 @DependsOnDatabaseInitialization을 붙인다(R-039).
 *
 * 비밀번호·키는 로그에 남기지 않는다. 처음 로그인한 뒤 비밀번호를 바꾸고 환경 변수를 지운다.
 * 비밀번호 암호화는 회원 가입(LoginController.registUser)과 같다. R-018(BCrypt)에서 함께 바꾼다.
 *
 * 서블릿 컨텍스트의 컴포넌트 스캔은 @Service를 제외하므로 루트 컨텍스트에서 한 번만 실행된다.
 */
@Service
@DependsOnDatabaseInitialization
public class InitialAdminCreator {

	static final String ENV_ADMIN_ID = "TASWIKI_ADMIN_ID";
	static final String ENV_ADMIN_PASSWORD = "TASWIKI_ADMIN_PASSWORD";
	static final String PROP_ADMIN_ID = "taswiki.admin.id";
	static final String PROP_ADMIN_PASSWORD = "taswiki.admin.password";

	static final int ADMIN_USER_IDX = 1;
	static final int ADMIN_GRADE = 9;

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	@Qualifier("dataSource")
	private DataSource dataSource;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@PostConstruct
	public void createIfNoUser() {
		JdbcTemplate jdbc = new JdbcTemplate(dataSource);

		int userCount;
		try {
			userCount = jdbc.queryForObject("SELECT COUNT(*) FROM we_user", Integer.class);
		} catch (RuntimeException e) {
			// 스키마가 없는 DB 등. 앱 기동은 막지 않는다.
			logger.warn("초기 관리자: 사용자 테이블을 조회하지 못해 건너뜁니다 ({})", e.getClass().getSimpleName());
			return;
		}

		if (userCount > 0) {
			logger.debug("초기 관리자: 사용자가 이미 있어 건너뜁니다");
			return;
		}

		String id = setting(ENV_ADMIN_ID, PROP_ADMIN_ID);
		final String adminId = (id == null) ? null : id.trim();
		final String adminPassword = setting(ENV_ADMIN_PASSWORD, PROP_ADMIN_PASSWORD);

		if (adminId == null || adminPassword == null) {
			logger.warn("초기 관리자: 사용자가 한 명도 없습니다. 환경 변수 {}와 {}를 지정하고 다시 시작하면 관리자 계정을 만듭니다",
					ENV_ADMIN_ID, ENV_ADMIN_PASSWORD);
			return;
		}

		final String passKey = StringUtil.stringBuffersChars(128);
		final String encrypted = SecretKeyPBECipher.setUserPassword(adminPassword, passKey);
		if (encrypted == null || encrypted.length() == 0) {
			logger.error("초기 관리자: 비밀번호를 암호화하지 못해 계정을 만들지 않았습니다");
			return;
		}

		final JdbcTemplate tx = jdbc;
		new TransactionTemplate(transactionManager).execute(new TransactionCallbackWithoutResult() {
			@Override
			protected void doInTransactionWithoutResult(TransactionStatus status) {
				tx.update("INSERT INTO we_user (WE_USER_IDX, WE_USER_ID, WE_USER_NAME, WE_USER_NICK, WE_USER_KEY, WE_USER_PWD,"
						+ " WE_USER_AUTH_YN, WE_USER_JOIN_DATE, WE_USER_AUTH_DATE) VALUES (?, ?, ?, ?, ?, ?, 'Y', NOW(), NOW())",
						new Object[] { ADMIN_USER_IDX, adminId, "어드민", "ADMIN", passKey, encrypted });
				tx.update("INSERT INTO we_profile (WE_USER_IDX, WE_USER_EMAIL, WE_AWAY_YN, WE_GRADE, WE_TECH_YN, WE_POINT,"
						+ " WE_VISIT_DATE, WE_INS_DATE, WE_NOTI_CHECKED) VALUES (?, ?, 'N', ?, 'Y', 1, NOW(), NOW(), 'Y')",
						new Object[] { ADMIN_USER_IDX, adminId, ADMIN_GRADE });
			}
		});

		// 이 프로젝트의 slf4j는 인자 3개 이상을 Object[]로 받는다
		logger.warn("초기 관리자: 관리자 계정 {}을(를) 만들었습니다. 로그인한 뒤 비밀번호를 바꾸고 {}·{} 환경 변수를 지우세요",
				new Object[] { adminId, ENV_ADMIN_ID, ENV_ADMIN_PASSWORD });
	}

	/** 환경 변수, 없으면 시스템 속성. 비어 있으면 null. 값은 그대로 돌려준다(비밀번호의 공백을 바꾸지 않음) */
	static String setting(String envName, String propName) {
		String value = System.getenv(envName);
		if (value == null || value.trim().length() == 0) {
			value = System.getProperty(propName);
		}
		if (value == null || value.trim().length() == 0) {
			return null;
		}
		return value;
	}
}
