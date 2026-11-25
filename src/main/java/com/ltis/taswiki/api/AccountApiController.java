package com.ltis.taswiki.api;

import java.util.Collections;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.login.account.AccountService;

/**
 * 로그인 전 계정 기능 (R-022: DWR LoginService 대체, 41-login-join-screens: 첫 화면 통계·가입). 로그인 없이 호출한다.
 * 비로그인 허용은 보안 설정에 이 세 주소만 메서드까지 적어 연다(R-036, R-041).
 */
@Controller
public class AccountApiController {

	@Resource(name = "accountService")
	private AccountService accountService;

	/** 로그인 화면의 통계: {totalVisits, todayVisits, wikiCount, tagCount} */
	@RequestMapping(value = "/api/account/home", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> home(HttpServletRequest request) {
		return ApiResponses.ok(accountService.homeStats(request));
	}

	/** 가입(관리자 승인 전 계정). 겹치는 아이디·닉네임은 409 */
	@RequestMapping(value = "/api/account/join", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> join(@RequestBody JoinRequest request) throws Throwable {
		accountService.join(request.getUserId(), request.getName(), request.getNick(), request.getPassword());
		return ApiResponses.message("가입했습니다. 관리자가 승인하면 로그인할 수 있습니다.");
	}

	/** 아이디 찾기: 닉네임과 비밀번호로 가린 아이디를 알려 준다 → {maskedId}. 맞지 않으면 404 */
	@RequestMapping(value = "/api/account/find-id", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> findId(@RequestBody FindIdRequest request) throws Throwable {
		String masked = accountService.findId(request.getNick(), request.getPassword());
		return ApiResponses.ok(Collections.singletonMap("maskedId", masked));
	}

	public static class JoinRequest {
		private String userId;
		private String name;
		private String nick;
		private String password;

		public String getUserId() {
			return userId;
		}

		public void setUserId(String userId) {
			this.userId = userId;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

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
