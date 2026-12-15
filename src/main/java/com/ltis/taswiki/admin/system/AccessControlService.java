package com.ltis.taswiki.admin.system;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Resource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.domain.WeAccessDEM;
import com.ltis.taswiki.web.wiki.common.service.RestrictIpService;

/**
 * 접근 제어(IP 차단) 관리 (46-admin-system-screens, R-019 9-4). 컨트롤러가 관리자인지 확인한 뒤 부른다.
 * IP는 표준 문자열(RestrictIpService.normalize)로 저장하고, 바꾸면 차단 판정용 목록(메모리)을 다시 읽는다.
 */
@Service("accessControlService")
@Transactional(rollbackFor = Throwable.class)
public class AccessControlService {

	private static final Logger logger = LoggerFactory.getLogger(AccessControlService.class);

	@Autowired
	private AdminSystemDQM adminSystemDQM;

	@Autowired
	private WeAccessDEM weAccessDEM;

	@Resource(name = "restrictIpService")
	private RestrictIpService restrictIpService;

	/** 목록과, 관리자가 지금 접속한 주소(서버가 판정에 쓰는 값) */
	@Transactional(readOnly = true)
	public Map<String, Object> list(String currentIp) {
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("currentIp", RestrictIpService.normalize(currentIp));
		data.put("items", adminSystemDQM.accessList());
		return data;
	}

	public void add(String ip, String currentIp, int adminIdx) {
		String target = RestrictIpService.normalize(ip == null ? null : ip.trim());
		if (target == null) {
			throw ApiException.badRequest("IPv4 또는 IPv6 주소를 입력하세요.");
		}
		if (target.equals(RestrictIpService.normalize(currentIp))) {
			throw ApiException.badRequest("지금 접속한 주소는 막을 수 없습니다.");
		}
		Map<String, Object> row = adminSystemDQM.accessByIp(target);
		if (row != null && "Y".equals(row.get("useYn"))) {
			throw ApiException.conflict("이미 막은 주소입니다.");
		}
		if (row != null) {
			weAccessDEM.setAccessUse(((Number) row.get("accessIdx")).intValue(), "Y", adminIdx);
		} else {
			weAccessDEM.insertAccess(target, adminIdx);
		}
		restrictIpService.reload();
		logger.info("접근 제어 IP 추가: {}, 처리자 {}", target, adminIdx);
	}

	/** 사용 안 함으로(이력은 남는다) */
	public void remove(int accessIdx, int adminIdx) {
		Map<String, Object> row = adminSystemDQM.access(accessIdx);
		if (row == null || !"Y".equals(row.get("useYn"))) {
			throw ApiException.notFound("차단 주소가 없습니다.");
		}
		weAccessDEM.setAccessUse(accessIdx, "N", adminIdx);
		restrictIpService.reload();
		logger.info("접근 제어 IP 해제: {}, 처리자 {}", row.get("ip"), adminIdx);
	}
}
