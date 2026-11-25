package com.ltis.taswiki.web.main.dashboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 대시보드 쿼리(Dashboard.xml, 39-dashboard-screen). viewerIdx는 로그인 세션의 회원 번호 */
@Repository("dashboardDao")
public class DashboardDao extends AutowiredSqlSessionDaoSupport {

	/** statement: Dashboard.wikis | spaces | notices | updates. order는 wikis에서만 쓴다 */
	public List<Map<String, Object>> list(String statement, int viewerIdx, String order, int offset, int size) {
		Map<String, Object> p = viewer(viewerIdx);
		p.put("order", order);
		p.put("offset", offset);
		p.put("size", size);
		return getSqlSession().selectList(statement, p);
	}

	public int count(String statement, int viewerIdx) {
		Integer n = getSqlSession().selectOne(statement, viewer(viewerIdx));
		return n == null ? 0 : n;
	}

	public List<Map<String, Object>> top(String statement, int viewerIdx) {
		return getSqlSession().selectList(statement, viewer(viewerIdx));
	}

	private static Map<String, Object> viewer(int viewerIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("viewerIdx", viewerIdx);
		return p;
	}
}
