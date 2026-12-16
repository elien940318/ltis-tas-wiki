package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.user.myinfo.svc.MyInfoSVC;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 내 정보 API (40-my-info-screens, R-019 9-3). 옛 화면 /user/profile·/user/password·/user/myspace·/user/connection과
 * 그 저장 주소를 대체한다. 회원 번호는 받지 않고 모두 로그인 세션의 회원이다(R-022).
 * POST /api/me/password는 비밀번호 강제 변경 중에도 열린다(PasswordChangeRequiredInterceptor, R-034).
 */
@Controller
public class MyInfoApiController {

	@Autowired
	private MyInfoSVC myInfoSVC;

	@RequestMapping(value = "/api/me/profile", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> profile(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(myInfoSVC.profile(loginUser.getWeUserIdx()));
	}

	@RequestMapping(value = "/api/me/profile", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateProfile(@LoginUser MemberSessionVo loginUser, @RequestBody ProfileRequest body) {
		ApiResponses.requireLogin(loginUser);
		ProfileRequest b = body == null ? new ProfileRequest() : body;
		myInfoSVC.updateProfile(loginUser, b.getName(), b.getNick(), b.getSite());
		return ApiResponses.message("저장했습니다.");
	}

	/** 사진 올리기(multipart file). 토큰은 헤더로(R-026) */
	@RequestMapping(value = "/api/me/photo", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> uploadPhoto(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "file", required = false) MultipartFile file) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		if (file == null || file.isEmpty()) {
			throw ApiException.badRequest("파일을 고르세요.");
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("photoUrl", myInfoSVC.savePhoto(loginUser.getWeUserIdx(), file.getOriginalFilename(), file.getBytes()));
		return ApiResponses.ok(data);
	}

	@RequestMapping(value = "/api/me/photo", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deletePhoto(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		myInfoSVC.deletePhoto(loginUser.getWeUserIdx());
		return ApiResponses.message("기본 그림으로 바꿨습니다.");
	}

	@RequestMapping(value = "/api/me/password", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> changePassword(@LoginUser MemberSessionVo loginUser, @RequestBody PasswordRequest body) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		PasswordRequest b = body == null ? new PasswordRequest() : body;
		myInfoSVC.changePassword(loginUser, b.getCurrentPassword(), b.getNewPassword());
		return ApiResponses.message("비밀번호를 바꿨습니다.");
	}

	/** 탈퇴 {password}. 처리하면 로그아웃(세션·자동 로그인 쿠키) */
	@RequestMapping(value = "/api/me/away", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> away(@LoginUser MemberSessionVo loginUser, @RequestBody PasswordRequest body,
			HttpServletRequest request, HttpServletResponse response) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		myInfoSVC.away(loginUser, body == null ? null : body.getPassword());
		new CookieClearingLogoutHandler("SPRING_SECURITY_REMEMBER_ME_COOKIE").logout(request, response, null);
		new SecurityContextLogoutHandler().logout(request, response, SecurityContextHolder.getContext().getAuthentication());
		return ApiResponses.message("탈퇴 처리했습니다. 이용해 주셔서 감사합니다.");
	}

	/** 내 가입 신청·받은 초대. 취소·수락·거절은 PUT /api/space-joins/{번호}(36) */
	@RequestMapping(value = "/api/me/space-joins", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> spaceJoins(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(myInfoSVC.spaceJoins(loginUser.getWeUserIdx()));
	}

	/** 내가 추가한 인맥·나를 추가한 인맥. 추가·삭제는 POST /api/friends, DELETE /api/friends/{회원} */
	@RequestMapping(value = "/api/me/friends", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> friends(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(myInfoSVC.friends(loginUser.getWeUserIdx()));
	}

	public static class ProfileRequest {
		private String name;
		private String nick;
		private String site;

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

		public String getSite() {
			return site;
		}

		public void setSite(String site) {
			this.site = site;
		}
	}

	public static class PasswordRequest {
		private String currentPassword;
		private String newPassword;
		private String password;

		public String getCurrentPassword() {
			return currentPassword;
		}

		public void setCurrentPassword(String currentPassword) {
			this.currentPassword = currentPassword;
		}

		public String getNewPassword() {
			return newPassword;
		}

		public void setNewPassword(String newPassword) {
			this.newPassword = newPassword;
		}

		public String getPassword() {
			return password;
		}

		public void setPassword(String password) {
			this.password = password;
		}
	}
}
