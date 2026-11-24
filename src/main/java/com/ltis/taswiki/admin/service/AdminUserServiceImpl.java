/**
 * @FileName  : AdminUserServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 6. 26. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.admin.service;

import com.ltis.taswiki.framework.util.TransactionUtil;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;

import com.ltis.taswiki.admin.dao.AdminUserDao;
import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.login.service.LoginService;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.vo.GroupUserVo;
import com.ltis.taswiki.web.vo.MailSendUserVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;


/**
 * @author yion
 *
 */
@Service("adminUserService")
public class AdminUserServiceImpl implements AdminUserService {
Logger logger = LoggerFactory.getLogger(this.getClass());
	
	// 트랜잭션 처리 선언
	@Inject
	private PlatformTransactionManager tx;

	@Autowired
	private EntityService entityService;
	
	@Autowired
	private AdminUserDao adminUserDao;

	@Autowired
	private PasswordService passwordService;

	@Autowired
	private LoginService loginService;

	/** 엑셀 일괄 등록 회원의 초기 비밀번호(원본과 같음). 첫 로그인 때 바꾸게 한다(R-034) */
	static final String INITIAL_BULK_PASSWORD = "1111";

	
	@Override
	public List<MailSendUserVo> getUserListMailInfo(WeUser weUser) throws Throwable {
		return adminUserDao.getUserListMailInfo(weUser);
	}

	@Override
	public List<MailSendUserVo> getUserAwayList(WeUser weUser, String awayYn) throws Throwable {
		return adminUserDao.getUserAwayList(weUser, awayYn);
	}
	

	@Override
	public List<MailSendUserVo> getUserListByGrade(Integer weGrade) throws Throwable {
		WeProfile domain = new WeProfile();
		domain.setWe_grade(weGrade);
		domain.setWe_away_yn("N");
		
		return adminUserDao.getUserListByGrade(domain);
	}



	@Override
	public List<MailSendUserVo> getUserListByGroup(Integer weGroupIdx) throws Throwable {
		GroupUserVo groupUser = new GroupUserVo();
		groupUser.setWeGroupIdx(weGroupIdx);
		
		return adminUserDao.getUserListByGroup(groupUser);
	}
	
	@Override
	@SuppressWarnings("rawtypes")
	public int insertUser(Map <Integer, Map> maps) throws Throwable {
		int result = 0;
		int maxUserIdx = 0;
		
		TransactionStatus status = tx.getTransaction(new DefaultTransactionDefinition());
		try { // R-040: 본문을 try/finally로 감쌈(들여쓰기는 그대로 둠)
		try{
			// 기본테이블 리셋
			logger.debug ("UserProfileService :::: insertUser(Map <Integer, Map> map)");
			logger.debug ("UserProfileService :::: insertUser ::: map " + maps.size());

			//가장 큰 번호를 알아 온다.
			maxUserIdx = getUserMaxIdx();
			
			logger.debug("%%%%%%% maxUserIdx : " + maxUserIdx);
			
			//회원 등록일괄처리를 한다.
			for (int i = 1 ; i < maps.size();i++) {
				Map <Integer, String> map = maps.get(i);
				
				logger.debug("###### map : "+ map.get(0)+ " : " +   map.get(1) + " : " + map.get(2) + " : " +   map.get(3));

				WeUser weUser = new WeUser();
				// R-034: 아이디는 소문자로 저장(로그인이 소문자로 조회). R-018: 초기 비밀번호 1111을 BCrypt로, 첫 로그인 때 변경(매퍼가 Y)
				weUser.setWe_user_id(PasswordService.normalizeUserId(map.get(1)));
				weUser.setWe_user_pwd(passwordService.encode(INITIAL_BULK_PASSWORD));
				weUser.setWe_user_name(map.get(2));
				weUser.setWe_user_nick(map.get(3));
				
				result += adminUserDao.insertUser(weUser);
			}
			
			// 가장 큰 번호 이후로 등록된 회원의 프로필을 등록한다.
			insertProfile(maxUserIdx);
			
			tx.commit(status);
		} catch (Exception e) {
			result = -1;
			logger.error("***회원 일괄 처리중  Error " + e.getCause());
			TransactionUtil.rollbackIfActive(tx, status);
			throw new DBHandleException("회원일괄 처리 중 에러가 발생하였습니다. 관리자에게 문의하세요.", null, result);
		}
		
		
		return result;
		} finally {
			// 어떤 경로로 빠져나가든 끝나지 않은 트랜잭션은 롤백한다 (R-040)
			TransactionUtil.rollbackIfActive(tx, status);
		}
	}
	
	@Override
	public int getUserMaxIdx()throws Throwable {
		return adminUserDao.getUserMaxIdx();
	}
	
	@Override
	public int insertProfile(Integer weUserIdx ) throws Throwable {
		return adminUserDao.insertProfile(weUserIdx);
	}	

	@Override
	public int approveUser(Integer weUserIdx, Integer approverIdx) throws Throwable {
		TransactionStatus status = tx.getTransaction(new DefaultTransactionDefinition());
		try {
			int result = adminUserDao.approveUser(weUserIdx);
			if(result == 1) {
				// 예전 메일 인증 처리처럼 승인 시점에 기본 그룹에 넣는다 (R-038)
				adminUserDao.insertDefaultGroupUser(weUserIdx, approverIdx);
			}
			tx.commit(status);
			return result;
		} catch (Throwable e) {
			if(!status.isCompleted()) {
				TransactionUtil.rollbackIfActive(tx, status);
			}
			throw e;
		}
	}

	@Override
	public String resetPassword(Integer weUserIdx) throws Throwable {
		if (weUserIdx == null) {
			return null;
		}
		WeUser condition = new WeUser();
		condition.setWe_user_idx(weUserIdx);
		WeUser user = (WeUser) entityService.getRowEntity(condition);
		// 승인된 회원만(승인 대기는 승인부터, 탈퇴 회원은 WE_USER_AUTH_YN이 빈 값)
		if (user == null || !"Y".equals(user.getWe_user_auth_yn())) {
			return null;
		}
		String temporary = passwordService.generateTemporaryPassword();
		int result = loginService.updatePassword(weUserIdx, passwordService.encode(temporary), "Y");
		return result == 1 ? temporary : null;
	}
}
