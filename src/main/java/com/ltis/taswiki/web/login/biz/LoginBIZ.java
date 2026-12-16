/**
 * @FileName  : LoginBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 12.
 * @작성자      : @author inamhui

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.login.biz;

import java.util.Date;



import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.framework.exception.MetanetException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.WeGroupUser;
import com.ltis.taswiki.web.common.biz.dao.vo.WeProfile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeUser;
import com.ltis.taswiki.web.common.biz.dao.WeUserDEM;
import com.ltis.taswiki.web.login.biz.dao.LoginDQM;
import com.ltis.taswiki.web.system.SystemConst;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.login.svc.LoginSVC;
import com.ltis.taswiki.web.login.svc.impl.LoginSVCImpl;


/**
 * @author inamhui
 *
 */

/**
 * [옛 구조] 로그인 회원 조회·가입 저장·비밀번호 변경·마지막 방문 시각 업무 로직. 비밀번호 저장 값은 getLoginPassword로 따로 읽는다.
 * R-091 90에서 옛 {@code LoginService}·{@code LoginServiceImpl}의 이름을 바꿨다. 트랜잭션은 {@code LoginSVCImpl}(컨트롤러 → LoginSVC → LoginSVCImpl → 이 클래스).
 */
@Component
public class LoginBIZ {

	Logger logger = LoggerFactory.getLogger(this.getClass());



	@Autowired
	private LoginDQM loginDQM;

	@Autowired
	private WeUserDEM weUserDEM;

	@Autowired
	private EntityService entityService;

	@Autowired
	private CommonBIZ commonBIZ;

	@Autowired
	private PasswordService passwordService;

	public MemberSessionVo getRowWeUserById(String id) throws Throwable{
		WeUser weUser = new WeUser();
		weUser.setWe_user_id(id);
		return loginDQM.getRowWeUserById(weUser);
	}



	public String getLoginPassword(String userId) throws Throwable {
		return loginDQM.getLoginPassword(userId);
	}

	public int updatePassword(int userIdx, String encodedPassword, String resetYn) throws Throwable {
		return weUserDEM.updatePassword(userIdx, encodedPassword, resetYn);
	}

	/**
	 * 회원 기본·프로필 정보를 저장한다. 메일 인증은 없고, 계정은 관리자가 승인할 때까지
	 * WE_USER_AUTH_YN = 'N' 상태로 둔다. (R-033)
	 * 트랜잭션은 부르는 쪽 SVCImpl(AccountSVCImpl.join)이 연다. 예외를 던지면 두 행이 함께 롤백된다
	 * (R-091 90: 전에는 프로그램 방식 트랜잭션, R-040).
	 */
	public int registUser(WeUser weUser) throws Throwable {
		int result = 0;

		weUser.setWe_user_auth_yn("N");

		try {
			result = entityService.insertEntity(weUser);

			if(result != 1) {
				logger.info("회원가입 Error - WE_USER 테이블 저장 실패  (result=" + result + ")");
				throw new MetanetException("DB 저장 실패");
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
				throw new MetanetException("회원 프로필 저장 실패");
			}
		} catch (DBHandleException e) {
			logger.info("***회원가입 Exception " + e.getCause());
			throw new MetanetException("회원 DB 저장 실패");
		}
		// 아이디 중복(고유 제약) 등 다른 DB 오류는 그대로 던진다(SVCImpl이 롤백)
		return result;
	}

	public String findUserId(String userPassword, String userNick) throws Throwable {
		WeUser domain = new WeUser();
		domain.setWe_user_nick(userNick);		// 사용자 닉네임으로  조회 (중복되면 안됨)
		domain.setWe_user_auth_yn("Y");
		WeUser searchUser = null;

		try {
			searchUser = (WeUser) entityService.getRowEntity(domain);
		} catch (Exception e) {
			// 닉네임이 겹치는 옛 데이터(한 행이 아님) 등. 찾지 못한 것으로 본다
			logger.warn("아이디 찾기 조회 실패: " + e.getMessage());
			return null;
		}
		// R-018: 저장 값(BCrypt)과 비교한다. 41: 닉네임이 없을 때와 비밀번호가 틀릴 때를 구분하지 않는다(닉네임이 있는지 드러나지 않게)
		if (searchUser == null || !passwordService.matches(userPassword, searchUser.getWe_user_pwd())) {
			return null;
		}
		return maskUserId(searchUser.getWe_user_id());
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

	public void updateLastVisitDate(int userIdx) {
		WeProfile searchUser = new WeProfile(null, null);

		try {
			searchUser.setWe_user_idx(userIdx);
			WeProfile user = (WeProfile) entityService.getRowEntity(searchUser);
			user.setWe_visit_date(new Date());

			entityService.updateEntity(user);
		} catch (Throwable e) {
			new MetanetException("최종방문날짜 업데이트 중 오류발생", e);
		}
	}
}