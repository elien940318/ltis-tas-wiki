package com.ltis.taswiki.admin.system.svc.impl;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.admin.system.biz.MenuManageBIZ;
import com.ltis.taswiki.admin.system.svc.MenuManageSVC;

/**
 * 헤더 메뉴 조회·관리 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 MenuManageBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class MenuManageSVCImpl implements MenuManageSVC {

	@Autowired
	private MenuManageBIZ menuManageBIZ;

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> headerMenus(int grade) {
		return menuManageBIZ.headerMenus(grade);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> allMenus() {
		return menuManageBIZ.allMenus();
	}

	@Override
	public int create(Integer parentIdx, String name, String url, Integer orderIdx, Integer accessLevel, String useYn) {
		return menuManageBIZ.create(parentIdx, name, url, orderIdx, accessLevel, useYn);
	}

	@Override
	public void update(int menuIdx, String name, String url, Integer orderIdx, Integer accessLevel, String useYn) {
		menuManageBIZ.update(menuIdx, name, url, orderIdx, accessLevel, useYn);
	}

	@Override
	public void delete(int menuIdx) {
		menuManageBIZ.delete(menuIdx);
	}
}
