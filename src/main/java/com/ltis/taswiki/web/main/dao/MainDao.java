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
	public List<Map<String, String>> getWikiList(int userIdx, String listType, Integer startRow, Integer endRow) {
		List<Map<String, String>> wikiList = null;
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("userIdx", userIdx);
		mapper.put("listType", listType);
		mapper.put("viewerIdx", userIdx);	// R-043: 볼 수 있는 공간만(SpaceManage.viewableSpace)
		mapper.put("startRow", startRow);
		mapper.put("endRow", endRow);
		
		wikiList = getSqlSession().selectList("MainManage.getWikiList", mapper);

		return wikiList;
	}

	/**
	 * 최근 업데이트 목록 - 대시 보드 
	 * @param startRow
	 * @param endRow
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public List<Map<String, String>> getUpdatedList(Integer viewerIdx, Integer startRow, Integer endRow) {
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("viewerIdx", viewerIdx);	// R-043
		
		mapper.put("startRow", startRow);
		mapper.put("endRow", endRow);
		
		List<Map<String, String>> updatedList = getSqlSession().selectList("MainManage.getUpdatedList", mapper);

		return updatedList;
	}

	@SuppressWarnings("unchecked")
	public List<Map<String, String>> getFavorList(Integer viewerIdx) {
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("viewerIdx", viewerIdx);	// R-043
		List<Map<String, String>> favoriteList = getSqlSession().selectList("MainManage.getFavorList", mapper);

		return favoriteList;
	}

	@SuppressWarnings("unchecked")
	public List<Map<String, String>> getAgreeList(Integer viewerIdx) {
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("viewerIdx", viewerIdx);	// R-043
		List<Map<String, String>> agreeList = getSqlSession().selectList("MainManage.getAgreeList", mapper);

		return agreeList;
	}

	@SuppressWarnings("unchecked")
	public List<Map<String, String>> getUserPointList() {
		List<Map<String, String>> userPointList = getSqlSession().selectList("MainManage.getUserPointList");

		return userPointList;
	}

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

	/**
	 * @param weUserIdx
	 * @param startRow
	 * @param endRow
	 * @return
	 */
	public List<Map<String, String>> getMyNotiList(Integer weUserIdx, Integer startRow, Integer endRow) {
		Map<String, Object> mapper = Maps.newHashMap();
		mapper.put("weUserIdx", weUserIdx);
		mapper.put("startRow", startRow);
		mapper.put("endRow", endRow);
		
		List<Map<String, String>> list = null;
		list = getSqlSession().selectList("MainManage.getMyNotiList", mapper);

		return list;
	}

}