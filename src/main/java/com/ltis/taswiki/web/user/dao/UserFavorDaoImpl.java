/**
 * @FileName  : UserFavorDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 12. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.dao;

import java.util.List;

import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiFavoriteVo;
import com.ltis.taswiki.web.vo.WikiLogVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * [옛 구조] UserFavorDao 구현.
 *
 * @author yion
 *
 */
@Repository("userFavorDao")
public class UserFavorDaoImpl extends AutowiredSqlSessionDaoSupport implements UserFavorDao {

	@Override
	public List<WikiFavoriteVo> getMyFavoriteSpaceList(Integer weUserIdx)  throws Throwable {
		List<WikiFavoriteVo> wikiFavoriteVo = null;
		wikiFavoriteVo = getSqlSession().selectList("MemberManage.getMyFavoriteSpaceList" , weUserIdx); 
		
		return wikiFavoriteVo;
	}
	
	
	@Override
	public List<WikiFavoriteVo> getMyFavoriteWikiList(Integer weUserIdx)  throws Throwable {
		List<WikiFavoriteVo> wikiFavoriteVo = null;
		wikiFavoriteVo = getSqlSession().selectList("MemberManage.getMyFavoriteWikiList" , weUserIdx); 
		
		return wikiFavoriteVo;
	}
	
	
}
