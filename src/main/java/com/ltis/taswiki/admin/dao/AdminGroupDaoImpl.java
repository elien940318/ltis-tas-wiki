/**
 * @FileName  : AdminGroupDaoImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 22. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.List;

import com.ltis.taswiki.web.domain.WeGroupInfo;
import com.ltis.taswiki.web.domain.WeGroupUser;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.GroupUserVo;
import com.ltis.taswiki.framework.mybatis.AutowiredSqlSessionDaoSupport;
import org.springframework.stereotype.Repository;


/**
 * @author yion
 *
 */
@Repository("adminGroupDao")
public class AdminGroupDaoImpl extends AutowiredSqlSessionDaoSupport implements AdminGroupDao {

	
	@Override
	public List<WeGroupInfo> getGroupInfoList() throws Throwable {
		List<WeGroupInfo> groupList = null;
		groupList = getSqlSession().selectList("AdminManage.getGroupInfoList");
		return groupList;
	}

	
	@Override
	public List<GroupUserVo> getGroupUserList(GroupUserVo groupUser) throws Throwable {
		List<GroupUserVo> userList = null;
		userList = getSqlSession().selectList("AdminManage.getGroupUserList" , groupUser);
		return userList;
	}


	@Override
	public List<WeUser> getSearchAdminList() throws Throwable {
		List<WeUser> userList = null;
		userList = getSqlSession().selectList("AdminManage.getSearchAdminList");
		return userList;
	}

	@Override
	public int deleteGroupInfoDWR(WeGroupInfo domain) throws Throwable {
		int result = getSqlSession().update("AdminManage.deleteGroupInfoDWR", domain);
		return result;
	}


	@Override
	public int deleteUserInGroupDWR(WeGroupUser groupUser) throws Throwable {
		int result = getSqlSession().update("AdminManage.deleteUserInGroupDWR", groupUser);
		return result;
		
	}


	@Override
	public int deleteGroupUserDWR(WeGroupUser domain) throws Throwable {
		int result = getSqlSession().update("AdminManage.deleteGroupUserDWR", domain);
		return result;
		
	}


	@Override
	public List<WeGroupInfo> getUserJoinGroupList(Integer weUserIdx) throws Throwable {
		List<WeGroupInfo> groupList = getSqlSession().selectList("AdminManage.getUserJoinGroupList", weUserIdx);
		return groupList;
	}

	@Override
	public int insertGroupInfo(WeGroupInfo weGroupInfo) throws Throwable {
		return getSqlSession().update("AdminManage.insertGroupInfo", weGroupInfo);
	}
	
	@Override
	public int insertGroupUser(WeGroupUser weGroupUser) throws Throwable {
		return getSqlSession().update("AdminManage.insertGroupUser", weGroupUser);
	}
}
