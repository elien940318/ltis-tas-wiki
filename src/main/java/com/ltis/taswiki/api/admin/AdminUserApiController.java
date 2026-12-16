package com.ltis.taswiki.api.admin;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.admin.member.svc.AdminMemberSVC;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;


import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 관리자 회원·그룹 관리 (R-022: DWR 대체. 45-admin-member-screens: React 화면용 camelCase 응답으로 다시 만듦).
 * 모두 관리자(등급 9)만. 처리한 관리자 번호는 화면 값이 아니라 로그인 세션에서 가져온다.
 */
@Controller
public class AdminUserApiController {

	@Autowired
	private AdminMemberSVC adminMemberSVC;

	// ---- 회원 ----

	/** 회원 목록. status: all(탈퇴 제외, 기본)·pending(승인 대기)·away(탈퇴) */
	@RequestMapping(value = "/api/admin/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> users(@LoginUser MemberSessionVo loginUser,
			@RequestParam(value = "q", required = false) String q,
			@RequestParam(value = "grade", required = false) Integer grade,
			@RequestParam(value = "groupIdx", required = false) Integer groupIdx,
			@RequestParam(value = "status", required = false) String status) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMemberSVC.users(q, grade, groupIdx, status));
	}

	@RequestMapping(value = "/api/admin/users/{userIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> user(@LoginUser MemberSessionVo loginUser, @PathVariable("userIdx") int userIdx) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMemberSVC.user(userIdx));
	}

	/** 등급·전문사용자·포인트 수정 */
	@RequestMapping(value = "/api/admin/users/{userIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateUser(@LoginUser MemberSessionVo loginUser, @PathVariable("userIdx") int userIdx,
			@RequestBody ProfileRequest request) {
		ApiResponses.requireAdmin(loginUser);
		adminMemberSVC.updateProfile(userIdx, request.getGrade(), request.getTechYn(), request.getPoint(), loginUser.getWeUserIdx());
		return ApiResponses.message("저장했습니다.");
	}

	@RequestMapping(value = "/api/admin/users/{userIdx}/approve", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> approve(@LoginUser MemberSessionVo loginUser, @PathVariable("userIdx") int userIdx) {
		ApiResponses.requireAdmin(loginUser);
		adminMemberSVC.approve(userIdx, loginUser.getWeUserIdx());
		return ApiResponses.message("승인했습니다.");
	}

	/** 비밀번호 초기화. data: {tempPassword} (화면에 한 번만 보여 준다) */
	@RequestMapping(value = "/api/admin/users/{userIdx}/password-reset", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> resetPassword(@LoginUser MemberSessionVo loginUser, @PathVariable("userIdx") int userIdx)
			throws Throwable {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(Collections.singletonMap("tempPassword", adminMemberSVC.resetPassword(userIdx, loginUser.getWeUserIdx())));
	}

	// ---- 그룹 ----

	@RequestMapping(value = "/api/admin/groups", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> groups(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMemberSVC.groups());
	}

	/** 그룹 관리자로 고를 수 있는 회원(등급 3 이상) */
	@RequestMapping(value = "/api/admin/groups/managers", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> managers(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMemberSVC.managers());
	}

	/** 그룹 만들기. data: {groupIdx} */
	@RequestMapping(value = "/api/admin/groups", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> createGroup(@LoginUser MemberSessionVo loginUser, @RequestBody GroupRequest request) {
		ApiResponses.requireAdmin(loginUser);
		int groupIdx = adminMemberSVC.createGroup(request.getName(), request.getType(), request.getInfo(), request.getOwnerIdx(),
				loginUser.getWeUserIdx());
		return ApiResponses.ok(Collections.singletonMap("groupIdx", groupIdx));
	}

	@RequestMapping(value = "/api/admin/groups/{groupIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateGroup(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") int groupIdx,
			@RequestBody GroupRequest request) {
		ApiResponses.requireAdmin(loginUser);
		adminMemberSVC.updateGroup(groupIdx, request.getName(), request.getType(), request.getInfo(), request.getOwnerIdx(),
				loginUser.getWeUserIdx());
		return ApiResponses.message("저장했습니다.");
	}

	/** 그룹 삭제(그룹 회원도 사용 안 함으로). 기본 그룹은 400 */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteGroup(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") int groupIdx) {
		ApiResponses.requireAdmin(loginUser);
		adminMemberSVC.deleteGroup(groupIdx, loginUser.getWeUserIdx());
		return ApiResponses.message("지웠습니다.");
	}

	@RequestMapping(value = "/api/admin/groups/{groupIdx}/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> groupUsers(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") int groupIdx) {
		ApiResponses.requireAdmin(loginUser);
		return ApiResponses.ok(adminMemberSVC.groupUsers(groupIdx));
	}

	/** 그룹에 회원 넣기. data: {added: 새로 넣은 회원 수} */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}/users", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> addGroupUsers(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") int groupIdx,
			@RequestBody GroupUsersRequest request) {
		ApiResponses.requireAdmin(loginUser);
		int added = adminMemberSVC.addGroupUsers(groupIdx, request.getUserIdxs(), loginUser.getWeUserIdx());
		return ApiResponses.ok(Collections.singletonMap("added", added));
	}

	/** 그룹에서 회원 빼기. userIdxs: 쉼표로 구분한 회원 번호 */
	@RequestMapping(value = "/api/admin/groups/{groupIdx}/users", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> removeGroupUsers(@LoginUser MemberSessionVo loginUser,
			@PathVariable("groupIdx") int groupIdx, @RequestParam("userIdxs") String userIdxs) {
		ApiResponses.requireAdmin(loginUser);
		List<Integer> ids = new ArrayList<Integer>();
		for (String id : AdminApiSupport.idList(userIdxs).split(",")) {
			ids.add(Integer.valueOf(id));
		}
		adminMemberSVC.removeGroupUsers(groupIdx, ids, loginUser.getWeUserIdx());
		return ApiResponses.message("뺐습니다.");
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

	public static class GroupUsersRequest {
		private List<Integer> userIdxs;

		public List<Integer> getUserIdxs() {
			return userIdxs;
		}

		public void setUserIdxs(List<Integer> userIdxs) {
			this.userIdxs = userIdxs;
		}
	}
}
