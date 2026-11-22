/**
 * @FileName  : AdminGroupDao.java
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


/**
 * @author yion
 *
 */
public interface AdminGroupDao {

	List<WeGroupInfo> getGroupInfoList() throws Throwable;

	/**
	 * @param weGroupUser
	 * @return
	 */
	List<GroupUserVo> getGroupUserList(GroupUserVo groupUser) throws Throwable;

	/**
	 * @return
	 */
	List<WeUser> getSearchAdminList() throws Throwable;

	/**
	 * @param domain
	 * @return
	 */
	int deleteGroupInfoDWR(WeGroupInfo domain) throws Throwable;

	/**
	 * @param groupUser
	 */
	int deleteUserInGroupDWR(WeGroupUser groupUser) throws Throwable;

	/**
	 * @param domain
	 * @return
	 */
	int deleteGroupUserDWR(WeGroupUser domain) throws Throwable;

	/**
	 * @param weUserIdx
	 * @return
	 */
	List<WeGroupInfo> getUserJoinGroupList(Integer weUserIdx) throws Throwable;

	/**
	 * @param maps
	 * @return
	 */
	int insertGroupInfo(WeGroupInfo weGroupInfo) throws Throwable;
	
	/**
	 * @param maps
	 * @return
	 */
	int insertGroupUser(WeGroupUser weGroupUser) throws Throwable;
	
}
