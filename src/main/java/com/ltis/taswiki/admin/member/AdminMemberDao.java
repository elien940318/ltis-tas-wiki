package com.ltis.taswiki.admin.member;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 관리자 회원·그룹 관리(AdminMember.xml, 45-admin-member-screens) */
@Repository("adminMemberDao")
public class AdminMemberDao extends AutowiredSqlSessionDaoSupport {

	public List<Map<String, Object>> users(Map<String, Object> filter) {
		return getSqlSession().selectList("AdminMember.users", filter);
	}

	public Map<String, Object> user(int userIdx) {
		return getSqlSession().selectOne("AdminMember.user", userIdx);
	}

	public List<Map<String, Object>> userGroups(int userIdx) {
		return getSqlSession().selectList("AdminMember.userGroups", userIdx);
	}

	public int updateProfile(Map<String, Object> profile) {
		return getSqlSession().update("AdminMember.updateProfile", profile);
	}

	public int approve(int userIdx) {
		return getSqlSession().update("AdminMember.approve", userIdx);
	}

	public List<Map<String, Object>> managers() {
		return getSqlSession().selectList("AdminMember.managers");
	}

	/** 승인됐고 탈퇴하지 않은 회원 수(목록의 번호 중) */
	public int activeUserCount(List<Integer> userIdxs) {
		Integer n = getSqlSession().selectOne("AdminMember.activeUserCount", userIdxs);
		return n == null ? 0 : n;
	}

	public List<Map<String, Object>> groups() {
		return getSqlSession().selectList("AdminMember.groups");
	}

	/** 그룹 관리자가 본인인 사용 중 그룹(82, R-083 내 그룹) */
	public List<Map<String, Object>> ownedGroups(int userIdx) {
		return getSqlSession().selectList("AdminMember.ownedGroups", userIdx);
	}

	public Map<String, Object> group(int groupIdx) {
		return getSqlSession().selectOne("AdminMember.group", groupIdx);
	}

	/** 그룹을 만들고 새 번호를 돌려준다 */
	public int insertGroup(Map<String, Object> group) {
		getSqlSession().insert("AdminMember.insertGroup", group);
		return ((Number) group.get("groupIdx")).intValue();
	}

	public int updateGroup(Map<String, Object> group) {
		return getSqlSession().update("AdminMember.updateGroup", group);
	}

	public int deleteGroup(int groupIdx, int adminIdx) {
		return getSqlSession().update("AdminMember.deleteGroup", key(groupIdx, null, adminIdx));
	}

	public List<Map<String, Object>> groupUsers(int groupIdx) {
		return getSqlSession().selectList("AdminMember.groupUsers", groupIdx);
	}

	/** 회원을 그룹에 넣는다. 이미 들어 있으면 false */
	public boolean addGroupUser(int groupIdx, int userIdx, int adminIdx) {
		Map<String, Object> k = key(groupIdx, userIdx, adminIdx);
		Integer active = getSqlSession().selectOne("AdminMember.activeGroupUser", k);
		if (active != null && active > 0) {
			return false;
		}
		if (getSqlSession().update("AdminMember.reviveGroupUser", k) == 0) {
			getSqlSession().insert("AdminMember.insertGroupUser", k);
		}
		return true;
	}

	/** userIdxs가 null이면 그룹 회원 모두 */
	public int removeGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx) {
		Map<String, Object> k = key(groupIdx, null, adminIdx);
		k.put("userIdxs", userIdxs);
		return getSqlSession().update("AdminMember.removeGroupUsers", k);
	}

	private static Map<String, Object> key(int groupIdx, Integer userIdx, int adminIdx) {
		Map<String, Object> k = new HashMap<String, Object>();
		k.put("groupIdx", groupIdx);
		k.put("userIdx", userIdx);
		k.put("adminIdx", adminIdx);
		return k;
	}
}
