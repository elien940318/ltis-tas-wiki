/**
 * @FileName  : LoginServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 12.
 * @작성자      : @author inamhui

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.login.service;

import java.util.Date;

import javax.inject.Inject;


import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.framework.exception.GliderwikiException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeGroupUser;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.login.dao.LoginDao;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.vo.BaseObjectBean;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;


/**
 * @author inamhui
 *
 */

@Service("loginService")
public class LoginServiceImpl implements LoginService {

	Logger logger = LoggerFactory.getLogger(this.getClass());


	// 트랜잭션 처리 선언
	@Inject
	private PlatformTransactionManager tx;

	@Autowired
	private LoginDao loginDao;

	@Autowired
	private EntityService entityService;

	@Autowired
	private CommonService commonService;

	@Autowired
	private PasswordService passwordService;

	@Override
	public MemberSessionVo getRowWeUserById(String id) throws Throwable{
		WeUser weUser = new WeUser();
		weUser.setWe_user_id(id);
		return loginDao.getRowWeUserById(weUser);
	}



	@Override
	public String getLoginPassword(String userId) throws Throwable {
		return loginDao.getLoginPassword(userId);
	}

	@Override
	public int updatePassword(int userIdx, String encodedPassword, String resetYn) throws Throwable {
		return loginDao.updatePassword(userIdx, encodedPassword, resetYn);
	}

	/**
	 * 회원 기본·프로필 정보를 저장한다. 메일 인증은 없고, 계정은 관리자가 승인할 때까지
	 * WE_USER_AUTH_YN = 'N' 상태로 둔다. (R-033)
	 */
	@Override
	public int registUser(WeUser weUser) throws Throwable {
		int result = 0;

		weUser.setWe_user_auth_yn("N");

		TransactionStatus status = tx.getTransaction(new DefaultTransactionDefinition());

		try {
			result = entityService.insertEntity(weUser);

			if(result != 1) {
				logger.info("회원가입 Error - WE_USER 테이블 저장 실패  (result=" + result + ")");
				tx.rollback(status);
				throw new GliderwikiException("DB 저장 실패");
			}

			WeUser currentUser = (WeUser)entityService.getRowEntity(weUser);

			WeProfile weProfile = new WeProfile();
			weProfile.setWe_user_idx(currentUser.getWe_user_idx());
			// R-034: 아이디가 이메일 모양일 때만 프로필 이메일로 쓴다(아이디 형식을 강제하지 않음)
			if (currentUser.getWe_user_id().indexOf('@') > 0) {
				weProfile.setWe_user_email(currentUser.getWe_user_id());
			}
			weProfile.setWe_ins_date(new Date());
			weProfile.setWe_grade(SystemConst.NEW_USER_GRADE);				// 기본 등급 세팅
			weProfile.setWe_noti_checked("Y");

			result = entityService.insertEntity(weProfile);

			if(result != 1) {
				logger.info("회원가입 Error - WE_PROFILE 테이블 저장 실패  (result=" + result + ")");
				tx.rollback(status);
				throw new GliderwikiException("회원 프로필 저장 실패");
			}

			tx.commit(status);
		} catch (DBHandleException e) {
			logger.info("***회원가입 Exception " + e.getCause());
			if(!status.isCompleted()) {
				tx.rollback(status);
			}
			throw new GliderwikiException("회원 DB 저장 실패");
		} catch (Throwable e) {
			// 아이디 중복(고유 제약) 등 DB 오류와 위에서 던진 예외. 끝나지 않은 트랜잭션은 롤백한다.
			if(!status.isCompleted()) {
				tx.rollback(status);
			}
			throw e;
		}
		return result;
	}

	@Override
	public BaseObjectBean findUserId(String userPassword, String userNick) throws Throwable {
		// TODOLIST we_user테이블에 we_user_nick, we_user_auth_yn 값으로 인덱스 추가 해야 함
		WeUser domain = new WeUser();
		domain.setWe_user_nick(userNick);		// 사용자 닉네임으로  조회 (중복되면 안됨)
		domain.setWe_user_auth_yn("Y");			
		WeUser searchUser = null;

		BaseObjectBean resultBean = new BaseObjectBean();

		try {
			searchUser = (WeUser) entityService.getRowEntity(domain);

			if(searchUser != null ) {
				// R-018: 저장 값(BCrypt)과 비교한다
				if(passwordService.matches(userPassword, searchUser.getWe_user_pwd())) {
					String userId = maskUserId(searchUser.getWe_user_id());

					resultBean.setRtnMsg("* 가입한 ID는 <span class=\"keyword\">" + HtmlUtils.htmlEscape(userId) + "</span> 입니다."); // R-025: 메시지는 화면에서 HTML로 넣는다
					resultBean.setRtnResult(1);
				} else {
					resultBean.setRtnMsg("* 비밀번호가 올바르지 않습니다.<br />다시 시도하세요.");
					resultBean.setRtnResult(0);
				}
			} else {
				resultBean.setRtnMsg("* 입력된 정보에 해당하는 아이디가  없습니다. <br />다시 시도하세요.");
				resultBean.setRtnResult(-1);
			}
		} catch (Exception e) {
			resultBean.setRtnMsg("* 입력된 정보에 해당하는 아이디가  없습니다. <br />다시 시도하세요.");
			resultBean.setRtnResult(-2);
			e.printStackTrace();
		}

		return resultBean;
	}

	/**
	 * 아이디 찾기 결과에 보일 가린 아이디. '@' 앞(없으면 전체)의 끝 3자(8자 이상이면 4자)를 '*'로 (R-034: 이메일이 아닌 아이디도).
	 * 예: meta_kcg_01 → meta_kc****, user@taswiki.local → u***@taswiki.local
	 */
	static String maskUserId(String userId) {
		int at = userId.indexOf('@');
		String local = at < 0 ? userId : userId.substring(0, at);
		String domain = at < 0 ? "" : userId.substring(at);
		int hide = local.length() < 8 ? 3 : 4;
		int keep = Math.max(1, local.length() - hide);
		StringBuilder sb = new StringBuilder(local.substring(0, Math.min(keep, local.length())));
		for (int i = keep; i < local.length(); i++) {
			sb.append('*');
		}
		return sb.append(domain).toString();
	}

	@Override
	public void updateLastVisitDate(int userIdx) {
		WeProfile searchUser = new WeProfile(null, null);

		try {
			searchUser.setWe_user_idx(userIdx);
			WeProfile user = (WeProfile) entityService.getRowEntity(searchUser);
			user.setWe_visit_date(new Date());

			entityService.updateEntity(user);
		} catch (Throwable e) {
			new GliderwikiException("최종방문날짜 업데이트 중 오류발생", e);
		}
	}
}