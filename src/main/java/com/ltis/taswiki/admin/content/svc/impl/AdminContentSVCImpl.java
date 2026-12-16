package com.ltis.taswiki.admin.content.svc.impl;

import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.admin.content.biz.AdminContentBIZ;
import com.ltis.taswiki.admin.content.svc.AdminContentSVC;

/**
 * 관리자 첫 화면·콘텐츠 관리 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 AdminContentBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class AdminContentSVCImpl implements AdminContentSVC {

	@Autowired
	private AdminContentBIZ adminContentBIZ;

	@Override
	public void deleteKeyword(int tagIdx, int byUser) throws Throwable {
		adminContentBIZ.deleteKeyword(tagIdx, byUser);
	}

	@Override
	public void deleteSpace(int spaceIdx, int byUser) throws Throwable {
		adminContentBIZ.deleteSpace(spaceIdx, byUser);
	}

	@Override
	public void deleteWikis(List<Integer> wikiIdxs, int byUser) throws Throwable {
		adminContentBIZ.deleteWikis(wikiIdxs, byUser);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> keywords(int page) {
		return adminContentBIZ.keywords(page);
	}

	@Override
	public Map<String, Object> overview(HttpServletRequest request) {
		return adminContentBIZ.overview(request);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> post(int postIdx) {
		return adminContentBIZ.post(postIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> posts(Integer spaceIdx, String author, String title, String text) {
		return adminContentBIZ.posts(spaceIdx, author, title, text);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> space(int spaceIdx) {
		return adminContentBIZ.space(spaceIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> spaceNames() {
		return adminContentBIZ.spaceNames();
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> spaces(String q, Integer adminIdx) {
		return adminContentBIZ.spaces(q, adminIdx);
	}

	@Override
	public void updateSpace(int spaceIdx, String name, String description, Integer adminIdx, String exposed, int byUser) throws Throwable {
		adminContentBIZ.updateSpace(spaceIdx, name, description, adminIdx, exposed, byUser);
	}

	@Override
	public void updateWikiStatus(int wikiIdx, String status, int byUser) throws Throwable {
		adminContentBIZ.updateWikiStatus(wikiIdx, status, byUser);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> wikis(String author, String title, String text, String space, String protect, boolean deleted) {
		return adminContentBIZ.wikis(author, title, text, space, protect, deleted);
	}
}
