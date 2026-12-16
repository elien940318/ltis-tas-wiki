/**
 * @FileName  : UserProfileBIZ.java
 * @Project   : NightHawk
 * @Date      : 2012. 5. 30. 
 * @작성자      : @author yion

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.user.biz;

import com.ltis.taswiki.web.system.TasWikiPaths;

import java.io.File;
import java.util.Date;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import com.ltis.taswiki.framework.exception.DBHandleException;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.framework.util.FileUploader;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.WeFile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeProfile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeUser;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.common.biz.dao.WeProfileDEM;
import com.ltis.taswiki.web.common.biz.dao.WeUserDEM;
import com.ltis.taswiki.web.common.biz.dao.vo.BaseObjectBean;
import com.ltis.taswiki.web.user.biz.dao.vo.ProfileVo;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


/**
 * [옛 구조] 회원 탈퇴 업무 로직. 내 정보가 쓴다.
 *
 * R-091 90에서 옛 {@code UserProfileService}·{@code UserProfileServiceImpl}의 이름을 바꿨다. 다른 BIZ가 부르며 트랜잭션은 부른 쪽 SVCImpl의 것을 쓴다.
 * @author yion
 *
 */
@Component
public class UserProfileBIZ {
	Logger logger = LoggerFactory.getLogger(this.getClass());


	
	@Autowired
	private EntityService entityService;
	
	@Autowired
	private CommonBIZ commonBIZ;
	
	@Autowired
	private PasswordService passwordService;

	@Autowired
	private WeUserDEM weUserDEM;

	@Autowired
	private WeProfileDEM weProfileDEM;
	

	
	
	public int updateAwayUser(Integer weUserIdx) throws Throwable {
		int result = 0;
		
		// 트랜잭션은 부르는 쪽 SVCImpl(MyInfoSVCImpl.away)이 연다. 예외를 던지면 두 테이블이 함께 롤백된다
		// (R-091 90: 전에는 프로그램 방식 트랜잭션, R-040)
		try{
			// 기본테이블 리셋
			result = weUserDEM.updateAwayUser(weUserIdx);

			// 프로필 테이블 리셋
			result = weProfileDEM.updateAwayProfile(weUserIdx);
		} catch (Exception e) {
			result = -1;
			logger.error("***회원 탈퇴 처리중  Error " + e.getCause());
			throw new DBHandleException("회원탈퇴 처리 중 에러가 발생하였습니다. 관리자에게 문의하세요.", null, result);
		}


		return result;
	}

}
