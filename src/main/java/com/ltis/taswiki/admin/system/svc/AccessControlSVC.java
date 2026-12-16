package com.ltis.taswiki.admin.system.svc;

import java.util.Map;
import com.ltis.taswiki.admin.system.svc.impl.AccessControlSVCImpl;

/**
 * 접근 제어(IP 차단) 관리 서비스(R-091 90). 컨트롤러는 이 인터페이스만 부르고, 트랜잭션은 AccessControlSVCImpl, 업무 로직은 AccessControlBIZ에 있다.
 * 회원 번호는 로그인 세션에서 꺼내 따로 인자로 넘긴다(R-022).
 */
public interface AccessControlSVC {

	/** 목록과, 관리자가 지금 접속한 주소(서버가 판정에 쓰는 값) */
	Map<String, Object> list(String currentIp);

	void add(String ip, String currentIp, int adminIdx);

	/** 사용 안 함으로(이력은 남는다) */
	void remove(int accessIdx, int adminIdx);
}
