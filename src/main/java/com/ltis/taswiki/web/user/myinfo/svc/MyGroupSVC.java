package com.ltis.taswiki.web.user.myinfo.svc;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import com.ltis.taswiki.web.user.myinfo.svc.impl.MyGroupSVCImpl;

/**
 * 그룹 관리자의 자기 그룹 회원 관리 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 MyGroupSVCImpl, 업무 로직은 MyGroupBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface MyGroupSVC {

	/** 내가 관리하는 사용 중인 그룹. 등급 3 아래면 빈 목록 */
	List<Map<String, Object>> groups(MemberSessionVo user);

	/** 그룹 회원(번호·닉네임·이름·넣은 날·그룹 관리자 여부). 아이디는 내보내지 않는다 */
	List<Map<String, Object>> members(MemberSessionVo user, int groupIdx);

	/** 돌려주는 값: 새로 넣은 회원 수 */
	int add(MemberSessionVo user, int groupIdx, List<Integer> userIdxs);

	/** 그룹 관리자 본인은 뺄 수 없다(400) */
	int remove(MemberSessionVo user, int groupIdx, List<Integer> userIdxs);
}
