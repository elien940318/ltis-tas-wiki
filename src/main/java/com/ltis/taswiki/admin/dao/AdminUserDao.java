/**
 * @FileName  : AdminUserDao.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 26. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.dao;

import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.GroupUserVo;
import com.ltis.taswiki.web.vo.MailSendUserVo;


/**
 * @author yion
 *
 */
public interface AdminUserDao {

	/**
	 * @param mailUserVo
	 * @return
	 */
	List<MailSendUserVo> getUserListMailInfo(WeUser weUser) throws Throwable;
	
	/**
	 * 탈퇴 회원 보기 
	 * @param weUser
	 * @return
	 * @throws Throwable
	 */
	List<MailSendUserVo> getUserAwayList(WeUser weUser, String awayYn) throws Throwable;

	/**
	 * @param domain
	 * @return
	 */
	List<MailSendUserVo> getUserListByGrade(WeProfile domain) throws Throwable;

	/**
	 * @param groupUser
	 * @return
	 */
	List<MailSendUserVo> getUserListByGroup(GroupUserVo groupUser) throws Throwable;

	/**
	 * @param 
	 * @return
	 */	
	
	int insertUser(WeUser weUser) throws Throwable;

	
	/**
	 * @param 
	 * @return
	 */	
	int getUserMaxIdx()throws Throwable;
	
	/**
	 * @param 
	 * @return
	 */	
	int insertProfile(Integer weUserIdx) throws Throwable;
	
	/**
	 * 승인 대기(WE_USER_AUTH_YN = 'N') 회원을 승인한다. (R-033)
	 * @param weUserIdx
	 * @return 바뀐 행 수. 승인 대기가 아니면 0
	 */
	int approveUser(Integer weUserIdx) throws Throwable;

	/**
	 * 회원을 기본 그룹(1번)에 넣는다. 그룹 1에 그 회원의 행이 이미 있으면(사용 중지 'N' 포함) 넣지 않는다. (R-038)
	 * @param weUserIdx 회원
	 * @param insUserIdx 입력자
	 * @return 넣은 행 수 (0 또는 1)
	 */
	int insertDefaultGroupUser(Integer weUserIdx, Integer insUserIdx) throws Throwable;

}
