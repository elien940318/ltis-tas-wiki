/**
 * @FileName  : UserProfileDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 5. 30. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.dao;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.web.domain.WeSpaceJoin;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiLogVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;


/**
 * [옛 구조] UserActionDao 구현.
 *
 * @author yion
 *
 */
@Repository("userActionDao")
public class UserActionDaoImpl extends AutowiredSqlSessionDaoSupport implements UserActionDao {
	
	Logger logger = LoggerFactory.getLogger(this.getClass());

	


	
}
