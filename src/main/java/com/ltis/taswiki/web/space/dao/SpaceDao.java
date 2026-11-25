/**
 * @FileName  : SpaceDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 10.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.space.dao;

import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.vo.SpaceInfoVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;

import com.google.common.collect.Maps;

/**
 * @author bluepoet
 *
 */
@Repository("spaceDao")
public class SpaceDao extends AutowiredSqlSessionDaoSupport {

	public SpaceInfoVo getSpaceInfo(int spaceIdx) {
		SpaceInfoVo spaceInfoVo = null;
		spaceInfoVo = (SpaceInfoVo) getSqlSession().selectOne("SpaceManage.getSpaceInfo", spaceIdx);

		return spaceInfoVo;
	}

	@SuppressWarnings("unchecked")
	public List<Map<String, Object>> getGroupParticipant(String tranType, int spaceIdx) {
		List<Map<String, Object>> groupList = null;
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("spaceIdx", spaceIdx);
		mapper.put("tranType", tranType);
		groupList = getSqlSession().selectList("SpaceManage.getGroupParticipant", mapper);

		return groupList;
	}

	@SuppressWarnings("unchecked")
	public List<Map<String, Object>> getUserParticipant(String tranType, int spaceIdx) {
		List<Map<String, Object>> userList = null;
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("spaceIdx", spaceIdx);
		mapper.put("tranType", tranType);
		userList = getSqlSession().selectList("SpaceManage.getUserParticipant", mapper);

		return userList;
	}

	@SuppressWarnings("unchecked")
	public List<Map<String, String>> getRecentSpaceList(int userIdx, Integer startRow, Integer endRow) {
		List<Map<String, String>> userList = null;
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("userIdx", userIdx);
		mapper.put("startRow", startRow);
		mapper.put("endRow", endRow);
		
		userList = getSqlSession().selectList("SpaceManage.getRecentSpaceList", mapper);

		return userList;
	}
	public List<Map<String, Object>> checkGroupIntoMe(int spaceIdx, int userIdx, String authorityType) {
		List<Map<String, Object>> checkGroup = null;
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("spaceIdx", spaceIdx);
		mapper.put("userIdx", userIdx);
		mapper.put("tranType", authorityType);
		checkGroup = getSqlSession().selectList("SpaceManage.checkGroupIntoMe", mapper);

		return checkGroup;
	}

	public Integer checkUserIntoMe(int spaceIdx, int userIdx, String authorityType) {
		Integer checkUser;
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("spaceIdx", spaceIdx);
		mapper.put("userIdx", userIdx);
		mapper.put("tranType", authorityType);
		checkUser = (Integer) getSqlSession().selectOne("SpaceManage.checkUserIntoMe", mapper);

		return checkUser;
	}
}