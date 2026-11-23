/**
 * @FileName  : AdminKeywordDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 12. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.List;

import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.vo.KeywordVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * @author yion
 *
 */
@Repository("adminKeywordDao")
public class AdminKeywordDaoImpl extends AutowiredSqlSessionDaoSupport implements AdminKeywordDao {

	
	@Override
	public List<KeywordVo> getKeywordList(KeywordVo keyword) throws Throwable {
		List<KeywordVo>  list = null;
		list = getSqlSession().selectList("AdminManage.getKeywordList", keyword);
		return list;
	}

	@Override
	public Integer updateKeywordWiki(WeWikiTag weWikiTag) throws Throwable {
		// TODO Auto-generated method stub
		return getSqlSession().update("AdminManage.updateKeywordWiki", weWikiTag);
	}

	

}
