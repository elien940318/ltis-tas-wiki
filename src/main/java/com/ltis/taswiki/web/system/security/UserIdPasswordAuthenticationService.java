/**
 * @FileName  : UserIdPasswordAuthenticationService.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import javax.annotation.Resource;

import org.apache.commons.lang.StringUtils;
import com.ltis.taswiki.framework.exception.AuthenticationNotException;
import com.ltis.taswiki.framework.exception.PasswordMismatchException;
import com.ltis.taswiki.framework.exception.UserNotFoundException;
import com.ltis.taswiki.framework.util.StringUtil;
import com.ltis.taswiki.web.login.service.LoginService;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.stereotype.Service;


/**
 * [옛 구조] AuthenticationService 구현: 아이디로 회원을 찾고 비밀번호를 PasswordService로 비교한다.
 *
 * @author bluepoet
 *
 */
@Service(value = "authenticationService")
public class UserIdPasswordAuthenticationService implements AuthenticationService {

	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Resource(name = "loginService")
	LoginService loginService;

	@Autowired
	PasswordService passwordService;

	@Autowired
	MessageSourceAccessor messages;

	@Override
	public void login(String userId, String password) throws Throwable, UserNotFoundException, AuthenticationNotException, 	PasswordMismatchException {
		if (StringUtils.isEmpty(userId)) {
			throw new UserNotFoundException(messages.getMessage("account.authenticationFailure"));
		}

		userId = userId.toLowerCase();

		MemberSessionVo result = loginService.getRowWeUserById(userId);

		if (result == null) {
			throw new UserNotFoundException(messages.getMessage("account.authenticationFailure"));
		}

		if (StringUtil.strNull(result.getWeUserAuthYn()).equals("Y")) {
			// R-018: 저장 값(BCrypt)과 비교한다. 저장 값은 세션 객체에 담지 않으므로 따로 조회한다
			if (!passwordService.matches(password, loginService.getLoginPassword(userId))) {
				throw new PasswordMismatchException(messages.getMessage("account.passwordmismatch"));
			}
		} else {
			throw new AuthenticationNotException(messages.getMessage("account.notauthentication"));
		}
	}
}