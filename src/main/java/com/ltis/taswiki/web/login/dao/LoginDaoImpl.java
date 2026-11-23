/**
 * @FileName  : LoginDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 12. 
 * @작성자      : @author inamhui

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.login.dao;

import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;


/**
 * @author inamhui
 *
 */
@Repository("loginDao")
public class LoginDaoImpl extends AutowiredSqlSessionDaoSupport implements LoginDao {
	
	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Override
	public MemberSessionVo getRowWeUserById(WeUser weUser) throws Throwable {
		MemberSessionVo sessionVo = null;
		sessionVo = (MemberSessionVo) getSqlSession().selectOne("MemberManage.getRowWeUserById" , weUser); 
		return sessionVo;
	}


	
}
