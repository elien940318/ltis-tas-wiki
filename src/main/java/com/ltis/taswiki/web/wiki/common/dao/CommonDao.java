/**
 * @FileName  : CommonDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 8. 10.
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.wiki.common.dao;

import java.util.List;

import com.ltis.taswiki.web.domain.WeAddFriend;
import com.ltis.taswiki.web.domain.WeFavorite;
import com.ltis.taswiki.web.domain.WeGroupInfo;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.vo.WikiVo;


/**
 * @author yion
 *
 */
public interface CommonDao {
	
	int updateFavorite(WeFavorite weFavorite) throws Throwable;
	
	/**
	 * @param weFavorite
	 * @return
	 */
	int delFavorite(WeFavorite weFavorite) throws Throwable;

	/**
	 * @param domain
	 * @return
	 */
	int delRelationDWR(WeAddFriend weAddFriend) throws Throwable;


	/**
	 * @param domain
	 */
	void updateUserPoint(WeProfile domain) throws Throwable;
	
	/**
	 * @param weWikiText
	 * @return
	 */
	List<WikiVo> getWikiSearchList(String wiki_text, Integer viewerIdx) throws Throwable;

	/**
	 * @param domain
	 * @return
	 */
	List<WeGroupInfo> getGroupList(WeGroupInfo domain) throws Throwable;
}
