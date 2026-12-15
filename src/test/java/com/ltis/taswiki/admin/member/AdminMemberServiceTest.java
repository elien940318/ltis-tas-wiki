package com.ltis.taswiki.admin.member;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

import com.ltis.taswiki.MapperFakes;
import com.ltis.taswiki.admin.GroupController;
import com.ltis.taswiki.web.domain.WeGroupInfoDEM;
import com.ltis.taswiki.web.domain.WeGroupUserDEM;
import com.ltis.taswiki.web.domain.WeProfileDEM;
import com.ltis.taswiki.web.domain.WeUserDEM;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.login.service.LoginService;
import com.ltis.taswiki.web.login.service.PasswordService;

/** 관리자 회원·그룹 입력 검사·상태 검사·그룹 회원 넣기·옛 주소 (45-admin-member-screens) */
public class AdminMemberServiceTest {

	/** DB 대신 회원·그룹을 메모리에 둔다 */
	static class FakeDao {
		final Map<Integer, Map<String, Object>> users = new HashMap<Integer, Map<String, Object>>();
		final Map<Integer, Map<String, Object>> groups = new HashMap<Integer, Map<String, Object>>();
		final Set<String> members = new HashSet<String>();
		Map<String, Object> lastFilter;
		Map<String, Object> savedProfile;
		Map<String, Object> savedGroup;
		Integer approved;
		Integer deletedGroup;
		List<Integer> removed;
		int nextGroup = 10;

		void user(int idx, int grade, String authYn, String away) {
			Map<String, Object> u = new HashMap<String, Object>();
			u.put("userIdx", idx);
			u.put("grade", grade);
			u.put("authYn", authYn);
			u.put("away", away);
			users.put(idx, u);
		}

		void group(int idx, boolean required) {
			Map<String, Object> g = new HashMap<String, Object>();
			g.put("groupIdx", idx);
			g.put("required", required ? 1L : 0L); // MySQL CASE 결과는 Long
			groups.put(idx, g);
		}

		public List<Map<String, Object>> users(Map<String, Object> filter) {
			lastFilter = filter;
			return new ArrayList<Map<String, Object>>();
		}

		public Map<String, Object> user(int userIdx) {
			return users.get(userIdx);
		}

		public List<Map<String, Object>> userGroups(int userIdx) {
			return new ArrayList<Map<String, Object>>();
		}

		public int updateProfile(Map<String, Object> profile) {
			savedProfile = profile;
			return 1;
		}

		public int approve(int userIdx) {
			approved = userIdx;
			return 1;
		}

		public List<Map<String, Object>> managers() {
			List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
			for (Map<String, Object> u : users.values()) {
				if ((Integer) u.get("grade") >= 3 && "Y".equals(u.get("authYn")) && "N".equals(u.get("away"))) {
					list.add(Collections.<String, Object>singletonMap("userIdx", u.get("userIdx")));
				}
			}
			return list;
		}

		public int activeUserCount(List<Integer> userIdxs) {
			int n = 0;
			for (Integer i : userIdxs) {
				Map<String, Object> u = users.get(i);
				if (u != null && "Y".equals(u.get("authYn")) && "N".equals(u.get("away"))) {
					n++;
				}
			}
			return n;
		}

		public Map<String, Object> group(int groupIdx) {
			return groups.get(groupIdx);
		}

		public int insertGroup(Map<String, Object> group) {
			savedGroup = group;
			group(nextGroup, false);
			group.put("groupIdx", nextGroup); // 생성 키(useGeneratedKeys)
			return 1;
		}

		public int updateGroup(Map<String, Object> group) {
			savedGroup = group;
			return 1;
		}

		public int deleteGroup(int groupIdx, int adminIdx) {
			deletedGroup = groupIdx;
			return 1;
		}

		public int activeGroupUser(int groupIdx, int userIdx) {
			return members.contains(groupIdx + ":" + userIdx) ? 1 : 0;
		}

		public int reviveGroupUser(int groupIdx, int userIdx, int adminIdx) {
			return 0;
		}

		public int insertGroupUser(int groupIdx, int userIdx, int adminIdx) {
			members.add(groupIdx + ":" + userIdx);
			return 1;
		}

		public int removeGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx) {
			removed = userIdxs;
			return 1;
		}
	}

	private final FakeDao dao = new FakeDao();
	private final List<String> passwordUpdates = new ArrayList<String>();

	private AdminMemberService service() throws Exception {
		AdminMemberService s = new AdminMemberService();
		set(s, "adminMemberDQM", MapperFakes.of(AdminMemberDQM.class, dao));
		set(s, "weUserDEM", MapperFakes.of(WeUserDEM.class, dao));
		set(s, "weProfileDEM", MapperFakes.of(WeProfileDEM.class, dao));
		set(s, "weGroupInfoDEM", MapperFakes.of(WeGroupInfoDEM.class, dao));
		set(s, "weGroupUserDEM", MapperFakes.of(WeGroupUserDEM.class, dao));
		set(s, "passwordService", new PasswordService(PasswordEncoderFactories.createDelegatingPasswordEncoder()));
		LoginService login = (LoginService) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] { LoginService.class },
				(proxy, method, args) -> {
					if ("updatePassword".equals(method.getName())) {
						passwordUpdates.add(args[0] + ":" + args[2] + ":" + String.valueOf(args[1]).startsWith("{bcrypt}"));
						return 1;
					}
					throw new UnsupportedOperationException(method.getName());
				});
		set(s, "loginService", login);
		dao.user(9, 9, "Y", "N"); // 관리자
		dao.user(2, 1, "Y", "N"); // 일반 회원
		dao.user(3, 3, "Y", "N"); // 그룹 관리자 등급
		dao.user(4, 1, "N", "N"); // 승인 대기
		dao.user(5, 3, "Y", "Y"); // 탈퇴
		dao.group(1, true);
		dao.group(2, false);
		return s;
	}

	private static void set(Object target, String name, Object value) throws Exception {
		Field f = AdminMemberService.class.getDeclaredField(name);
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

	@Test
	public void 회원_목록_조건() throws Throwable {
		AdminMemberService s = service();
		s.users("  ", null, null, null);
		assertNull(dao.lastFilter.get("q"));
		assertEquals("all", dao.lastFilter.get("status"));
		s.users(" kim ", 3, 2, "pending");
		assertEquals("kim", dao.lastFilter.get("q"));
		assertEquals("pending", dao.lastFilter.get("status"));
		assertStatus(400, () -> s.users(null, null, null, "deleted"));
		assertStatus(400, () -> s.users(null, 5, null, null));
		assertStatus(404, () -> s.user(999));
	}

	@Test
	public void 등급_포인트_수정_검사() throws Throwable {
		AdminMemberService s = service();
		assertStatus(400, () -> s.updateProfile(2, 2, "N", 0, 9)); // 없는 등급
		assertStatus(400, () -> s.updateProfile(2, null, "N", 0, 9));
		assertStatus(400, () -> s.updateProfile(2, 3, "X", 0, 9));
		assertStatus(400, () -> s.updateProfile(2, 3, "N", -1, 9));
		assertStatus(400, () -> s.updateProfile(2, 3, "N", null, 9));
		assertStatus(404, () -> s.updateProfile(999, 3, "N", 0, 9));
		assertStatus(400, () -> s.updateProfile(5, 3, "N", 0, 9)); // 탈퇴 회원
		assertStatus(400, () -> s.updateProfile(9, 1, "N", 0, 9)); // 자기 등급
		assertNull(dao.savedProfile);
		s.updateProfile(9, 9, "Y", 10, 9); // 자기 포인트·전문사용자는 바꿀 수 있다
		s.updateProfile(2, 8, "Y", 100, 9);
		assertEquals(8, dao.savedProfile.get("grade"));
		assertEquals("Y", dao.savedProfile.get("techYn"));
		assertEquals(100, dao.savedProfile.get("point"));
	}

	@Test
	public void 승인과_비밀번호_초기화_상태() throws Throwable {
		AdminMemberService s = service();
		assertStatus(400, () -> s.approve(2, 9)); // 이미 승인
		assertStatus(400, () -> s.approve(5, 9)); // 탈퇴
		assertStatus(404, () -> s.approve(999, 9));
		s.approve(4, 9);
		assertEquals(Integer.valueOf(4), dao.approved);
		assertTrue("승인하면 기본 그룹에 넣는다", dao.members.contains("1:4"));

		assertStatus(400, () -> s.resetPassword(4, 9)); // 승인 대기
		assertStatus(400, () -> s.resetPassword(5, 9)); // 탈퇴
		String temp = s.resetPassword(2, 9);
		assertNotNull(temp);
		assertTrue(temp.length() >= 8);
		assertEquals(Arrays.asList("2:Y:true"), passwordUpdates); // BCrypt 저장, 다음 로그인 때 변경
	}

	@Test
	public void 그룹_값_검사와_기본_그룹() throws Throwable {
		AdminMemberService s = service();
		String name51 = String.join("", Collections.nCopies(51, "가"));
		String info401 = String.join("", Collections.nCopies(401, "가"));
		assertStatus(400, () -> s.createGroup(" ", "0", "", 3, 9));
		assertStatus(400, () -> s.createGroup(name51, "0", "", 3, 9));
		assertStatus(400, () -> s.createGroup("팀", "2", "", 3, 9));
		assertStatus(400, () -> s.createGroup("팀", "0", info401, 3, 9));
		assertStatus(400, () -> s.createGroup("팀", "0", "", 2, 9)); // 등급 1은 관리자가 될 수 없다
		assertStatus(400, () -> s.createGroup("팀", "0", "", 5, 9)); // 탈퇴 회원
		assertStatus(400, () -> s.createGroup("팀", "0", "", null, 9));
		assertNull(dao.savedGroup);

		assertEquals(10, s.createGroup(" 총무팀 ", "0", " 설명 ", 3, 9));
		assertEquals("총무팀", dao.savedGroup.get("name"));
		assertEquals(9, dao.savedGroup.get("adminIdx"));
		assertTrue("만든 그룹의 관리자는 그룹 회원", dao.members.contains("10:3"));

		assertStatus(404, () -> s.updateGroup(999, "팀", "1", "", 3, 9));
		s.updateGroup(2, "팀", "1", "", 9, 9);
		assertTrue("바뀐 관리자도 그룹 회원", dao.members.contains("2:9"));

		assertStatus(400, () -> s.deleteGroup(1, 9)); // 기본 그룹
		assertStatus(404, () -> s.deleteGroup(999, 9));
		assertNull(dao.deletedGroup);
		s.deleteGroup(2, 9);
		assertEquals(Integer.valueOf(2), dao.deletedGroup);
		assertNull("그룹 회원 모두 빼기", dao.removed);
	}

	@Test
	public void 그룹_회원_넣기_빼기() throws Throwable {
		AdminMemberService s = service();
		assertStatus(400, () -> s.addGroupUsers(2, null, 9));
		assertStatus(400, () -> s.addGroupUsers(2, new ArrayList<Integer>(), 9));
		assertStatus(400, () -> s.addGroupUsers(2, Arrays.asList(2, 4), 9)); // 승인 대기
		assertStatus(400, () -> s.addGroupUsers(2, Arrays.asList(2, 999), 9)); // 없는 회원
		assertStatus(404, () -> s.addGroupUsers(999, Arrays.asList(2), 9));
		List<Integer> many = new ArrayList<Integer>();
		for (int i = 0; i < 101; i++) {
			many.add(i + 1000);
		}
		assertStatus(400, () -> s.addGroupUsers(2, many, 9));
		assertEquals(2, s.addGroupUsers(2, Arrays.asList(2, 3, 2), 9)); // 겹친 번호는 한 번
		assertEquals(1, s.addGroupUsers(2, Arrays.asList(2, 9), 9)); // 이미 있는 회원은 그대로
		s.removeGroupUsers(2, Arrays.asList(3, 3, 2), 9);
		assertEquals(Arrays.asList(3, 2), dao.removed);
		assertStatus(404, () -> s.removeGroupUsers(999, Arrays.asList(2), 9));
	}

	@Test
	public void 옛_주소_이동() {
		GroupController c = new GroupController();
		assertEquals("redirect:/app/admin/users", c.userManage());
		assertEquals("redirect:/app/admin/groups", c.groupManage());
	}
}
