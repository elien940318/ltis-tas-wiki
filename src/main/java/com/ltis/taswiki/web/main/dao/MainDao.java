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
 * [옛 구조] 첫 화면 통계(위키·태그 수)와 내 활동 쿼리(MainManage.xml).
 *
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
	public int getWikiCount() {
		return (Integer) getSqlSession().selectOne("MainManage.getWikiCount");
	}

	@SuppressWarnings("unchecked")
	public int getTagCount() {
		return (Integer) getSqlSession().selectOne("MainManage.getTagCount");
	}

}