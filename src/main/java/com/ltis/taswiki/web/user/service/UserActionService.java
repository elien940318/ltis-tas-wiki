/**
 * @FileName  : UserActionService.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 : 활동 내역 
 */
package com.ltis.taswiki.web.user.service;

import java.util.List;

import com.ltis.taswiki.web.domain.JoinStatus;
import com.ltis.taswiki.web.domain.WeSpaceJoin;
import com.ltis.taswiki.web.vo.BaseObjectBean;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiLogVo;


/**
 * @author yion
 *
 */
public interface UserActionService {

	/**
	 * 내 활동 내역을 조회한다.
	 * @param memberSessionVo
	 * @return
	 * @throws Throwable
	 */
	List<WikiLogVo> getMyWikiLogAction(MemberSessionVo memberSessionVo) throws Throwable;

	/**
	 * 내 활동 내역의 공간 정보를 조회한다. 
	 * @param wikiSpaceidx
	 * @return
	 * @throws Throwable
	 */
	List<WikiLogVo> getSpaceInfoByIdx(List<Integer> wikiSpaceIdxList) throws Throwable;

	/**
	 * 내가 가입 신청한 내역, 나를 초대한 내역을 조회한다. 
	 * @param joinDomain
	 * @return
	 * @throws Throwable
	 */
	List<WeSpaceJoin> getUserSpaceJoinList(WeSpaceJoin joinDomain, int type) throws Throwable;

	/**
	 * 가입신청한 공간에 가입을 취소처리 한다. 
	 * @param we_user_idx
	 * @return
	 * @throws Throwable
	 */
	BaseObjectBean updateSpaceJoinStatus(Integer we_user_idx, Integer we_space_join_idx, Integer we_space_idx, String joinStatus) throws Throwable;
	
}
