package com.ltis.taswiki.web.login.account.biz;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.common.biz.dao.vo.WeUser;
import com.ltis.taswiki.web.login.biz.LoginBIZ;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.main.biz.MainBIZ;
import com.ltis.taswiki.web.login.account.DevLoginAccounts;
import com.ltis.taswiki.web.login.account.biz.dao.AccountDQM;
import com.ltis.taswiki.web.login.account.svc.AccountSVC;
import com.ltis.taswiki.web.login.account.svc.impl.AccountSVCImpl;

/**
 * 로그인 전 계정 기능 (41-login-join-screens, R-019 9-3): 첫 화면 통계, 가입, 아이디 찾기.
 * 가입은 옛 /registUser를 옮기면서 서버가 길이·중복을 검사한다(옛 처리는 화면이 물어본 결과만 믿었다).
 * 저장은 LoginBIZ.registUser(관리자 승인 전 'N')이고, 트랜잭션은 AccountSVCImpl이 연다(R-091 90. 전에는 registUser가 프로그램 방식 트랜잭션을 스스로 열었다).
 * R-091 90에서 옛 {@code AccountService}의 이름을 바꿨다. 트랜잭션은 {@code AccountSVCImpl}(컨트롤러 → AccountSVC → AccountSVCImpl → 이 클래스).
 */
@Component
public class AccountBIZ {

	/** WE_USER_NAME·WE_USER_NICK VARCHAR(30) */
	public static final int NAME_MAX = 30;
	public static final int NICK_MAX = 30;

	@Autowired
	private AccountDQM accountDQM;

	@Autowired
	private LoginBIZ loginBIZ;

	@Resource(name = "passwordService")
	private PasswordService passwordService;

	@Autowired
	private MainBIZ mainBIZ;

	@Resource(name = "devLoginAccounts")
	private DevLoginAccounts devLoginAccounts;

	/** 옛 첫 화면의 통계(사용자 결정 2026-11-26: 그대로 둔다). 방문은 옛 VisitCounter가 세션마다 한 번 센다 */
	public Map<String, Object> homeStats(HttpServletRequest request) {
		Map<String, Integer> visits = mainBIZ.getVisitCount(request);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("totalVisits", visits.get("totalVisitCount"));
		data.put("todayVisits", visits.get("todayVisitCount"));
		data.put("wikiCount", mainBIZ.getWikiCount());
		data.put("tagCount", mainBIZ.getTagCount());
		// R-076: 개발 환경에서만(설정이 있을 때) 시험 계정 목록을 함께 내려 준다
		if (devLoginAccounts != null && devLoginAccounts.enabled()) {
			data.put("devAccounts", devLoginAccounts.list());
		}
		return data;
	}

	/** 가입. 아이디는 소문자로(R-034), 계정은 관리자 승인 전(R-033). 겹치면 409, 값이 맞지 않으면 400 */
	public void join(String userId, String name, String nick, String password) throws Throwable {
		String id = PasswordService.normalizeUserId(userId);
		if (!PasswordService.isValidUserId(id)) {
			throw ApiException.badRequest("아이디는 영문·숫자와 . _ - @ 로 4~50자입니다(대문자는 소문자로 저장).");
		}
		String n = required(name, NAME_MAX, "이름");
		String k = required(nick, NICK_MAX, "닉네임");
		if (!PasswordService.isValidNewPassword(password)) {
			throw ApiException.badRequest("비밀번호를 " + PasswordService.MIN_PASSWORD_LENGTH + "자 이상 입력하세요.");
		}
		if (accountDQM.idTaken(id) > 0) {
			throw ApiException.conflict("이미 쓰고 있는 아이디입니다.");
		}
		if (accountDQM.nickTaken(k) > 0) {
			throw ApiException.conflict("이미 쓰고 있는 닉네임입니다.");
		}
		WeUser user = new WeUser();
		user.setWe_user_id(id);
		user.setWe_user_name(n);
		user.setWe_user_nick(k);
		user.setWe_user_pwd(passwordService.encode(password)); // R-018
		user.setWe_user_join_date(new Date());
		user.setWe_user_auth_yn("N"); // 관리자 승인 전 (R-033)
		loginBIZ.registUser(user);
	}

	/** 아이디 찾기: 맞으면 가린 아이디. 닉네임이 없거나 비밀번호가 틀리면 같은 404(어느 쪽인지 알리지 않는다) */
	public String findId(String nick, String password) throws Throwable {
		if (nick == null || nick.trim().isEmpty() || password == null || password.isEmpty()) {
			throw ApiException.badRequest("닉네임과 비밀번호를 입력하세요.");
		}
		String masked = loginBIZ.findUserId(password, nick.trim());
		if (masked == null) {
			throw ApiException.notFound("입력한 정보에 맞는 아이디가 없습니다.");
		}
		return masked;
	}

	/** label은 받침으로 끝나는 말(이름·닉네임)이라 조사를 "을"·"은"으로 둔다 */
	static String required(String value, int max, String label) {
		String v = value == null ? "" : value.trim();
		if (v.isEmpty()) {
			throw ApiException.badRequest(label + "을 입력하세요.");
		}
		if (v.length() > max) {
			throw ApiException.badRequest(label + "은 " + max + "자까지 쓸 수 있습니다.");
		}
		return v;
	}
}
