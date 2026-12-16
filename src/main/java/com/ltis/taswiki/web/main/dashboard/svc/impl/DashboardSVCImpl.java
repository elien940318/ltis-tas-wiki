package com.ltis.taswiki.web.main.dashboard.svc.impl;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.main.dashboard.biz.DashboardBIZ;
import com.ltis.taswiki.web.main.dashboard.svc.DashboardSVC;

/**
 * 대시보드 서비스 구현(R-091 88). 트랜잭션 경계(읽기 전용)이고 업무 로직은 DashboardBIZ에 맡긴다.
 */
@Service
@Transactional(readOnly = true)
public class DashboardSVCImpl implements DashboardSVC {

	@Autowired
	private DashboardBIZ dashboardBIZ;

	@Override
	public Map<String, Object> getSummary(int viewerIdx) {
		return dashboardBIZ.getSummary(viewerIdx);
	}

	@Override
	public Map<String, Object> getSection(int viewerIdx, String section, Integer page) {
		return dashboardBIZ.getSection(viewerIdx, section, page);
	}
}
