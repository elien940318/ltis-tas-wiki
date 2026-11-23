package com.ltis.taswiki.api.admin;

import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.admin.service.AdminGroupService;
import com.ltis.taswiki.admin.service.AdminUserService;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.api.UserSummaryVo;
import com.ltis.taswiki.web.domain.WeUser;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;

/**
 * 관리자 그룹·회원 관리 (R-022: DWR AdminGroupService·AdminUserService 대체). 모두 관리자(등급 9)만.
 * 처리한 관리자 번호는 화면 값이 아니라 로그인 세션에서 가져온다.
 */
@Controller
public class AdminUserApiController {

	@Resource(name = "adminGroupService")
	private AdminGroupService adminGroupService;

	@Resource(name = "adminUserService")
	private AdminUserService adminUserService;

	@Resource(name = "commonService")
	private CommonService commonService;

	/** 회원 선택 창용 목록 (승인된 회원, 비밀번호 정보 제외) */
	@RequestMapping(value = "/api/admin/users/search", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> searchUsers(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "nick", required = false) String nick,
			@RequestParam(value = "email", required = false) String email,
			@RequestParam(value = "name", required = false) String name) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(UserSummaryVo.of(commonService.getWeUserList(loginUser.getWeUserIdx(), nick, email, name)));
	}

	/** 등급 3 이상 회원 (그룹·공간 관리자 선택용) */
	@RequestMapping(value = "/api/admin/users/managers", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> managers(@LoginUser MemberSessionVo loginUser) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(UserSummaryVo.of(adminGroupService.getWeAdminList()));
	}

	/** 회원 관리 목록: grade 또는 groupIdx로 거른다 */
	@RequestMapping(value = "/api/admin/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> users(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "grade", required = false) Integer grade,
			@RequestParam(value = "groupIdx", required = false) Integer groupIdx) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		if (grade != null) {
			return ApiResponses.ok(adminUserService.getUserListByGrade(grade));
		}
		if (groupIdx != null) {
			return ApiResponses.ok(adminUserService.getUserListByGroup(groupIdx));
		}
		// 화면에서 "선택하세요"를 고르면 둘 다 비어 온다. 예전(DWR)처럼 빈 목록으로 응답한다
		return ApiResponses.ok(new java.util.ArrayList<Object>());
	}

	/** 회원 상세: [회원 요약, 프로필, attrId, 가입한 그룹 목록] (승인 대기 회원 포함) */
	@RequestMapping(value = "/api/admin/users/{userIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> userDetail(@LoginUser MemberSessionVo loginUser, @PathVariable("userIdx") Integer userIdx,
			@RequestParam(value = "attrId", required = false) String attrId) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		Object[] detail = adminGroupService.getUserProfileInfo(userIdx, attrId);
		if (detail[0] == null) {
			throw ApiException.notFound("회원이 없습니다.");
		}
		detail[0] = UserSummaryVo.of((WeUser) detail[0]);
		return ApiResponses.ok(detail);
	}

	/** 회원 등급·전문가 여부·포인트 수정. data: 바뀐 행 수 */
	@RequestMapping(value = "/api/admin/users/{userIdx}/profile", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateProfile(@LoginUser MemberSessionVo loginUser, @PathVariable("userIdx") Integer userIdx,
			@RequestBody ProfileRequest request) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		if (request.getGrade() == null || request.getPoint() == null) {
			throw ApiException.badRequest("등급과 포인트를 입력하세요.");
		}
		return ApiResponses.ok(adminGroupService.updateUserProfileInfo(userIdx, request.getGrade(), request.getTechYn(),
				request.getPoint()));
	}

	/** 그룹 정보: [그룹, 그룹 관리자 요약] */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> group(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") Integer groupIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		Object[] info = adminGroupService.getGroupInfo(groupIdx);
		if (info[0] == null) {
			throw ApiException.notFound("그룹이 없습니다.");
		}
		info[1] = info[1] == null ? null : UserSummaryVo.of((WeUser) info[1]);
		return ApiResponses.ok(info);
	}

	/** 그룹 만들기. data: {rtnResult: 만든 그룹 번호(실패 0), rtnStatus, rtnMsg} */
	@RequestMapping(value = "/api/admin/groups", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> createGroup(@LoginUser MemberSessionVo loginUser, @RequestBody GroupRequest request)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		request.validate();
		return ApiResponses.ok(adminGroupService.createGroup(request.getName(), request.getType(), request.getInfo(),
				String.valueOf(request.getOwnerIdx()), String.valueOf(loginUser.getWeUserIdx())));
	}

	/** 그룹 수정. data: {rtnResult: 1 성공, 0·-1 실패, ...} */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateGroup(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") Integer groupIdx,
			@RequestBody GroupRequest request) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		request.validate();
		return ApiResponses.ok(adminGroupService.updateGroup(groupIdx, request.getName(), request.getType(),
				request.getInfo(), String.valueOf(request.getOwnerIdx()), String.valueOf(loginUser.getWeUserIdx())));
	}

	/** 그룹 삭제 (소속 회원도 사용 안 함으로) */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteGroup(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") Integer groupIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminGroupService.deleteGroup(groupIdx, loginUser.getWeUserIdx()));
	}

	/** 그룹 소속 회원 목록 */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> groupUsers(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") Integer groupIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminGroupService.getGroupUserList(groupIdx));
	}

	/** 그룹에서 회원 빼기. userIdxs: 쉼표로 구분한 회원 번호 */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}/users", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> removeGroupUsers(@LoginUser MemberSessionVo loginUser,
			@PathVariable("groupIdx") Integer groupIdx, @RequestParam("userIdxs") String userIdxs) throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminGroupService.removeGroupUsers(groupIdx, AdminApiSupport.idList(userIdxs),
				loginUser.getWeUserIdx()));
	}

	public static class ProfileRequest {
		private Integer grade;
		private String techYn;
		private Integer point;

		public Integer getGrade() {
			return grade;
		}

		public void setGrade(Integer grade) {
			this.grade = grade;
		}

		public String getTechYn() {
			return techYn;
		}

		public void setTechYn(String techYn) {
			this.techYn = techYn;
		}

		public Integer getPoint() {
			return point;
		}

		public void setPoint(Integer point) {
			this.point = point;
		}
	}

	public static class GroupRequest {
		private String name;
		private String type;
		private String info;
		private Integer ownerIdx;

		void validate() {
			if (name == null || name.trim().length() == 0 || ownerIdx == null) {
				throw ApiException.badRequest("그룹 이름과 그룹 관리자를 입력하세요.");
			}
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getType() {
			return type;
		}

		public void setType(String type) {
			this.type = type;
		}

		public String getInfo() {
			return info;
		}

		public void setInfo(String info) {
			this.info = info;
		}

		public Integer getOwnerIdx() {
			return ownerIdx;
		}

		public void setOwnerIdx(Integer ownerIdx) {
			this.ownerIdx = ownerIdx;
		}
	}
}
