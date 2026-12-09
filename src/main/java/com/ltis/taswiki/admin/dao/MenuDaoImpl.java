/**
 * @FileName  : MenuDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 24. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeMenu;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * [지울 후보] MenuDao 구현. 쓰는 곳이 없다.
 *
 * @author yion
 *
 */
@Repository("menuDao")
public class MenuDaoImpl extends AutowiredSqlSessionDaoSupport implements MenuDao {

	/*
	@SuppressWarnings("unchecked")
	@Override
	public List<WeMenu> getSubMenuByAuth(Integer weMenuIdx, Integer weUserIdx, Integer weGrade) throws Throwable {
		Map<String, Integer> mapper = new HashMap<String, Integer>();
		mapper.put("weMenuIdx", weMenuIdx);
		mapper.put("weUserIdx", weUserIdx);
		mapper.put("weGrade", weGrade);
		
		return getSqlSession().selectList("CommonManage.getSubMenuByAuth", mapper);
	}
	*/
	
}
