package com.ltis.taswiki.admin.system.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.FilterChain;

import org.junit.After;
import org.junit.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.system.security.IPRestrictFilter;
import com.ltis.taswiki.MapperFakes;
import com.ltis.taswiki.web.common.biz.dao.WeAccessDEM;
import com.ltis.taswiki.web.wiki.common.service.RestrictIpService;
import com.ltis.taswiki.admin.system.biz.dao.AdminSystemDQM;

/** 접근 제어: IP 형식·중복·자기 주소, 메모리 목록, 필터는 접속 주소만 본다 (46-admin-system-screens) */
public class AccessControlBIZTest {

	/** WE_ACCESS 대신 메모리. activeIps를 부른 횟수를 센다 */
	static class FakeDao {
		final Map<Integer, String[]> rows = new HashMap<Integer, String[]>(); // 번호 → {ip, 사용}
		int loads;
		int next = 1;

		public List<String> activeIps() {
			loads++;
			List<String> ips = new ArrayList<String>();
			for (String[] r : rows.values()) {
				if ("Y".equals(r[1])) {
					ips.add(r[0]);
				}
			}
			return ips;
		}

		public List<Map<String, Object>> accessList() {
			return new ArrayList<Map<String, Object>>();
		}

		public Map<String, Object> accessByIp(String ip) {
			for (Map.Entry<Integer, String[]> e : rows.entrySet()) {
				if (e.getValue()[0].equals(ip)) {
					return access(e.getKey());
				}
			}
			return null;
		}

		public Map<String, Object> access(int accessIdx) {
			String[] r = rows.get(accessIdx);
			if (r == null) {
				return null;
			}
			Map<String, Object> m = new HashMap<String, Object>();
			m.put("accessIdx", accessIdx);
			m.put("ip", r[0]);
			m.put("useYn", r[1]);
			return m;
		}

		public int insertAccess(String ip, int adminIdx) {
			rows.put(next++, new String[] { ip, "Y" });
			return 1;
		}

		public int setAccessUse(int accessIdx, String useYn, int adminIdx) {
			rows.get(accessIdx)[1] = useYn;
			return 1;
		}
	}

	private final FakeDao dao = new FakeDao();
	private final RestrictIpService restrict = new RestrictIpService();

	private AccessControlBIZ service() throws Exception {
		set(RestrictIpService.class, restrict, "adminSystemDQM", MapperFakes.of(AdminSystemDQM.class, dao));
		AccessControlBIZ s = new AccessControlBIZ();
		set(AccessControlBIZ.class, s, "adminSystemDQM", MapperFakes.of(AdminSystemDQM.class, dao));
		set(AccessControlBIZ.class, s, "weAccessDEM", MapperFakes.of(WeAccessDEM.class, dao));
		set(AccessControlBIZ.class, s, "restrictIpService", restrict);
		return s;
	}

	private static void set(Class<?> type, Object target, String name, Object value) throws Exception {
		Field f = type.getDeclaredField(name);
		f.setAccessible(true);
		f.set(target, value);
	}

	interface Call {
		void run() throws Throwable;
	}

	private static void assertStatus(int status, Call r) throws Throwable {
		try {
			r.run();
			fail(status + "이어야 한다");
		} catch (ApiException e) {
			assertEquals(status, e.getStatus());
		}
	}

	@After
	public void clear() {
		SecurityContextHolder.clearContext();
	}

	@Test
	public void IP_형식과_표준_문자열() {
		assertEquals("10.0.0.5", RestrictIpService.normalize("10.0.0.5"));
		assertEquals("0:0:0:0:0:0:0:1", RestrictIpService.normalize("::1"));
		assertEquals("0:0:0:0:0:0:0:1", RestrictIpService.normalize("0:0:0:0:0:0:0:1"));
		assertNull(RestrictIpService.normalize("example.invalid")); // 이름 조회 안 함
		assertNull(RestrictIpService.normalize("10.0.0.256"));
		assertNull(RestrictIpService.normalize("10.0.0.5, 10.0.0.6"));
		assertNull(RestrictIpService.normalize(""));
		assertNull(RestrictIpService.normalize(null));
	}

	@Test
	public void 더하기_지우기_검사와_메모리_목록() throws Throwable {
		AccessControlBIZ s = service();
		assertStatus(400, () -> s.add("not-an-ip", "10.0.0.1", 1));
		assertStatus(400, () -> s.add(null, "10.0.0.1", 1));
		assertStatus(400, () -> s.add("10.0.0.1", "10.0.0.1", 1)); // 자기 주소
		assertStatus(400, () -> s.add("::1", "0:0:0:0:0:0:0:1", 1)); // 표기가 달라도 자기 주소
		assertFalse(restrict.isBlocked("10.0.0.5"));
		assertEquals(1, dao.loads);
		assertFalse(restrict.isBlocked("10.0.0.6"));
		assertEquals("목록은 메모리에 둔다", 1, dao.loads);

		s.add(" 10.0.0.5 ", "10.0.0.1", 1);
		assertEquals("10.0.0.5", dao.rows.get(1)[0]);
		assertTrue("바꾸면 다시 읽는다", restrict.isBlocked("10.0.0.5"));
		assertEquals(2, dao.loads);
		assertStatus(409, () -> s.add("10.0.0.5", "10.0.0.1", 1));

		s.remove(1, 1);
		assertEquals("N", dao.rows.get(1)[1]);
		assertFalse(restrict.isBlocked("10.0.0.5"));
		assertStatus(404, () -> s.remove(1, 1));
		assertStatus(404, () -> s.remove(99, 1));

		s.add("10.0.0.5", "10.0.0.1", 1); // 지웠던 주소는 다시 사용으로(행을 새로 만들지 않음)
		assertEquals(1, dao.rows.size());
		assertTrue(restrict.isBlocked("10.0.0.5"));
		assertEquals("10.0.0.1", s.list("10.0.0.1").get("currentIp"));
	}

	@Test
	public void 필터는_접속_주소만_본다() throws Throwable {
		service();
		dao.rows.put(1, new String[] { "10.0.0.5", "Y" });
		IPRestrictFilter filter = new IPRestrictFilter();
		filter.setTargetRole("ROLE_USER");
		filter.setRestrictIpService(restrict);
		SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("u", "p", "ROLE_USER"));

		// 막은 주소에서 X-Forwarded-For를 바꿔 보내도 막힌다
		MockHttpServletRequest blocked = new MockHttpServletRequest("GET", "/app/dashboard");
		blocked.setRemoteAddr("10.0.0.5");
		blocked.addHeader("X-Forwarded-For", "192.0.2.1");
		try {
			filter.doFilter(blocked, new MockHttpServletResponse(), new MockFilterChain());
			fail("막혀야 한다");
		} catch (AccessDeniedException e) {
			assertTrue(e.getMessage().contains("허용되지 않는"));
		}

		// 다른 주소에서 막은 주소를 X-Forwarded-For로 보내도 막지 않는다(헤더는 보지 않음)
		MockHttpServletRequest other = new MockHttpServletRequest("GET", "/app/dashboard");
		other.setRemoteAddr("10.0.0.9");
		other.addHeader("X-Forwarded-For", "10.0.0.5");
		FilterChain chain = new MockFilterChain();
		filter.doFilter(other, new MockHttpServletResponse(), chain);
		assertEquals(other, ((MockFilterChain) chain).getRequest());

		// 비로그인(역할 없음)은 IP를 보지 않는다
		SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("anon", "p", "ROLE_ANONYMOUS"));
		MockHttpServletRequest guest = new MockHttpServletRequest("GET", "/app/login");
		guest.setRemoteAddr("10.0.0.5");
		MockFilterChain guestChain = new MockFilterChain();
		filter.doFilter(guest, new MockHttpServletResponse(), guestChain);
		assertEquals(guest, guestChain.getRequest());
	}
}
