package com.ltis.taswiki.web.space.board;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 공간 게시판 쿼리(SpaceBoard.xml, 38-space-board-screens) */
@Repository("spaceBoardDao")
public class SpaceBoardDao extends AutowiredSqlSessionDaoSupport {

	public int count(int spaceIdx) {
		Integer n = getSqlSession().selectOne("SpaceBoard.count", spaceIdx);
		return n == null ? 0 : n;
	}

	public List<Map<String, Object>> posts(int spaceIdx, int offset, int size) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("offset", offset);
		p.put("size", size);
		return getSqlSession().selectList("SpaceBoard.posts", p);
	}

	public Map<String, Object> post(int spaceIdx, int postIdx) {
		return getSqlSession().selectOne("SpaceBoard.post", key(spaceIdx, postIdx));
	}

	/** 새 글 번호 */
	public int insertPost(int spaceIdx, PostForm form, int userIdx, String userName, String ip) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("title", form.getTitle());
		p.put("text", form.getText());
		p.put("userIdx", userIdx);
		p.put("userName", userName);
		p.put("ip", ip);
		getSqlSession().insert("SpaceBoard.insertPost", p);
		return ((Number) p.get("postIdx")).intValue();
	}

	public int updatePost(int spaceIdx, int postIdx, PostForm form, int userIdx) {
		Map<String, Object> p = key(spaceIdx, postIdx);
		p.put("title", form.getTitle());
		p.put("text", form.getText());
		p.put("userIdx", userIdx);
		return getSqlSession().update("SpaceBoard.updatePost", p);
	}

	public int deletePost(int spaceIdx, int postIdx, int userIdx) {
		Map<String, Object> p = key(spaceIdx, postIdx);
		p.put("userIdx", userIdx);
		return getSqlSession().update("SpaceBoard.deletePost", p);
	}

	public int addHit(int spaceIdx, int postIdx) {
		return getSqlSession().update("SpaceBoard.addHit", key(spaceIdx, postIdx));
	}

	public List<Map<String, Object>> comments(int postIdx) {
		return getSqlSession().selectList("SpaceBoard.comments", postIdx);
	}

	public Map<String, Object> comment(int postIdx, int commentIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("postIdx", postIdx);
		p.put("commentIdx", commentIdx);
		return getSqlSession().selectOne("SpaceBoard.comment", p);
	}

	public void insertComment(int postIdx, String text, int userIdx, String userName, String ip) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("postIdx", postIdx);
		p.put("text", text);
		p.put("userIdx", userIdx);
		p.put("userName", userName);
		p.put("ip", ip);
		getSqlSession().insert("SpaceBoard.insertComment", p);
	}

	public void updateComment(int postIdx, int commentIdx, String text) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("postIdx", postIdx);
		p.put("commentIdx", commentIdx);
		p.put("text", text);
		getSqlSession().update("SpaceBoard.updateComment", p);
	}

	public void deleteComment(int postIdx, int commentIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("postIdx", postIdx);
		p.put("commentIdx", commentIdx);
		getSqlSession().update("SpaceBoard.deleteComment", p);
	}

	private static Map<String, Object> key(int spaceIdx, int postIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("spaceIdx", spaceIdx);
		p.put("postIdx", postIdx);
		return p;
	}
}
