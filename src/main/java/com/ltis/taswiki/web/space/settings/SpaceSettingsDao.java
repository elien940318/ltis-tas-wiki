package com.ltis.taswiki.web.space.settings;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 공간 관리 쿼리(SpaceSettings.xml, 36-space-manage-screens) */
@Repository("spaceSettingsDao")
public class SpaceSettingsDao extends AutowiredSqlSessionDaoSupport {

	public boolean nameTaken(String name, int excludeIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("name", name);
		p.put("excludeIdx", excludeIdx);
		Integer n = getSqlSession().selectOne("SpaceSettings.nameTaken", p);
		return n != null && n > 0;
	}

	/** 새 공간 번호 */
	public int insertSpace(SpaceForm form, int userIdx) {
		Map<String, Object> p = spaceParams(form, userIdx);
		getSqlSession().insert("SpaceSettings.insertSpace", p);
		return ((Number) p.get("spaceIdx")).intValue();
	}

	public void updateSpace(int spaceIdx, SpaceForm form, int userIdx) {
		Map<String, Object> p = spaceParams(form, userIdx);
		p.put("spaceIdx", spaceIdx);
		getSqlSession().update("SpaceSettings.updateSpace", p);
	}

	/** kind: view | edit. 권한 행을 받은 목록으로 바꾼다 */
	public void replaceRows(int spaceIdx, String kind, List<Integer> groups, List<Integer> users) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("kind", kind);
		getSqlSession().delete("SpaceSettings.deleteGroupRows", p);
		getSqlSession().delete("SpaceSettings.deleteUserRows", p);
		for (Integer g : groups) {
			p.put("targetIdx", g);
			getSqlSession().insert("SpaceSettings.insertGroupRow", p);
		}
		for (Integer u : users) {
			p.put("targetIdx", u);
			getSqlSession().insert("SpaceSettings.insertUserRow", p);
		}
	}

	public void grantViewIfAbsent(int spaceIdx, int userIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("userIdx", userIdx);
		getSqlSession().insert("SpaceSettings.grantViewIfAbsent", p);
	}

	public List<Integer> existingGroups(List<Integer> ids) {
		return existing("SpaceSettings.existingGroups", ids);
	}

	public List<Integer> existingUsers(List<Integer> ids) {
		return existing("SpaceSettings.existingUsers", ids);
	}

	private List<Integer> existing(String statement, List<Integer> ids) {
		if (ids.isEmpty()) {
			return Collections.emptyList();
		}
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("ids", ids);
		return getSqlSession().selectList(statement, p);
	}

	public Map<String, Object> space(int spaceIdx) {
		return getSqlSession().selectOne("SpaceSettings.space", spaceIdx);
	}

	public List<Map<String, Object>> selectedGroups(int spaceIdx, String kind) {
		return getSqlSession().selectList("SpaceSettings.selectedGroups", kindParams(spaceIdx, kind));
	}

	public List<Map<String, Object>> selectedUsers(int spaceIdx, String kind) {
		return getSqlSession().selectList("SpaceSettings.selectedUsers", kindParams(spaceIdx, kind));
	}

	public List<Map<String, Object>> groups() {
		return getSqlSession().selectList("SpaceSettings.groups");
	}

	public List<Map<String, Object>> users(String pattern, int limit) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("pattern", pattern);
		p.put("limit", limit);
		return getSqlSession().selectList("SpaceSettings.users", p);
	}

	public Map<String, Object> imageRow(int spaceIdx) {
		return getSqlSession().selectOne("SpaceSettings.imageRow", spaceIdx);
	}

	/** 이미지 행이 있으면 바꾸고 없으면 넣는다. path·name이 null이면 기본 그림 */
	public void saveImage(int spaceIdx, String path, String name, Integer width, Integer height) {
		Map<String, Object> row = imageRow(spaceIdx);
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("path", path);
		p.put("name", name);
		p.put("width", width);
		p.put("height", height);
		if (row == null) {
			getSqlSession().insert("SpaceSettings.insertImage", p);
		} else {
			p.put("imageIdx", row.get("imageIdx"));
			getSqlSession().update("SpaceSettings.updateImage", p);
		}
	}

	public List<Map<String, Object>> pendingRequests(int spaceIdx) {
		return getSqlSession().selectList("SpaceSettings.pendingRequests", spaceIdx);
	}

	public List<Map<String, Object>> invites(int spaceIdx) {
		return getSqlSession().selectList("SpaceSettings.invites", spaceIdx);
	}

	public Map<String, Object> join(int joinIdx) {
		return getSqlSession().selectOne("SpaceSettings.join", joinIdx);
	}

	public void setJoinStatus(int joinIdx, String status) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("joinIdx", joinIdx);
		p.put("status", status);
		getSqlSession().update("SpaceSettings.setJoinStatus", p);
	}

	public void insertInvite(int spaceIdx, int userIdx, int inviterIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("userIdx", userIdx);
		p.put("inviterIdx", inviterIdx);
		getSqlSession().insert("SpaceSettings.insertInvite", p);
	}

	private static Map<String, Object> spaceParams(SpaceForm form, int userIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("name", form.getName());
		p.put("description", form.getDescription());
		p.put("viewPrivacy", form.getViewPrivacy());
		p.put("editPrivacy", form.getEditPrivacy());
		p.put("exposed", form.exposedFlag());
		p.put("userIdx", userIdx);
		return p;
	}

	private static Map<String, Object> kindParams(int spaceIdx, String kind) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("kind", kind);
		return p;
	}
}
