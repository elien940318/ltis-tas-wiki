/**
 * @FileName  : UserProfileServiceImpl.java
 * @Project   : NightHawk
 * @Date      : 2012. 5. 30. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.service;

import com.ltis.taswiki.web.system.TasWikiPaths;

import com.ltis.taswiki.framework.util.TransactionUtil;
import java.io.File;
import java.util.Date;
import java.util.Map;

import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;

import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.framework.util.FileUploader;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WeFile;
import com.ltis.taswiki.web.domain.WeProfile;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.domain.WeProfileDEM;
import com.ltis.taswiki.web.domain.WeUserDEM;
import com.ltis.taswiki.web.vo.BaseObjectBean;
import com.ltis.taswiki.web.vo.ProfileVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;


/**
 * [옛 구조] UserProfileService 구현.
 *
 * @author yion
 *
 */
@Service("userProfileService")
public class UserProfileServiceImpl implements UserProfileService {
	Logger logger = LoggerFactory.getLogger(this.getClass());


	// 트랜잭션 처리 선언
	@Inject
	private PlatformTransactionManager tx;
	
	@Autowired
	private EntityService entityService;
	
	@Autowired
	private CommonService commonService;
	
	@Autowired
	private PasswordService passwordService;

	@Autowired
	private WeUserDEM weUserDEM;

	@Autowired
	private WeProfileDEM weProfileDEM;
	

	
	
	@Override
	public int updateAwayUser(Integer weUserIdx) throws Throwable {
		int result = 0;
		
		TransactionStatus status = tx.getTransaction(new DefaultTransactionDefinition());
		try { // R-040: 본문을 try/finally로 감쌈(들여쓰기는 그대로 둠)
		
		try{
			// 기본테이블 리셋
			result = weUserDEM.updateAwayUser(weUserIdx);
			
			// 프로필 테이블 리셋 
			result = weProfileDEM.updateAwayProfile(weUserIdx);
			
			TransactionUtil.commitIfActive(tx, status);
		} catch (Exception e) {
			result = -1;
			logger.error("***회원 탈퇴 처리중  Error " + e.getCause());
			TransactionUtil.rollbackIfActive(tx, status);
			throw new DBHandleException("회원탈퇴 처리 중 에러가 발생하였습니다. 관리자에게 문의하세요.", null, result);
		}
		
		
		return result;
		} finally {
			// 어떤 경로로 빠져나가든 끝나지 않은 트랜잭션은 롤백한다 (R-040)
			TransactionUtil.rollbackIfActive(tx, status);
		}
	}

}
