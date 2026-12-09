package com.ltis.taswiki.web.login.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** 로그인 화면의 개발용 시험 계정 목록 (R-076): 설정이 없으면 끔, 파일 읽기, 잘못된 파일·항목은 건너뜀 */
public class DevLoginAccountsTest {

	private static File write(String json) throws Exception {
		File f = File.createTempFile("dev-login-accounts", ".json");
		f.deleteOnExit();
		Files.write(f.toPath(), json.getBytes(StandardCharsets.UTF_8));
		return f;
	}

	@Test
	public void 설정이_없으면_끈다() {
		assertFalse(new DevLoginAccounts("").enabled());
		assertFalse(new DevLoginAccounts(null).enabled());
		assertTrue(new DevLoginAccounts("  ").list().isEmpty());
	}

	@Test
	public void 파일의_계정을_읽고_빈_아이디와_문자열이_아닌_값은_건너뛴다() throws Exception {
		File f = write("[{\"userId\":\"admin@taswiki.local\",\"password\":\"taswiki1234\",\"role\":\"관리자\"},"
				+ "{\"userId\":\"\"},{\"password\":\"x\"},{\"userId\":\"t09\",\"password\":1}]");
		DevLoginAccounts accounts = new DevLoginAccounts(f.getAbsolutePath());
		assertTrue(accounts.enabled());
		List<Map<String, String>> list = accounts.list();
		assertEquals(2, list.size());
		assertEquals("admin@taswiki.local", list.get(0).get("userId"));
		assertEquals("taswiki1234", list.get(0).get("password"));
		assertEquals("관리자", list.get(0).get("role"));
		assertEquals("", list.get(1).get("password"));
	}

	@Test
	public void 파일이_없거나_형식이_틀리면_빈_목록() throws Exception {
		assertTrue(new DevLoginAccounts(new File("없는-파일.json").getAbsolutePath()).list().isEmpty());
		assertTrue(new DevLoginAccounts(write("{\"userId\":\"a\"}").getAbsolutePath()).list().isEmpty());
		assertTrue(new DevLoginAccounts(write("not json").getAbsolutePath()).list().isEmpty());
	}
}
