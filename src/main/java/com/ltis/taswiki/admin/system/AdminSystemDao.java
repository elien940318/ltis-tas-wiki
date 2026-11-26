package com.ltis.taswiki.admin.system;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 헤더 메뉴·접근 제어(AdminSystem.xml, 46-admin-system-screens) */
@Repository("adminSystemDao")
public class AdminSystemDao extends AutowiredSqlSessionDaoSupport {

	/** grade가 null이면 모든 헤더 메뉴(관리 화면), 있으면 사용 중이고 접근 레벨이 등급 이하인 것(헤더) */
	public List<Map<String, Object>> menus(Integer grade) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("grade", grade);
		return getSqlSession().selectList("AdminSystem.menus", p);
	}

	public Map<String, Object> menu(int menuIdx) {
		return getSqlSession().selectOne("AdminSystem.menu", menuIdx);
	}

	public int childCount(int menuIdx) {
		Integer n = getSqlSession().selectOne("AdminSystem.childCount", menuIdx);
		return n == null ? 0 : n;
	}

	public int insertMenu(Map<String, Object> menu) {
		getSqlSession().insert("AdminSystem.insertMenu", menu);
		return ((Number) menu.get("menuIdx")).intValue();
	}

	public int updateMenu(Map<String, Object> menu) {
		return getSqlSession().update("AdminSystem.updateMenu", menu);
	}

	public int deleteMenu(int menuIdx) {
		return getSqlSession().delete("AdminSystem.deleteMenu", menuIdx);
	}

	public List<Map<String, Object>> accessList() {
		return getSqlSession().selectList("AdminSystem.accessList");
	}

	public List<String> activeIps() {
		return getSqlSession().selectList("AdminSystem.activeIps");
	}

	public Map<String, Object> accessByIp(String ip) {
		return getSqlSession().selectOne("AdminSystem.accessByIp", ip);
	}

	public Map<String, Object> access(int accessIdx) {
		return getSqlSession().selectOne("AdminSystem.access", accessIdx);
	}

	public void insertAccess(String ip, int adminIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("ip", ip);
		p.put("adminIdx", adminIdx);
		getSqlSession().insert("AdminSystem.insertAccess", p);
	}

	public int setAccessUse(int accessIdx, String useYn, int adminIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("accessIdx", accessIdx);
		p.put("useYn", useYn);
		p.put("adminIdx", adminIdx);
		return getSqlSession().update("AdminSystem.setAccessUse", p);
	}
}
