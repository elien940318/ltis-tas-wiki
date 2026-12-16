package com.ltis.taswiki.admin.member.svc.impl;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.admin.member.biz.AdminMemberBIZ;
import com.ltis.taswiki.admin.member.svc.AdminMemberSVC;

/**
 * 관리자 회원·그룹 관리 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 AdminMemberBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class AdminMemberSVCImpl implements AdminMemberSVC {

	@Autowired
	private AdminMemberBIZ adminMemberBIZ;

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> users(String q, Integer grade, Integer groupIdx, String status) {
		return adminMemberBIZ.users(q, grade, groupIdx, status);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> user(int userIdx) {
		return adminMemberBIZ.user(userIdx);
	}

	@Override
	public void updateProfile(int userIdx, Integer grade, String techYn, Integer point, int adminIdx) {
		adminMemberBIZ.updateProfile(userIdx, grade, techYn, point, adminIdx);
	}

	@Override
	public void approve(int userIdx, int adminIdx) {
		adminMemberBIZ.approve(userIdx, adminIdx);
	}

	@Override
	public String resetPassword(int userIdx, int adminIdx) throws Throwable {
		return adminMemberBIZ.resetPassword(userIdx, adminIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> groups() {
		return adminMemberBIZ.groups();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> managers() {
		return adminMemberBIZ.managers();
	}

	@Override
	public int createGroup(String name, String type, String info, Integer ownerIdx, int adminIdx) {
		return adminMemberBIZ.createGroup(name, type, info, ownerIdx, adminIdx);
	}

	@Override
	public void updateGroup(int groupIdx, String name, String type, String info, Integer ownerIdx, int adminIdx) {
		adminMemberBIZ.updateGroup(groupIdx, name, type, info, ownerIdx, adminIdx);
	}

	@Override
	public void deleteGroup(int groupIdx, int adminIdx) {
		adminMemberBIZ.deleteGroup(groupIdx, adminIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> groupUsers(int groupIdx) {
		return adminMemberBIZ.groupUsers(groupIdx);
	}

	@Override
	public int addGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx) {
		return adminMemberBIZ.addGroupUsers(groupIdx, userIdxs, adminIdx);
	}

	@Override
	public int removeGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx) {
		return adminMemberBIZ.removeGroupUsers(groupIdx, userIdxs, adminIdx);
	}
}
