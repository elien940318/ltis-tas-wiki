/**
 * @FileName  : UserProfileDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 9. 17. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.dao;

import java.util.Map;

import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * [옛 구조] UserProfileDao 구현.
 *
 * @author yion
 *
 */
@Repository("userProfileDao")
public class UserProfileDaoImpl extends AutowiredSqlSessionDaoSupport implements UserProfileDao {

	
	@Override
	public int updateAwayUser(Integer weUserIdx) throws Throwable {
		return getSqlSession().update("MemberManage.updateAwayUser", weUserIdx);
	}
	
	@Override
	public int updateAwayProfile(Integer weUserIdx) throws Throwable {
		return getSqlSession().update("MemberManage.updateAwayProfile", weUserIdx);
	}

}
