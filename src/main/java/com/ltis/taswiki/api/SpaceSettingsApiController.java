package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.space.settings.svc.SpaceSettingsSVC;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.space.settings.biz.dao.vo.SpaceForm;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 공간 관리 API (36-space-manage-screens, R-019 9-2). 옛 화면 /space/form, /space/{공간}/form, /space/joinManage/{공간}과
 * 그 화면의 저장·초대·승인 주소를 대체한다. 만들기는 등급 3 이상(옛 만들기 화면의 보안 규칙), 나머지는 공간 관리 권한(R-043).
 */
@Controller
public class SpaceSettingsApiController {

	/** 공간을 만들 수 있는 최소 등급(보안 설정의 /space/form leastLevel(3)과 같다) */
	public static final int CREATE_GRADE = 3;

	@Autowired
	private SpaceSettingsSVC spaceSettingsSVC;

	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	@RequestMapping(value = "/api/spaces", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> create(@LoginUser MemberSessionVo loginUser, @RequestBody SpaceForm form) {
		ApiResponses.requireLogin(loginUser);
		if (loginUser.getWeGrade() == null || loginUser.getWeGrade() < CREATE_GRADE) {
			throw ApiException.forbidden();
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("spaceIdx", spaceSettingsSVC.create(loginUser.getWeUserIdx(), form));
		return ApiResponses.ok(data);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/settings", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> settings(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		requireManage(loginUser, spaceIdx);
		return ApiResponses.ok(spaceSettingsSVC.settings(spaceIdx));
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> update(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestBody SpaceForm form) throws Throwable {
		requireManage(loginUser, spaceIdx);
		spaceSettingsSVC.update(loginUser.getWeUserIdx(), spaceIdx, form);
		return ApiResponses.message("저장했습니다.");
	}

	/** 로고 올리기(multipart file). 토큰은 헤더로(R-026) */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/logo", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> uploadLogo(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestParam(value = "file", required = false) MultipartFile file) throws Throwable {
		requireManage(loginUser, spaceIdx);
		if (file == null || file.isEmpty()) {
			throw ApiException.badRequest("파일을 고르세요.");
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("logoUrl", spaceSettingsSVC.saveLogo(spaceIdx, file.getOriginalFilename(), file.getBytes()));
		return ApiResponses.ok(data);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/logo", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteLogo(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		requireManage(loginUser, spaceIdx);
		spaceSettingsSVC.deleteLogo(spaceIdx);
		return ApiResponses.message("기본 그림으로 바꿨습니다.");
	}

	/** 고를 수 있는 그룹 */
	@RequestMapping(value = "/api/space-members/groups", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> groups(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(spaceSettingsSVC.groups());
	}

	/** 회원 검색(닉네임·이름) */
	@RequestMapping(value = "/api/space-members/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> users(@LoginUser MemberSessionVo loginUser, @RequestParam(value = "q", required = false) String q) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(spaceSettingsSVC.users(q));
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/joins", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> joins(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		requireManage(loginUser, spaceIdx);
		return ApiResponses.ok(spaceSettingsSVC.joins(spaceIdx));
	}

	/** 가입 신청 승인·거절 {action: approve | reject} */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/joins/{joinIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> decide(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("joinIdx") Integer joinIdx, @RequestBody Map<String, Object> body) throws Throwable {
		requireManage(loginUser, spaceIdx);
		Object action = body == null ? null : body.get("action");
		spaceSettingsSVC.decideJoin(spaceIdx, joinIdx, action == null ? null : action.toString());
		return ApiResponses.message("approve".equals(action) ? "승인했습니다." : "거절했습니다.");
	}

	/** 초대 {userIdxs: [...]} → {invited, skipped} */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/invites", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> invite(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestBody InviteRequest body) throws Throwable {
		requireManage(loginUser, spaceIdx);
		return ApiResponses.ok(spaceSettingsSVC.invite(loginUser.getWeUserIdx(), spaceIdx, body == null ? null : body.getUserIdxs()));
	}

	private void requireManage(MemberSessionVo loginUser, Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireManage(loginUser, spaceIdx);
	}

	public static class InviteRequest {
		private List<Integer> userIdxs;

		public List<Integer> getUserIdxs() {
			return userIdxs;
		}

		public void setUserIdxs(List<Integer> userIdxs) {
			this.userIdxs = userIdxs;
		}
	}
}
