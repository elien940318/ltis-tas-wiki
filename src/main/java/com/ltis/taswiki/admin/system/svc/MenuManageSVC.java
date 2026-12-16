package com.ltis.taswiki.admin.system.svc;

import java.util.List;
import java.util.Map;
import com.ltis.taswiki.admin.system.svc.impl.MenuManageSVCImpl;

/**
 * 헤더 메뉴 조회·관리 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 MenuManageSVCImpl, 업무 로직은 MenuManageBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface MenuManageSVC {

	/** React 헤더: 사용 중이고 등급으로 볼 수 있는 맨 위 메뉴와 하위 메뉴. 안전하지 않은 주소는 null */
	List<Map<String, Object>> headerMenus(int grade);

	/** 관리 화면: 모든 헤더 메뉴(숨긴 것 포함) */
	List<Map<String, Object>> allMenus();

	/** 부모가 없으면 맨 위(M), 부모가 맨 위 메뉴면 하위(C) */
	int create(Integer parentIdx, String name, String url, Integer orderIdx, Integer accessLevel, String useYn);

	void update(int menuIdx, String name, String url, Integer orderIdx, Integer accessLevel, String useYn);

	/** 하위 메뉴가 있으면 지울 수 없다(먼저 지우거나 숨긴다) */
	void delete(int menuIdx);
}
