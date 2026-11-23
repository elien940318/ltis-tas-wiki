/**
 * @FileName  : AdminUserDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 26. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.GroupUserVo;
import com.ltis.taswiki.web.vo.MailSendUserVo;
import org.mybatis.spring.support.SqlSessionDaoSupport;
import org.springframework.stereotype.Repository;

/**
 * @author yion
 *
 */
@Repository("adminUserDao")
public class AdminUserDaoImpl extends SqlSessionDaoSupport implements AdminUserDao {

	
	@Override
	public List<MailSendUserVo> getUserListMailInfo(WeUser weUser) throws Throwable {
		
		List<MailSendUserVo> mailSendUserVo = null;
		mailSendUserVo = (List<MailSendUserVo>) getSqlSession().selectList("AdminManage.getUserListMailInfo", weUser);
		return mailSendUserVo;
	}
	
	@Override
	public List<MailSendUserVo> getUserAwayList(WeUser weUser, String awayYn) throws Throwable {
		Map<String, String> mapper = new HashMap<String, String>();
		mapper.put("weAwayYn", awayYn);
		mapper.put("weAuthYn", weUser.getWe_user_auth_yn());
		
		List<MailSendUserVo> mailSendUserVo = null;
		mailSendUserVo = (List<MailSendUserVo>) getSqlSession().selectList("AdminManage.getUserAwayList", mapper);
		return mailSendUserVo;
	}


	@Override
	public List<MailSendUserVo> getUserListByGrade(WeProfile domain) throws Throwable {
		List<MailSendUserVo> mailSendUserVo = null;
		mailSendUserVo = (List<MailSendUserVo>) getSqlSession().selectList("AdminManage.getUserListByGrade", domain);
		return mailSendUserVo;
	}


	@Override
	public List<MailSendUserVo> getUserListByGroup(GroupUserVo groupUser) throws Throwable {
		List<MailSendUserVo> mailSendUserVo = null;
		mailSendUserVo = (List<MailSendUserVo>) getSqlSession().selectList("AdminManage.getUserListByGroup", groupUser);
		return mailSendUserVo;
	}

	@Override
	public int insertUser(WeUser weUser) throws Throwable {
		return  getSqlSession().update("MemberManage.insertUser", weUser);
	}
	@Override
	public int getUserMaxIdx() throws Throwable {
		return (Integer) getSqlSession().selectOne("MemberManage.getUserMaxIdx");
	}
	
	@Override
	public int insertProfile(Integer weUserIdx) throws Throwable {
		return getSqlSession().update("MemberManage.insertProfile", weUserIdx);
	}
	
	
	@Override
	public int approveUser(Integer weUserIdx) throws Throwable {
		return getSqlSession().update("AdminManage.approveUser", weUserIdx);
	}

	@Override
	public int insertDefaultGroupUser(Integer weUserIdx, Integer insUserIdx) throws Throwable {
		Map<String, Object> param = new HashMap<String, Object>();
		param.put("weUserIdx", weUserIdx);
		param.put("insUserIdx", insUserIdx);
		return getSqlSession().insert("AdminManage.insertDefaultGroupUser", param);
	}

}
