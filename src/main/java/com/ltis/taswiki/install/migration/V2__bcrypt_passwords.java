package com.ltis.taswiki.install.migration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PBEParameterSpec;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.framework.util.Base64Coder;

/**
 * Flyway V2: 비밀번호를 BCrypt로 바꾼다 (R-018, 2026-11-24).
 * <ol>
 * <li>WE_USER_PWD를 VARCHAR(100)으로(BCrypt 저장 값 {bcrypt}… 68자), WE_USER_PWD_RESET_YN(관리자 초기화 뒤 변경 필요, R-034)을 더한다.</li>
 * <li>회원마다 키(WE_USER_KEY)로 옛 암호문(PBEWithMD5AndDES, 고정 salt)을 복호화해 BCrypt로 다시 저장한다. 사용자에게 재설정을 요구하지 않는다.
 * 비밀번호·키가 비었거나(탈퇴 회원) 복호화하지 못한 회원은 비밀번호를 비운다(로그인 불가, 관리자 초기화로 복구). 로그에는 회원 번호만 남긴다.</li>
 * <li>WE_USER_KEY를 지운다.</li>
 * </ol>
 * 옛 방식의 복호화 코드는 이 클래스에만 둔다(전에는 framework.util.SecretKeyPBECipher). 다른 환경의 계정은 옮기지 않는다(사용자가 나중에 처리).
 * 스프링 빈이라 Spring Boot가 Flyway에 넘긴다(클래스 이름이 버전·설명). 이미 적용한 뒤에는 고치지 않는다.
 */
@Component
public class V2__bcrypt_passwords extends BaseJavaMigration {

	private static final Logger logger = LoggerFactory.getLogger(V2__bcrypt_passwords.class);

	private static final byte[] LEGACY_SALT = { (byte) 0x24, (byte) 0x85, (byte) 0x62, (byte) 0x79, (byte) 0xFE, (byte) 0x10,
			(byte) 0xA6, (byte) 0xB2 };
	private static final int LEGACY_ITERATION = 16;
	private static final String LEGACY_ALGORITHM = "PBEWithMD5AndDES";
	private static final String LEGACY_CHARSET = "euc-kr";

	@Override
	public boolean canExecuteInTransaction() {
		// MySQL의 DDL은 트랜잭션에 묶이지 않는다
		return false;
	}

	@Override
	public void migrate(Context context) throws Exception {
		Connection conn = context.getConnection();
		PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

		try (Statement st = conn.createStatement()) {
			st.execute("ALTER TABLE WE_USER MODIFY WE_USER_PWD VARCHAR(100) NOT NULL COMMENT '회원비밀번호 : PasswordEncoder 저장 값({bcrypt}…)'");
			st.execute("ALTER TABLE WE_USER ADD COLUMN WE_USER_PWD_RESET_YN CHAR(1) NOT NULL DEFAULT 'N'"
					+ " COMMENT '비밀번호 변경 필요 : Y면 다음 로그인 때 변경(관리자 초기화)' AFTER WE_USER_PWD");
		}

		List<Object[]> users = new ArrayList<Object[]>();
		try (Statement st = conn.createStatement();
				ResultSet rs = st.executeQuery("SELECT WE_USER_IDX, WE_USER_KEY, WE_USER_PWD FROM WE_USER")) {
			while (rs.next()) {
				users.add(new Object[] { rs.getInt(1), rs.getString(2), rs.getString(3) });
			}
		}

		int converted = 0;
		List<Integer> cleared = new ArrayList<Integer>();
		try (PreparedStatement ps = conn.prepareStatement("UPDATE WE_USER SET WE_USER_PWD = ? WHERE WE_USER_IDX = ?")) {
			for (Object[] u : users) {
				int idx = (Integer) u[0];
				String encoded = convert((String) u[1], (String) u[2], encoder);
				if (encoded == null) {
					cleared.add(idx);
					encoded = "";
				} else {
					converted++;
				}
				ps.setString(1, encoded);
				ps.setInt(2, idx);
				ps.executeUpdate();
			}
		}

		try (Statement st = conn.createStatement()) {
			st.execute("ALTER TABLE WE_USER DROP COLUMN WE_USER_KEY");
		}

		logger.info("V2 비밀번호 BCrypt 변환: 회원 {}명 변환, {}명은 비밀번호를 비움(탈퇴·변환 불가, 회원 번호 {})",
				new Object[] { converted, cleared.size(), cleared });
	}

	/**
	 * 옛 암호문을 복호화해 BCrypt 저장 값으로. 키·암호문이 비었거나 복호화하지 못하면 null.
	 */
	static String convert(String legacyKey, String legacyPassword, PasswordEncoder encoder) {
		String plain = decryptLegacy(legacyPassword, legacyKey);
		return (plain == null || plain.isEmpty()) ? null : encoder.encode(plain);
	}

	/** 옛 방식(PBEWithMD5AndDES, 고정 salt, 반복 16, Base64, euc-kr) 복호화. 실패하면 null */
	static String decryptLegacy(String legacyPassword, String legacyKey) {
		if (legacyPassword == null || legacyPassword.isEmpty() || legacyKey == null || legacyKey.isEmpty()) {
			return null;
		}
		try {
			SecretKey key = SecretKeyFactory.getInstance(LEGACY_ALGORITHM).generateSecret(new PBEKeySpec(legacyKey.toCharArray()));
			Cipher cipher = Cipher.getInstance(LEGACY_ALGORITHM);
			cipher.init(Cipher.DECRYPT_MODE, key, new PBEParameterSpec(LEGACY_SALT, LEGACY_ITERATION));
			return new String(cipher.doFinal(Base64Coder.decode(legacyPassword)), LEGACY_CHARSET);
		} catch (Exception e) {
			return null;
		}
	}
}
