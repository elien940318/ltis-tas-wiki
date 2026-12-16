package com.ltis.taswiki.admin.member.biz;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.common.biz.dao.WeGroupInfoDEM;
import com.ltis.taswiki.web.common.biz.dao.WeGroupUserDEM;
import com.ltis.taswiki.web.common.biz.dao.WeProfileDEM;
import com.ltis.taswiki.web.common.biz.dao.WeUserDEM;
import com.ltis.taswiki.web.login.biz.LoginBIZ;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.admin.member.biz.dao.AdminMemberDQM;
import com.ltis.taswiki.admin.member.svc.AdminMemberSVC;
import com.ltis.taswiki.admin.member.svc.impl.AdminMemberSVCImpl;

/**
 * 관리자 회원·그룹 관리 (45-admin-member-screens, R-019 9-4). 호출 전에 컨트롤러가 관리자(등급 9)인지 확인한다.
 * 그룹 회원 목록·넣기·빼기는 MyGroupBIZ가 그룹 관리자 본인인지 확인한 뒤에도 부른다(82, R-083).
 * 옛 AdminUserService·AdminGroupService를 대신한다. 처리한 관리자 번호(adminIdx)는 컨트롤러가 로그인 세션에서 넘긴다.
 * R-091 90에서 옛 {@code AdminMemberService}의 이름을 바꿨다. 트랜잭션은 {@code AdminMemberSVCImpl}(컨트롤러 → AdminMemberSVC → AdminMemberSVCImpl → 이 클래스).
 */
@Component
public class AdminMemberBIZ {

	/** 회원 등급: 일반사용자·그룹관리자·사이트운영자·시스템어드민 */
	public static final Set<Integer> GRADES = new HashSet<Integer>(Arrays.asList(1, 3, 8, 9));
	public static final Set<String> STATUSES = new HashSet<String>(Arrays.asList("all", "pending", "away"));
	/** 그룹 형태: 0 조직, 1 사용자 생성 그룹 */
	public static final Set<String> GROUP_TYPES = new HashSet<String>(Arrays.asList("0", "1"));
	public static final int GROUP_NAME_MAX = 50;
	public static final int GROUP_INFO_MAX = 400;
	public static final int POINT_MAX = 9999999;
	public static final int ADD_MAX = 100;

	private static final Logger logger = LoggerFactory.getLogger(AdminMemberBIZ.class);

	@Autowired
	private AdminMemberDQM adminMemberDQM;

	@Autowired
	private WeUserDEM weUserDEM;

	@Autowired
	private WeProfileDEM weProfileDEM;

	@Autowired
	private WeGroupInfoDEM weGroupInfoDEM;

	@Autowired
	private WeGroupUserDEM weGroupUserDEM;

	@Resource(name = "passwordService")
	private PasswordService passwordService;

	@Autowired
	private LoginBIZ loginBIZ;

	// ---- 회원 ----

	public List<Map<String, Object>> users(String q, Integer grade, Integer groupIdx, String status) {
		String s = status == null || status.trim().isEmpty() ? "all" : status.trim();
		if (!STATUSES.contains(s)) {
			throw ApiException.badRequest("모르는 상태입니다.");
		}
		if (grade != null && !GRADES.contains(grade)) {
			throw ApiException.badRequest("모르는 등급입니다.");
		}
		Map<String, Object> f = new HashMap<String, Object>();
		f.put("q", blankToNull(q));
		f.put("grade", grade);
		f.put("groupIdx", groupIdx);
		f.put("status", s);
		return adminMemberDQM.users(f);
	}

	/** 회원 상세: 목록 칸 + 이메일 + 가입 그룹 */
	public Map<String, Object> user(int userIdx) {
		Map<String, Object> user = requireUser(userIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>(user);
		data.put("groups", adminMemberDQM.userGroups(userIdx));
		return data;
	}

	public void updateProfile(int userIdx, Integer grade, String techYn, Integer point, int adminIdx) {
		if (grade == null || !GRADES.contains(grade)) {
			throw ApiException.badRequest("등급은 1·3·8·9 중 하나입니다.");
		}
		if (!"Y".equals(techYn) && !"N".equals(techYn)) {
			throw ApiException.badRequest("전문사용자 여부는 Y 또는 N입니다.");
		}
		if (point == null || point < 0 || point > POINT_MAX) {
			throw ApiException.badRequest("포인트는 0 이상 " + POINT_MAX + " 이하입니다.");
		}
		Map<String, Object> user = requireUser(userIdx);
		if (isAway(user)) {
			throw ApiException.badRequest("탈퇴한 회원입니다.");
		}
		if (userIdx == adminIdx && !grade.equals(toInt(user.get("grade")))) {
			throw ApiException.badRequest("자기 등급은 바꿀 수 없습니다.");
		}
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("userIdx", userIdx);
		p.put("grade", grade);
		p.put("techYn", techYn);
		p.put("point", point);
		weProfileDEM.updateProfile(p);
	}

	/** 승인 대기 회원을 승인하고 기본 그룹(1번)에 넣는다 (R-033, R-038) */
	public void approve(int userIdx, int adminIdx) {
		Map<String, Object> user = requireUser(userIdx);
		if (isAway(user) || !"N".equals(user.get("authYn"))) {
			throw ApiException.badRequest("승인 대기 회원이 아닙니다.");
		}
		if (weUserDEM.approve(userIdx) == 1) {
			addGroupUser(DEFAULT_GROUP, userIdx, adminIdx);
		}
	}

	/**
	 * 비밀번호 초기화: 임시 비밀번호를 돌려주고 다음 로그인 때 바꾸게 한다 (R-034, R-018).
	 * 임시 비밀번호는 저장·로그하지 않는다. 로그는 대상·처리자 번호만.
	 */
	public String resetPassword(int userIdx, int adminIdx) throws Throwable {
		Map<String, Object> user = requireUser(userIdx);
		if (isAway(user) || !"Y".equals(user.get("authYn"))) {
			throw ApiException.badRequest("승인된 회원만 초기화할 수 있습니다.");
		}
		String temporary = passwordService.generateTemporaryPassword();
		if (loginBIZ.updatePassword(userIdx, passwordService.encode(temporary), "Y") != 1) {
			throw ApiException.notFound("회원이 없습니다.");
		}
		logger.info("관리자 비밀번호 초기화: 대상 회원 {}, 처리자 {}", userIdx, adminIdx);
		return temporary;
	}

	// ---- 그룹 ----

	/** 기본 그룹(V1 기준 데이터, 승인한 회원을 넣는다) */
	public static final int DEFAULT_GROUP = 1;

	public List<Map<String, Object>> groups() {
		return adminMemberDQM.groups();
	}

	public List<Map<String, Object>> managers() {
		return adminMemberDQM.managers();
	}

	public int createGroup(String name, String type, String info, Integer ownerIdx, int adminIdx) {
		Map<String, Object> g = groupValues(name, type, info, ownerIdx, adminIdx);
		weGroupInfoDEM.insertGroup(g);
		int groupIdx = ((Number) g.get("groupIdx")).intValue();
		addGroupUser(groupIdx, ownerIdx, adminIdx);
		return groupIdx;
	}

	public void updateGroup(int groupIdx, String name, String type, String info, Integer ownerIdx, int adminIdx) {
		requireGroup(groupIdx);
		Map<String, Object> g = groupValues(name, type, info, ownerIdx, adminIdx);
		g.put("groupIdx", groupIdx);
		weGroupInfoDEM.updateGroup(g);
		addGroupUser(groupIdx, ownerIdx, adminIdx);
	}

	/** 그룹과 그룹 회원을 사용 안 함으로. 기본 그룹은 지울 수 없다 */
	public void deleteGroup(int groupIdx, int adminIdx) {
		Map<String, Object> group = requireGroup(groupIdx);
		if (isRequired(group)) {
			throw ApiException.badRequest("기본 그룹은 지울 수 없습니다.");
		}
		weGroupUserDEM.removeGroupUsers(groupIdx, null, adminIdx);
		weGroupInfoDEM.deleteGroup(groupIdx, adminIdx);
	}

	public List<Map<String, Object>> groupUsers(int groupIdx) {
		requireGroup(groupIdx);
		return adminMemberDQM.groupUsers(groupIdx);
	}

	/** 회원을 그룹에 넣는다. 돌려주는 값: 새로 넣은 회원 수(이미 있던 회원은 그대로) */
	public int addGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx) {
		requireGroup(groupIdx);
		List<Integer> ids = distinct(userIdxs);
		if (ids.size() > ADD_MAX) {
			throw ApiException.badRequest("한 번에 " + ADD_MAX + "명까지 넣을 수 있습니다.");
		}
		if (adminMemberDQM.activeUserCount(ids) != ids.size()) {
			throw ApiException.badRequest("승인된 회원만 넣을 수 있습니다.");
		}
		int added = 0;
		for (Integer userIdx : ids) {
			if (addGroupUser(groupIdx, userIdx, adminIdx)) {
				added++;
			}
		}
		return added;
	}

	public int removeGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx) {
		requireGroup(groupIdx);
		return weGroupUserDEM.removeGroupUsers(groupIdx, distinct(userIdxs), adminIdx);
	}

	// ---- 보조 ----

	/** 회원을 그룹에 넣는다. 이미 들어 있으면 false, 지운 행이 있으면 되살린다 (89: 옛 AdminMemberDao에서 옮김) */
	private boolean addGroupUser(int groupIdx, int userIdx, int adminIdx) {
		if (adminMemberDQM.activeGroupUser(groupIdx, userIdx) > 0) {
			return false;
		}
		if (weGroupUserDEM.reviveGroupUser(groupIdx, userIdx, adminIdx) == 0) {
			weGroupUserDEM.insertGroupUser(groupIdx, userIdx, adminIdx);
		}
		return true;
	}

	private Map<String, Object> groupValues(String name, String type, String info, Integer ownerIdx, int adminIdx) {
		String n = name == null ? "" : name.trim();
		if (n.isEmpty() || n.length() > GROUP_NAME_MAX) {
			throw ApiException.badRequest("그룹 이름은 1~" + GROUP_NAME_MAX + "자입니다.");
		}
		if (type == null || !GROUP_TYPES.contains(type)) {
			throw ApiException.badRequest("그룹 형태는 0(조직) 또는 1(사용자 생성 그룹)입니다.");
		}
		String i = info == null ? "" : info.trim();
		if (i.length() > GROUP_INFO_MAX) {
			throw ApiException.badRequest("그룹 설명은 " + GROUP_INFO_MAX + "자까지입니다.");
		}
		if (ownerIdx == null || !isManager(ownerIdx)) {
			throw ApiException.badRequest("그룹 관리자는 등급 3 이상의 승인된 회원이어야 합니다.");
		}
		Map<String, Object> g = new HashMap<String, Object>();
		g.put("name", n);
		g.put("type", type);
		g.put("info", i);
		g.put("ownerIdx", ownerIdx);
		g.put("adminIdx", adminIdx);
		return g;
	}

	private boolean isManager(int userIdx) {
		for (Map<String, Object> m : adminMemberDQM.managers()) {
			if (Integer.valueOf(userIdx).equals(toInt(m.get("userIdx")))) {
				return true;
			}
		}
		return false;
	}

	private Map<String, Object> requireUser(int userIdx) {
		Map<String, Object> user = adminMemberDQM.user(userIdx);
		if (user == null) {
			throw ApiException.notFound("회원이 없습니다.");
		}
		return user;
	}

	private Map<String, Object> requireGroup(int groupIdx) {
		Map<String, Object> group = adminMemberDQM.group(groupIdx);
		if (group == null) {
			throw ApiException.notFound("그룹이 없습니다.");
		}
		return group;
	}

	private static boolean isAway(Map<String, Object> user) {
		return "Y".equals(user.get("away"));
	}

	private static boolean isRequired(Map<String, Object> group) {
		Integer r = toInt(group.get("required"));
		return r != null && r == 1;
	}

	private static List<Integer> distinct(List<Integer> userIdxs) {
		if (userIdxs == null) {
			throw ApiException.badRequest("회원을 고르세요.");
		}
		Set<Integer> set = new LinkedHashSet<Integer>();
		for (Integer i : userIdxs) {
			if (i != null) {
				set.add(i);
			}
		}
		if (set.isEmpty()) {
			throw ApiException.badRequest("회원을 고르세요.");
		}
		return new ArrayList<Integer>(set);
	}

	static Integer toInt(Object v) {
		return v instanceof Number ? Integer.valueOf(((Number) v).intValue()) : null;
	}

	private static String blankToNull(String s) {
		return s == null || s.trim().isEmpty() ? null : s.trim();
	}
}
