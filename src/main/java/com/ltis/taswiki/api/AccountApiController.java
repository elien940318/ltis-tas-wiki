package com.ltis.taswiki.api;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.login.service.LoginService;

/**
 * 로그인 전 계정 기능 (R-022: DWR LoginService 대체). 로그인 없이 호출한다.
 */
@Controller
public class AccountApiController {

	@Resource(name = "loginService")
	private LoginService loginService;

	/** 아이디 찾기: 닉네임과 비밀번호로 가린 아이디를 알려 준다 */
	@RequestMapping(value = "/api/account/find-id", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> findId(@RequestBody FindIdRequest request) throws Throwable {
		if (request.getNick() == null || request.getNick().trim().length() == 0
				|| request.getPassword() == null || request.getPassword().length() == 0) {
			throw ApiException.badRequest("닉네임과 비밀번호를 입력하세요.");
		}
		return ApiResponses.ok(loginService.findUserId(request.getPassword(), request.getNick()));
	}

	public static class FindIdRequest {
		private String nick;
		private String password;

		public String getNick() {
			return nick;
		}

		public void setNick(String nick) {
			this.nick = nick;
		}

		public String getPassword() {
			return password;
		}

		public void setPassword(String password) {
			this.password = password;
		}
	}
}
