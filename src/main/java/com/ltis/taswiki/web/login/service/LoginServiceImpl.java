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

import net.sf.json.JSONObject;
import net.sf.json.JSONSerializer;

import org.directwebremoting.annotations.RemoteMethod;
import org.directwebremoting.annotations.RemoteProxy;
import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.framework.exception.GliderwikiException;
import com.ltis.taswiki.framework.util.Base64Coder;
import com.ltis.taswiki.framework.util.SecretKeyPBECipher;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;


/**
 * @author inamhui
 *
 */

@Service("loginService")
@RemoteProxy(name="LoginService")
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

	@Override
	public MemberSessionVo getRowWeUserById(String id) throws Throwable{
		WeUser weUser = new WeUser();
		weUser.setWe_user_id(id);
		return loginDao.getRowWeUserById(weUser);
	}



	/**
	 * 시스템 키로 특정 문자열을 암호화 한다.  -- 추후 메소드 이동시킴
	 * @param passKey
	 * @param passVal
	 * @return
	 * @throws Exception
	 */
	public String getEncryptPassword(String passKey, String passVal) {
		String password = "";
		try {
			SecretKeyPBECipher.initiate(passKey);
			byte[] data;
			data = SecretKeyPBECipher.encrypt(passVal);
			password = Base64Coder.encodeString(data);
		} catch (Exception e) {
			logger.error("문자열 암호화 에러 ", e.getCause());
			e.printStackTrace();
		}

		// 넘어온 비밀번호를 Key로 암호화
		return password;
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
			weProfile.setWe_user_email(currentUser.getWe_user_id());		// 사용자 아이디가 이메일임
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
	@RemoteMethod
	public String findUserIdDWR(String userPassword, String userNick) throws Throwable {
		// TODOLIST we_user테이블에 we_user_nick, we_user_auth_yn 값으로 인덱스 추가 해야 함
		WeUser domain = new WeUser();
		domain.setWe_user_nick(userNick);		// 사용자 닉네임으로  조회 (중복되면 안됨)
		domain.setWe_user_auth_yn("Y");			
		WeUser searchUser = null;

		JSONObject jsonObj  = null;
		BaseObjectBean resultBean = new BaseObjectBean();

		try {
			searchUser = (WeUser) entityService.getRowEntity(domain);

			if(searchUser != null ) {
				// 키 정보로 비밀번호가 같은지를 비교한다.
				String PassValue = getEncryptPassword(searchUser.getWe_user_key(), userPassword);

				// 시스템 키로 현재 문자열을 암호화 하여 디비에 입력된 값과 같은지 비교한다.
				if(PassValue.equals(searchUser.getWe_user_pwd())) {
					String[] startId = searchUser.getWe_user_id().split("@");
					int idLen = startId[0].length();
					String userId = "";
					if(idLen < 8) {
						userId = startId[0].substring(0, idLen-3) + "***@" + startId[1];
					} else {
						userId = startId[0].substring(0, idLen-4) + "****@" + startId[1];
					}

					resultBean.setRtnMsg("* 가입한 ID는 <span class=\"keyword\">" + userId + "</span> 입니다.");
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

		jsonObj = JSONObject.fromObject(JSONSerializer.toJSON(resultBean));

		return jsonObj.toString();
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