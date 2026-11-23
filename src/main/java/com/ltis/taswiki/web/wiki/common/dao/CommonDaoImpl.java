/**
 * @FileName  : CommonDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 10.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.common.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeAddFriend;
import com.ltis.taswiki.web.domain.WeFavorite;
import com.ltis.taswiki.web.domain.WeGroupInfo;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.vo.WikiVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;

/**
 * @author yion
 *
 */
@Repository("commonDao")
public class CommonDaoImpl extends AutowiredSqlSessionDaoSupport implements  CommonDao {


	@Override
	public int delFavorite(WeFavorite weFavorite) throws Throwable {
		return getSqlSession().update("CommonManage.delFavorite", weFavorite);
	}


	@Override
	public int delRelationDWR(WeAddFriend weAddFriend) throws Throwable {
		return getSqlSession().update("CommonManage.delRelationDWR", weAddFriend);
	}

	@Override
	public int updateFavorite(WeFavorite weFavorite) throws Throwable {
		return getSqlSession().update("CommonManage.updateFavorite", weFavorite);
	}


	@Override
	public void updateUserPoint(WeProfile domain) throws Throwable {
		getSqlSession().update("CommonManage.updateUserPoint", domain);
	}


	
	@Override
	public List<WikiVo> getWikiSearchList(String wiki_text, Integer viewerIdx) throws Throwable {
		Map<String, Object> mapper = new HashMap<String, Object>();
		mapper.put("wiki_text", wiki_text);
		mapper.put("viewerIdx", viewerIdx);	// R-043: 볼 수 있는 공간만

		
		return getSqlSession().selectList("CommonManage.getWikiSearchList", mapper);
	}


	@Override
	public List<WeGroupInfo> getGroupList(WeGroupInfo domain) throws Throwable {
		return getSqlSession().selectList("CommonManage.getGroupList", domain);
	}

}
