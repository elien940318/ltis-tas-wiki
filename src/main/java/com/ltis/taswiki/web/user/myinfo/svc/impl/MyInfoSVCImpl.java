package com.ltis.taswiki.web.user.myinfo.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.io.IOException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.user.myinfo.biz.MyInfoBIZ;
import com.ltis.taswiki.web.user.myinfo.svc.MyInfoSVC;

/**
 * 내 정보 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 MyInfoBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class MyInfoSVCImpl implements MyInfoSVC {

	@Autowired
	private MyInfoBIZ myInfoBIZ;

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> profile(int userIdx) {
		return myInfoBIZ.profile(userIdx);
	}

	@Override
	public void updateProfile(MemberSessionVo user, String name, String nick, String site) {
		myInfoBIZ.updateProfile(user, name, nick, site);
	}

	@Override
	public String savePhoto(int userIdx, String fileName, byte[] bytes) throws IOException {
		return myInfoBIZ.savePhoto(userIdx, fileName, bytes);
	}

	@Override
	public void deletePhoto(int userIdx) {
		myInfoBIZ.deletePhoto(userIdx);
	}

	@Override
	public void changePassword(MemberSessionVo user, String currentPassword, String newPassword) throws Throwable {
		myInfoBIZ.changePassword(user, currentPassword, newPassword);
	}

	@Override
	public void away(MemberSessionVo user, String password) throws Throwable {
		myInfoBIZ.away(user, password);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> spaceJoins(int userIdx) {
		return myInfoBIZ.spaceJoins(userIdx);
	}

	@Override
	public String addFriend(int userIdx, Integer targetIdx) throws Throwable {
		return myInfoBIZ.addFriend(userIdx, targetIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> friends(int userIdx) {
		return myInfoBIZ.friends(userIdx);
	}
}
