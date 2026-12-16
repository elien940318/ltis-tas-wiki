package com.ltis.taswiki.admin.member.svc;

import java.util.List;
import java.util.Map;
import com.ltis.taswiki.admin.member.svc.impl.AdminMemberSVCImpl;

/**
 * 관리자 회원·그룹 관리 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 AdminMemberSVCImpl, 업무 로직은 AdminMemberBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface AdminMemberSVC {

	List<Map<String, Object>> users(String q, Integer grade, Integer groupIdx, String status);

	/** 회원 상세: 목록 칸 + 이메일 + 가입 그룹 */
	Map<String, Object> user(int userIdx);

	void updateProfile(int userIdx, Integer grade, String techYn, Integer point, int adminIdx);

	/** 승인 대기 회원을 승인하고 기본 그룹(1번)에 넣는다 (R-033, R-038) */
	void approve(int userIdx, int adminIdx);

	/**
	 * 비밀번호 초기화: 임시 비밀번호를 돌려주고 다음 로그인 때 바꾸게 한다 (R-034, R-018).
	 * 임시 비밀번호는 저장·로그하지 않는다. 로그는 대상·처리자 번호만.
	 */
	String resetPassword(int userIdx, int adminIdx) throws Throwable;

	List<Map<String, Object>> groups();

	List<Map<String, Object>> managers();

	int createGroup(String name, String type, String info, Integer ownerIdx, int adminIdx);

	void updateGroup(int groupIdx, String name, String type, String info, Integer ownerIdx, int adminIdx);

	/** 그룹과 그룹 회원을 사용 안 함으로. 기본 그룹은 지울 수 없다 */
	void deleteGroup(int groupIdx, int adminIdx);

	List<Map<String, Object>> groupUsers(int groupIdx);

	/** 회원을 그룹에 넣는다. 돌려주는 값: 새로 넣은 회원 수(이미 있던 회원은 그대로) */
	int addGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx);

	int removeGroupUsers(int groupIdx, List<Integer> userIdxs, int adminIdx);
}
