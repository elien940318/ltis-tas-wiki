package com.ltis.taswiki.admin.content;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 관리자 첫 화면·콘텐츠 조회(AdminContent.xml, 42-admin-content-screens) */
@Repository("adminContentDao")
public class AdminContentDao extends AutowiredSqlSessionDaoSupport {

	public Map<String, Object> counts() {
		return getSqlSession().selectOne("AdminContent.counts");
	}

	public List<Map<String, Object>> spaces(Map<String, Object> filter) {
		return getSqlSession().selectList("AdminContent.spaces", filter);
	}

	public List<Map<String, Object>> spaceNames() {
		return getSqlSession().selectList("AdminContent.spaceNames");
	}

	public Map<String, Object> space(int spaceIdx) {
		return getSqlSession().selectOne("AdminContent.space", spaceIdx);
	}

	public List<Map<String, Object>> wikis(Map<String, Object> filter) {
		return getSqlSession().selectList("AdminContent.wikis", filter);
	}

	public List<Map<String, Object>> keywords(Map<String, Object> page) {
		return getSqlSession().selectList("AdminContent.keywords", page);
	}

	public List<Map<String, Object>> posts(Map<String, Object> filter) {
		return getSqlSession().selectList("AdminContent.posts", filter);
	}

	public Map<String, Object> post(int postIdx) {
		return getSqlSession().selectOne("AdminContent.post", postIdx);
	}

	public boolean wikiExists(int wikiIdx) {
		Integer n = getSqlSession().selectOne("AdminContent.wikiExists", wikiIdx);
		return n != null && n > 0;
	}

	public boolean activeUser(int userIdx) {
		Integer n = getSqlSession().selectOne("AdminContent.activeUser", userIdx);
		return n != null && n > 0;
	}
}
