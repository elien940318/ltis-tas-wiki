package com.ltis.taswiki.admin.system.svc.impl;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.admin.system.biz.AccessControlBIZ;
import com.ltis.taswiki.admin.system.svc.AccessControlSVC;

/**
 * 접근 제어(IP 차단) 관리 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 AccessControlBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class AccessControlSVCImpl implements AccessControlSVC {

	@Autowired
	private AccessControlBIZ accessControlBIZ;

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> list(String currentIp) {
		return accessControlBIZ.list(currentIp);
	}

	@Override
	public void add(String ip, String currentIp, int adminIdx) {
		accessControlBIZ.add(ip, currentIp, adminIdx);
	}

	@Override
	public void remove(int accessIdx, int adminIdx) {
		accessControlBIZ.remove(accessIdx, adminIdx);
	}
}
