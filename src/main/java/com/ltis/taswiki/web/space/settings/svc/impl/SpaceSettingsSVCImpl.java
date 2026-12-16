package com.ltis.taswiki.web.space.settings.svc.impl;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.space.settings.biz.SpaceSettingsBIZ;
import com.ltis.taswiki.web.space.settings.biz.dao.vo.SpaceForm;
import com.ltis.taswiki.web.space.settings.svc.SpaceSettingsSVC;

/**
 * 공간 만들기·설정·로고·가입 관리 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 SpaceSettingsBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class SpaceSettingsSVCImpl implements SpaceSettingsSVC {

	@Autowired
	private SpaceSettingsBIZ spaceSettingsBIZ;

	@Override
	public int create(int userIdx, SpaceForm form) {
		return spaceSettingsBIZ.create(userIdx, form);
	}

	@Override
	public void update(int userIdx, int spaceIdx, SpaceForm form) {
		spaceSettingsBIZ.update(userIdx, spaceIdx, form);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> settings(int spaceIdx) {
		return spaceSettingsBIZ.settings(spaceIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> groups() {
		return spaceSettingsBIZ.groups();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> users(String q) {
		return spaceSettingsBIZ.users(q);
	}

	@Override
	public String saveLogo(int spaceIdx, String fileName, byte[] bytes) throws IOException {
		return spaceSettingsBIZ.saveLogo(spaceIdx, fileName, bytes);
	}

	@Override
	public void deleteLogo(int spaceIdx) {
		spaceSettingsBIZ.deleteLogo(spaceIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> joins(int spaceIdx) {
		return spaceSettingsBIZ.joins(spaceIdx);
	}

	@Override
	public void decideJoin(int spaceIdx, int joinIdx, String action) {
		spaceSettingsBIZ.decideJoin(spaceIdx, joinIdx, action);
	}

	@Override
	public Map<String, Object> invite(int inviterIdx, int spaceIdx, List<Integer> userIdxs) {
		return spaceSettingsBIZ.invite(inviterIdx, spaceIdx, userIdxs);
	}
}
