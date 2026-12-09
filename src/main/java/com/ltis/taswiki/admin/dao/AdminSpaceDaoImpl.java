/**
 * @FileName  : AdminSpaceDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 10. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeBbs;
import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.vo.WikiTagVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * [옛 구조] AdminSpaceDao 구현.
 *
 * @author yion
 *
 */
@Repository("adminSpaceDao")
public class AdminSpaceDaoImpl extends AutowiredSqlSessionDaoSupport implements AdminSpaceDao {
	
	
	
	@Override
	public int updateSpaceByAdmin(WeSpace space) throws Throwable {
		
		return getSqlSession().update("AdminManage.updateSpaceByAdmin", space);
	}

	/* (non-Javadoc)
	 * @see com.ltis.taswiki.admin.dao.AdminSpaceDao#updateWikiUseYn(java.lang.Integer, java.lang.Integer)
	 */
	@Override
	public int updateWikiUseYn(Integer weSpaceIdx, Integer weUserIdx)
			throws Throwable {
		Map<String, Integer> mapper = new HashMap<String, Integer>();
		mapper.put("weSpaceIdx", weSpaceIdx);
		mapper.put("weUserIdx", weUserIdx);
		
		return getSqlSession().update("AdminManage.updateWikiUseYn", mapper);
	}

}
