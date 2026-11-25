/**
 * @FileName  : UserActionServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 11. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.service;

import java.util.List;

import javax.annotation.Resource;


import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.JoinStatus;
import com.ltis.taswiki.web.domain.JoinType;
import com.ltis.taswiki.web.domain.WeSpaceJoin;
import com.ltis.taswiki.web.space.settings.SpaceSettingsService;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.user.dao.UserActionDao;
import com.ltis.taswiki.web.vo.BaseObjectBean;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.vo.WikiLogVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


/**
 * @author yion
 *
 */
@Service("userActionService")
public class UserActionServiceImpl implements UserActionService {
	Logger logger = LoggerFactory.getLogger(this.getClass());

	@Autowired
	private UserActionDao userActionDao;
	
	@Autowired
	private EntityService entityService;

	@Resource(name = "spaceSettingsService")
	private SpaceSettingsService spaceSettingsService;

	/**
	 * 본인이 바꿀 수 있는 상태(36): 대기 중인 가입 신청의 취소(CANCEL), 대기 중인 초대의 수락(APPROVE)·거절(REJECT).
	 * 이미 처리된 기록이나 종류가 맞지 않는 변경은 받지 않는다(전에는 거절된 초대도 수락할 수 있었다)
	 */
	static boolean allowedTransition(JoinType type, JoinStatus status, String joinStatus) {
		boolean pending = status == JoinStatus.REQUEST || status == JoinStatus.REAPPLICATION;
		if ("CANCEL".equals(joinStatus)) {
			return type == JoinType.REQUEST && pending;
		}
		if ("APPROVE".equals(joinStatus) || "REJECT".equals(joinStatus)) {
			return type == JoinType.INVITE && pending;
		}
		return false;
	}

	
	@Override
	public List<WikiLogVo> getMyWikiLogAction(MemberSessionVo memberSessionVo) throws Throwable {

		return userActionDao.getMyWikiLogAction(memberSessionVo);
	}

	
	@Override
	public List<WikiLogVo> getSpaceInfoByIdx(List<Integer> wikiSpaceIdxList) throws Throwable {
		return userActionDao.getSpaceInfoByIdx(wikiSpaceIdxList);
	}


	@Override
	public List<WeSpaceJoin> getUserSpaceJoinList(WeSpaceJoin joinDomain, int type) throws Throwable {

		return userActionDao.getUserSpaceJoinList(joinDomain, type);
	}


	
	@Override
	public BaseObjectBean updateSpaceJoinStatus(Integer we_user_idx, Integer we_space_join_idx, Integer we_space_idx, String joinStatus) throws Throwable {
		// 본인의 신청·초대만 바꿀 수 있다. 상태는 세 가지만 받는다 (R-022: 전에는 브라우저가 보낸 회원 번호를 그대로 믿었음)
		WeSpaceJoin current = new WeSpaceJoin();
		current.setWe_space_join_idx(we_space_join_idx);
		current = (WeSpaceJoin) entityService.getRowEntity(current);
		if(current == null || we_user_idx == null || !we_user_idx.equals(current.getWe_user_idx())
				|| !allowedTransition(current.getWe_join_type(), current.getWe_join_status(), joinStatus)) {
			BaseObjectBean denied = new BaseObjectBean();
			denied.setRtnMsg("처리할 수 없는 요청입니다.");
			denied.setRtnResult(0);
			denied.setRtnStatus(joinStatus);
			return denied;
		}

		WeSpaceJoin domain = new WeSpaceJoin();
		
		domain.setWe_space_join_idx(we_space_join_idx);
		domain.setWe_user_idx(we_user_idx);
		if(joinStatus.equals("CANCEL")) {
			domain.setWe_join_status(JoinStatus.CANCEL);
			domain.setWe_join_type(JoinType.REQUEST);
		} else if (joinStatus.equals("APPROVE")){
			domain.setWe_join_status(JoinStatus.APPROVE);
			domain.setWe_join_type(JoinType.INVITE);
		} else if (joinStatus.equals("REJECT")){
			domain.setWe_join_status(JoinStatus.REJECT);
			domain.setWe_join_type(JoinType.INVITE);
		}
		domain.setWe_ins_date(DateUtil.getTodayTime());
		// 36: 공간 번호는 서버의 기록 값을 쓴다(전에는 요청 값으로 덮어써서 기록의 공간을 바꿀 수 있었다)
		domain.setWe_space_idx(current.getWe_space_idx());
		// 자체 ORM은 모든 컬럼을 UPDATE한다. 신청자·초대한 사람을 비우지 않게 기록 값을 넣는다(36)
		domain.setWe_ins_user(current.getWe_ins_user());
		logger.debug("###Join domain : " + domain.toString());
		int result = entityService.updateEntity(domain);
		// 36: 초대를 수락하면 회원 조회 권한 행을 넣는다(전에는 상태만 바뀌어 수락해도 공간을 볼 수 없었다)
		if (result == 1 && "APPROVE".equals(joinStatus)) {
			spaceSettingsService.grantViewIfAbsent(current.getWe_space_idx(), we_user_idx);
		}
		we_space_idx = current.getWe_space_idx();


		BaseObjectBean resultBean = new BaseObjectBean();
				
		logger.debug("result : " + result);	
		
		if(result == 1) {
			resultBean.setRtnMsg("처리 되었습니다.");
			resultBean.setRtnResult(we_space_idx);
			resultBean.setRtnStatus(joinStatus);	// 서버 에러 
		} else {
			resultBean.setRtnMsg("에러가 발생하였습니다. 다시 시도 하세요");
			resultBean.setRtnResult(0);
			resultBean.setRtnStatus(joinStatus);	// 서버 에러 
		}
		
		return resultBean;
	}
	
	
}
