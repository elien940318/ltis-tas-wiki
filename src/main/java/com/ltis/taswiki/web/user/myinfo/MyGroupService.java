package com.ltis.taswiki.web.user.myinfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ltis.taswiki.admin.member.AdminMemberDQM;
import com.ltis.taswiki.admin.member.AdminMemberService;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * 그룹 관리자가 자기 그룹의 회원을 넣고 뺀다 (82, R-083). 사용 중인 그룹의 그룹 관리자(WE_GROUP_OWNER)가 본인이고 등급 3 이상일 때만.
 * 넣기·빼기·목록은 관리자 화면과 같은 AdminMemberService 메서드를 그룹 관리자 확인 뒤에 부른다. 그룹 만들기·지우기·관리자 바꾸기는 관리자만.
 */
@Service("myGroupService")
@Transactional(rollbackFor = Throwable.class)
public class MyGroupService {

	/** 그룹 관리자로 다룰 수 있는 최소 등급(그룹관리자). 관리자 화면도 그룹 관리자를 등급 3 이상에서 고른다 */
	public static final int MANAGER_GRADE = 3;

	@Autowired
	private AdminMemberDQM adminMemberDQM;

	@Resource(name = "adminMemberService")
	private AdminMemberService adminMemberService;

	/** 내가 관리하는 사용 중인 그룹. 등급 3 아래면 빈 목록 */
	@Transactional(readOnly = true)
	public List<Map<String, Object>> groups(MemberSessionVo user) {
		if (!isManagerGrade(user)) {
			return Collections.emptyList();
		}
		return adminMemberDQM.ownedGroups(user.getWeUserIdx());
	}

	/** 그룹 회원(번호·닉네임·이름·넣은 날·그룹 관리자 여부). 아이디는 내보내지 않는다 */
	@Transactional(readOnly = true)
	public List<Map<String, Object>> members(MemberSessionVo user, int groupIdx) {
		Map<String, Object> group = requireOwned(user, groupIdx);
		Object ownerIdx = group.get("ownerIdx");
		List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> m : adminMemberService.groupUsers(groupIdx)) {
			Map<String, Object> row = new LinkedHashMap<String, Object>();
			row.put("userIdx", m.get("userIdx"));
			row.put("nick", m.get("nick"));
			row.put("name", m.get("name"));
			row.put("addedAt", m.get("addedAt"));
			row.put("manager", sameUser(m.get("userIdx"), ownerIdx));
			rows.add(row);
		}
		return rows;
	}

	/** 돌려주는 값: 새로 넣은 회원 수 */
	public int add(MemberSessionVo user, int groupIdx, List<Integer> userIdxs) {
		requireOwned(user, groupIdx);
		return adminMemberService.addGroupUsers(groupIdx, userIdxs, user.getWeUserIdx());
	}

	/** 그룹 관리자 본인은 뺄 수 없다(400) */
	public int remove(MemberSessionVo user, int groupIdx, List<Integer> userIdxs) {
		Map<String, Object> group = requireOwned(user, groupIdx);
		if (userIdxs != null) {
			for (Integer i : userIdxs) {
				if (i != null && sameUser(i, group.get("ownerIdx"))) {
					throw ApiException.badRequest("그룹 관리자는 뺄 수 없습니다.");
				}
			}
		}
		return adminMemberService.removeGroupUsers(groupIdx, userIdxs, user.getWeUserIdx());
	}

	/** 그룹 관리자 본인이고 등급 3 이상인지 */
	public static boolean canManage(MemberSessionVo user, Object ownerIdx) {
		return isManagerGrade(user) && sameUser(user.getWeUserIdx(), ownerIdx);
	}

	static boolean isManagerGrade(MemberSessionVo user) {
		return user != null && user.getWeUserIdx() != null && user.getWeGrade() != null && user.getWeGrade() >= MANAGER_GRADE;
	}

	private Map<String, Object> requireOwned(MemberSessionVo user, int groupIdx) {
		Map<String, Object> group = adminMemberDQM.group(groupIdx);
		if (group == null) {
			throw ApiException.notFound("그룹이 없습니다.");
		}
		if (!canManage(user, group.get("ownerIdx"))) {
			throw ApiException.forbidden();
		}
		return group;
	}

	private static boolean sameUser(Object a, Object b) {
		return a instanceof Number && b instanceof Number && ((Number) a).intValue() == ((Number) b).intValue();
	}
}
