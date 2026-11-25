package com.ltis.taswiki.web.user.myinfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;

/** 내 정보 쿼리(MyInfo.xml, 40-my-info-screens). userIdx는 로그인 세션의 회원 번호 */
@Repository("myInfoDao")
public class MyInfoDao extends AutowiredSqlSessionDaoSupport {

	public Map<String, Object> profile(int userIdx) {
		return getSqlSession().selectOne("MyInfo.profile", userIdx);
	}

	public boolean nickTaken(int userIdx, String nick) {
		Map<String, Object> p = user(userIdx);
		p.put("nick", nick);
		Integer n = getSqlSession().selectOne("MyInfo.nickTaken", p);
		return n != null && n > 0;
	}

	public void updateProfile(int userIdx, String name, String nick, String site) {
		Map<String, Object> p = user(userIdx);
		p.put("name", name);
		p.put("nick", nick);
		p.put("site", site);
		getSqlSession().update("MyInfo.updateUser", p);
		getSqlSession().update("MyInfo.updateSite", p);
	}

	/** path·name이 null이면 기본 그림 */
	public void updatePhoto(int userIdx, String realName, String path, String name) {
		Map<String, Object> p = user(userIdx);
		p.put("realName", realName);
		p.put("path", path);
		p.put("name", name);
		getSqlSession().update("MyInfo.updatePhoto", p);
	}

	/** type: REQUEST | INVITE */
	public List<Map<String, Object>> joins(int userIdx, String type) {
		Map<String, Object> p = user(userIdx);
		p.put("type", type);
		return getSqlSession().selectList("MyInfo.joins", p);
	}

	public List<Map<String, Object>> myFriends(int userIdx) {
		return getSqlSession().selectList("MyInfo.myFriends", userIdx);
	}

	public List<Map<String, Object>> friendsToMe(int userIdx) {
		return getSqlSession().selectList("MyInfo.friendsToMe", userIdx);
	}

	public boolean activeUser(int userIdx) {
		Integer n = getSqlSession().selectOne("MyInfo.activeUser", userIdx);
		return n != null && n > 0;
	}

	/** 관계 행의 사용 여부(Y·N), 없으면 null */
	public String friendRow(int userIdx, int targetIdx) {
		return getSqlSession().selectOne("MyInfo.friendRow", pair(userIdx, targetIdx));
	}

	public void insertFriend(int userIdx, int targetIdx) {
		getSqlSession().insert("MyInfo.insertFriend", pair(userIdx, targetIdx));
	}

	public void reactivateFriend(int userIdx, int targetIdx) {
		getSqlSession().update("MyInfo.reactivateFriend", pair(userIdx, targetIdx));
	}

	private static Map<String, Object> pair(int userIdx, int targetIdx) {
		Map<String, Object> p = user(userIdx);
		p.put("targetIdx", targetIdx);
		return p;
	}

	private static Map<String, Object> user(int userIdx) {
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("userIdx", userIdx);
		return p;
	}
}
