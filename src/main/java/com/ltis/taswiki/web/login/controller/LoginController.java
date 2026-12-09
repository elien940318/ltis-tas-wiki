/**
 * @FileName  : LoginController.java
 * @Project   : NightHawk
 * @Date      : 2012. 4. 2.
 * @작성자      : @author yion
 * @변경이력    : 41-login-join-screens(2026-11-26) 가입 화면·처리를 React(/app/join)와 POST /api/account/join으로 옮김
 * @프로그램 설명 : 가입 화면 옛 주소
 */
package com.ltis.taswiki.web.login.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 옛 가입 주소(/join)를 React 가입 화면(/app/join)으로 이동시킨다.
 *
 * @author yion
 *
 */
@Controller
public class LoginController {

	/** 옛 가입 주소 → React 가입 화면(41). 옛 /registUser·/checkUesrId·/checkUesrNick은 지웠다 */
	@RequestMapping(value = "/join", method = RequestMethod.GET)
	public String join() {
		return "redirect:/app/join";
	}
}
