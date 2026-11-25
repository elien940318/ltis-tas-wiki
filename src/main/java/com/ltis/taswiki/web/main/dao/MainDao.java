/**
 * @FileName  : SpaceDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 10.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.main.dao;

import java.util.List;
import java.util.Map;

import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;

import com.google.common.collect.Maps;

/**
 * @author bluepoet
 *
 */
@Repository("mainDao")
public class MainDao extends AutowiredSqlSessionDaoSupport {

	/**
	 * 대시보드 내 활동 내역 - 사용안함  
	 * @param userIdx
	 * @return
	 
	@SuppressWarnings("unchecked")
	public List<Map<String, String>> getMyActionList(int userIdx) {
		List<Map<String, String>> myActionList = null;
		myActionList = getSqlSession().selectList("MainManage.getMyActionList", userIdx);

		return myActionList;
	}
	*/

	@SuppressWarnings("unchecked")
	public List<Map<String,String>> getHomeWikiList(String listType) {
		List<Map<String,String>> list;
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("listType", listType);
		list = getSqlSession().selectList("MainManage.getHomeWikiList", mapper);

		return list;
	}

	@SuppressWarnings("unchecked")
	public int getWikiCount() {
		return (Integer) getSqlSession().selectOne("MainManage.getWikiCount");
	}

	@SuppressWarnings("unchecked")
	public int getTagCount() {
		return (Integer) getSqlSession().selectOne("MainManage.getTagCount");
	}

	@SuppressWarnings("unchecked")
	public int getMyWikiCount(int userIdx) {
		return (Integer) getSqlSession().selectOne("MainManage.getMyWikiCount", userIdx);
	}

	@SuppressWarnings("unchecked")
	public int getMyPeopleCount(int userIdx) {
		return (Integer) getSqlSession().selectOne("MainManage.getMyPeopleCount", userIdx);
	}

	@SuppressWarnings("unchecked")
	public int getToMePeopleCount(int userIdx) {
		return (Integer) getSqlSession().selectOne("MainManage.getToMePeopleCount", userIdx);
	}

}