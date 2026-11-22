/**
 * @FileName  : AuthenticationService.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 30.
 * @작성자      : @author bluepoet

 * @변경이력    :
 * @프로그램 설명 :
 */
package com.ltis.taswiki.web.system.security;

import com.ltis.taswiki.framework.exception.AuthenticationNotException;
import com.ltis.taswiki.framework.exception.PasswordMismatchException;
import com.ltis.taswiki.framework.exception.UserNotFoundException;

/**
 * @author bluepoet
 *
 */
public interface AuthenticationService {
	void login(String userId, String password) throws Throwable, UserNotFoundException, AuthenticationNotException, PasswordMismatchException;
}
