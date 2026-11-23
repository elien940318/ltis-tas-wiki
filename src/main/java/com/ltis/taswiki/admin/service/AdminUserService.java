/**
 * @FileName  : AdminUserService.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 26. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import java.util.List;
import java.util.Map;

import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.vo.MailSendUserVo;


/**
 * @author yion
 *
 */
public interface AdminUserService {

	/**
	 * @param weUser
	 * @param weGroupIdx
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
	 * 등급별 사용자 리스트 조회 
	 * @param weGrade
	 * @return
	 * @throws Throwable
	 */
	List<MailSendUserVo> getUserListByGrade(Integer weGrade) throws Throwable;
	
	
	/**
	 * 그룹별 사용자 리스트 조회 
	 * @param weGroupIdx
	 * @return
	 * @throws Throwable
	 */
	List<MailSendUserVo> getUserListByGroup(Integer weGroupIdx) throws Throwable;
	
	
	@SuppressWarnings("rawtypes")
	int insertUser( Map <Integer, Map> map) throws Throwable;
	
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
	 * 승인 대기(WE_USER_AUTH_YN = 'N') 회원을 승인하고 기본 그룹(1번)에 넣는다. 한 트랜잭션이다. (R-033, R-038)
	 * @param weUserIdx 승인할 회원
	 * @param approverIdx 승인한 관리자 (그룹 입력자로 적음)
	 * @return 승인으로 바뀐 행 수. 승인 대기가 아니면 0 (그룹에도 넣지 않음)
	 */
	int approveUser(Integer weUserIdx, Integer approverIdx) throws Throwable;

}
