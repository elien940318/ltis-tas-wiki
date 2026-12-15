package com.ltis.taswiki.web.user.myinfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.UploadedImage;
import com.ltis.taswiki.web.domain.WeAddFriendDEM;
import com.ltis.taswiki.web.domain.WePoint;
import com.ltis.taswiki.web.domain.WeProfileDEM;
import com.ltis.taswiki.web.domain.WeUserDEM;
import com.ltis.taswiki.web.login.service.LoginService;
import com.ltis.taswiki.web.login.service.PasswordService;
import com.ltis.taswiki.web.system.TasWikiPaths;
import com.ltis.taswiki.web.user.service.UserProfileService;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;

/**
 * 내 정보 (40-my-info-screens, R-019 9-3). 모든 변경은 로그인 세션의 회원에게만 한다
 * (옛 /user/updateUserProfile은 폼의 회원 번호로 남의 프로필을 고칠 수 있었다).
 * 비밀번호는 PasswordService로만 비교·저장한다(R-018).
 */
@Service("myInfoService")
@Transactional(rollbackFor = Throwable.class)
public class MyInfoService {

	/** WE_USER_NAME·WE_USER_NICK VARCHAR(30), WE_USER_SITE VARCHAR(100) */
	public static final int NAME_MAX = 30;
	public static final int NICK_MAX = 30;
	public static final int SITE_MAX = 100;

	@Autowired
	private MyInfoDQM myInfoDQM;

	@Autowired
	private WeUserDEM weUserDEM;

	@Autowired
	private WeProfileDEM weProfileDEM;

	@Autowired
	private WeAddFriendDEM weAddFriendDEM;

	@Resource(name = "loginService")
	private LoginService loginService;

	@Resource(name = "passwordService")
	private PasswordService passwordService;

	@Resource(name = "commonService")
	private CommonService commonService;

	@Resource(name = "userProfileService")
	private UserProfileService userProfileService;

	@Transactional(readOnly = true)
	public Map<String, Object> profile(int userIdx) {
		Map<String, Object> row = myInfoDQM.profile(userIdx);
		if (row == null) {
			throw ApiException.notFound("회원을 찾을 수 없습니다.");
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("userIdx", row.get("userIdx"));
		data.put("userId", row.get("userId"));
		data.put("name", row.get("name"));
		data.put("nick", row.get("nick"));
		data.put("site", row.get("site") == null ? "" : row.get("site"));
		data.put("photoUrl", photoUrl((String) row.get("thumbPath"), (String) row.get("thumbName")));
		return data;
	}

	/** 사진 주소(/resource/real + 경로 + 이름). 없으면 null(화면이 기본 그림) */
	static String photoUrl(String path, String name) {
		if (path == null || path.isEmpty() || name == null || name.isEmpty()) {
			return null;
		}
		return "/resource/real" + path + name;
	}

	/** 이름·닉네임(1~30자)·사이트(100자). 다른 회원의 닉네임이면 409. 세션의 이름·닉네임도 바꾼다 */
	public void updateProfile(MemberSessionVo user, String name, String nick, String site) {
		String n = required(name, NAME_MAX, "이름");
		String k = required(nick, NICK_MAX, "닉네임");
		String s = site == null ? "" : site.trim();
		if (s.length() > SITE_MAX) {
			throw ApiException.badRequest("사이트는 " + SITE_MAX + "자까지 쓸 수 있습니다.");
		}
		if (myInfoDQM.nickTaken(user.getWeUserIdx(), k) > 0) {
			throw ApiException.conflict("다른 회원이 쓰고 있는 닉네임입니다.");
		}
		weUserDEM.updateUser(user.getWeUserIdx(), n, k);
		weProfileDEM.updateSite(user.getWeUserIdx(), s);
		user.setWeUserName(n);
		user.setWeUserNick(k);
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

	/** 사진 저장: real/profile/{회원}/{새 이름}. 원본·작은 그림 칸을 같은 파일로 */
	public String savePhoto(int userIdx, String fileName, byte[] bytes) throws IOException {
		UploadedImage image = UploadedImage.check("사진", fileName, bytes);
		String dir = "/profile/" + userIdx + "/";
		String name = UUID.randomUUID().toString().replace("-", "") + "." + image.ext;
		Path target = Paths.get(TasWikiPaths.realRoot(), "profile", String.valueOf(userIdx), name);
		Files.createDirectories(target.getParent());
		Files.write(target, bytes);
		weProfileDEM.updatePhoto(userIdx, shortName(fileName), dir, name);
		return photoUrl(dir, name);
	}

	/** 기본 그림으로(파일은 남는다) */
	public void deletePhoto(int userIdx) {
		weProfileDEM.updatePhoto(userIdx, null, null, null);
	}

	/** WE_FILE_REAL_NAME VARCHAR(50) */
	static String shortName(String fileName) {
		String n = fileName == null ? "" : fileName;
		return n.length() <= 50 ? n : n.substring(n.length() - 50);
	}

	/** 옛 POST /user/password와 같은 규칙. 틀리면 400. 바꾸면 세션의 초기화 표시를 지운다(R-034) */
	public void changePassword(MemberSessionVo user, String currentPassword, String newPassword) throws Throwable {
		String current = currentPassword == null ? "" : currentPassword;
		String next = newPassword == null ? "" : newPassword;
		if (!passwordService.matches(current, loginService.getLoginPassword(user.getWeUserId()))) {
			throw ApiException.badRequest("현재 비밀번호가 올바르지 않습니다.");
		}
		if (!PasswordService.isValidNewPassword(next)) {
			throw ApiException.badRequest("새 비밀번호를 " + PasswordService.MIN_PASSWORD_LENGTH + "자 이상 입력하세요.");
		}
		if (next.equals(current)) {
			throw ApiException.badRequest("새 비밀번호는 현재 비밀번호와 달라야 합니다.");
		}
		if (loginService.updatePassword(user.getWeUserIdx(), passwordService.encode(next), "N") != 1) {
			throw ApiException.badRequest("비밀번호를 바꾸지 못했습니다. 다시 시도하세요.");
		}
		user.setWeUserPwdResetYn("N");
	}

	/** 비밀번호가 맞으면 탈퇴 처리(옛 /user/awayUser와 같은 처리). 틀리면 400. 로그아웃은 컨트롤러가 한다 */
	@Transactional(propagation = Propagation.NOT_SUPPORTED) // 옛 서비스가 프로그램 방식 트랜잭션을 스스로 연다(R-040)
	public void away(MemberSessionVo user, String password) throws Throwable {
		if (!passwordService.matches(password == null ? "" : password, loginService.getLoginPassword(user.getWeUserId()))) {
			throw ApiException.badRequest("비밀번호가 올바르지 않습니다.");
		}
		if (userProfileService.updateAwayUser(user.getWeUserIdx()) < 1) {
			throw ApiException.badRequest("탈퇴 처리하지 못했습니다. 다시 시도하세요.");
		}
	}

	@Transactional(readOnly = true)
	public Map<String, Object> spaceJoins(int userIdx) {
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("requests", myInfoDQM.joins(userIdx, "REQUEST"));
		data.put("invites", myInfoDQM.joins(userIdx, "INVITE"));
		return data;
	}

	/**
	 * 인맥 추가(POST /api/friends, 옛 WikiFunctionService.addUserFriend를 옮김). 결과 문장을 돌려준다(옛 응답과 같은 200 + 문장).
	 * 지운 인맥(N)이면 그 행을 다시 켠다(옛 로직은 다시 추가할 수 없었다, 40 검증에서 찾음). 포인트는 처음 추가할 때만(옛 동작).
	 */
	public String addFriend(int userIdx, Integer targetIdx) throws Throwable {
		if (targetIdx == null) {
			throw ApiException.badRequest("대상 회원이 없습니다.");
		}
		if (targetIdx.intValue() == userIdx) {
			return "본인을 관심인맥으로 추가할 수 없습니다.";
		}
		if (myInfoDQM.activeUser(targetIdx) == 0) {
			throw ApiException.notFound("회원을 찾을 수 없습니다.");
		}
		String useYn = myInfoDQM.friendRow(userIdx, targetIdx);
		if ("Y".equals(useYn)) {
			return "이미 관심인맥으로 등록되어 있습니다.";
		}
		if (useYn == null) {
			weAddFriendDEM.insertFriend(userIdx, targetIdx);
			commonService.updateUserPoint(targetIdx, WePoint.ADD_FRIEND.point);
		} else {
			weAddFriendDEM.reactivateFriend(userIdx, targetIdx);
		}
		return "관심인맥으로 등록했습니다.";
	}

	@Transactional(readOnly = true)
	public Map<String, Object> friends(int userIdx) {
		List<Map<String, Object>> toMe = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> row : myInfoDQM.friendsToMe(userIdx)) {
			Map<String, Object> item = new LinkedHashMap<String, Object>(row);
			Object m = item.get("mutual");
			item.put("mutual", m instanceof Number ? ((Number) m).intValue() != 0 : Boolean.TRUE.equals(m));
			toMe.add(item);
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("mine", myInfoDQM.myFriends(userIdx));
		data.put("toMe", toMe);
		return data;
	}
}
