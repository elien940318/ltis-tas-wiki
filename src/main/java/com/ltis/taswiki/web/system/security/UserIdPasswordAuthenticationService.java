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
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.login.service.LoginService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.stereotype.Service;


/**
 * @author bluepoet
 *
 */
@Service(value = "authenticationService")
public class UserIdPasswordAuthenticationService implements AuthenticationService {

	Logger logger = LoggerFactory.getLogger(this.getClass());
	
	@Resource(name = "loginService")
	LoginService loginService;

	@Autowired
	MessageSourceAccessor messages;

	@Override
	public void login(String userId, String password) throws Throwable, UserNotFoundException, AuthenticationNotException, 	PasswordMismatchException {
		if (StringUtils.isEmpty(userId)) {
			throw new UserNotFoundException(messages.getMessage("account.authenticationFailure"));
		}

		userId = userId.toLowerCase();

		WeUser weUser = new WeUser(userId, password);
		MemberSessionVo result = loginService.getRowWeUserById(userId);

		if (result == null) {
			throw new UserNotFoundException(messages.getMessage("account.authenticationFailure"));
		}

		String passKey = result.getWeUserKey();
		String pwd = loginService.getEncryptPassword(passKey, weUser.getWe_user_pwd());

		if (StringUtil.strNull(result.getWeUserAuthYn()).equals("Y")) {
			if (!result.getWeUserPwd().equals(pwd)) {
				throw new PasswordMismatchException(messages.getMessage("account.passwordmismatch"));
			}
		} else {
			throw new AuthenticationNotException(messages.getMessage("account.notauthentication"));
		}
	}
}