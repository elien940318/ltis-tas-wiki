package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.user.myinfo.svc.MyGroupSVC;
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

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 내 그룹 API (82, R-083): 그룹 관리자가 자기 그룹의 회원을 보고 넣고 뺀다. 그룹 관리자 확인은 MyGroupBIZ가 한다(회원 번호는 세션).
 */
@Controller
public class MyGroupApiController {

	@Autowired
	private MyGroupSVC myGroupSVC;

	/** 내가 관리하는 그룹(등급 3 아래면 빈 목록) */
	@RequestMapping(value = "/api/me/groups", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> groups(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(myGroupSVC.groups(loginUser));
	}

	@RequestMapping(value = "/api/me/groups/{groupIdx}/users", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> members(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") int groupIdx) {
		ApiResponses.requireLogin(loginUser);
		return ApiResponses.ok(myGroupSVC.members(loginUser, groupIdx));
	}

	/** 그룹에 회원 넣기. data: {added: 새로 넣은 회원 수} */
	@RequestMapping(value = "/api/me/groups/{groupIdx}/users", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> add(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") int groupIdx,
			@RequestBody UsersRequest request) {
		ApiResponses.requireLogin(loginUser);
		int added = myGroupSVC.add(loginUser, groupIdx, request == null ? null : request.getUserIdxs());
		return ApiResponses.ok(Collections.singletonMap("added", added));
	}

	/** 그룹에서 회원 빼기. userIdxs: 쉼표로 구분한 회원 번호 */
	@RequestMapping(value = "/api/me/groups/{groupIdx}/users", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> remove(@LoginUser MemberSessionVo loginUser, @PathVariable("groupIdx") int groupIdx,
			@RequestParam(value = "userIdxs", required = false) String userIdxs) {
		ApiResponses.requireLogin(loginUser);
		myGroupSVC.remove(loginUser, groupIdx, ids(userIdxs));
		return ApiResponses.message("뺐습니다.");
	}

	static List<Integer> ids(String text) {
		List<Integer> ids = new ArrayList<Integer>();
		if (text == null) {
			return ids;
		}
		for (String part : text.split(",")) {
			String p = part.trim();
			if (p.isEmpty()) {
				continue;
			}
			try {
				ids.add(Integer.valueOf(p));
			} catch (NumberFormatException e) {
				throw ApiException.badRequest("회원 번호가 올바르지 않습니다.");
			}
		}
		return ids;
	}

	public static class UsersRequest {
		private List<Integer> userIdxs;

		public List<Integer> getUserIdxs() {
			return userIdxs;
		}

		public void setUserIdxs(List<Integer> userIdxs) {
			this.userIdxs = userIdxs;
		}
	}
}
