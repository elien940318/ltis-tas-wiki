package com.ltis.taswiki.web.space.board.svc.impl;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ltis.taswiki.web.space.board.biz.SpaceBoardBIZ;
import com.ltis.taswiki.web.space.board.biz.dao.vo.PostForm;
import com.ltis.taswiki.web.space.board.svc.SpaceBoardSVC;

/**
 * 공간 게시판 서비스 구현(R-091 90). 트랜잭션 경계이고 업무 로직은 SpaceBoardBIZ에 맡긴다.
 */
@Service
@Transactional(rollbackFor = Throwable.class)
public class SpaceBoardSVCImpl implements SpaceBoardSVC {

	@Autowired
	private SpaceBoardBIZ spaceBoardBIZ;

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> page(int spaceIdx, Integer page, Integer size) {
		return spaceBoardBIZ.page(spaceIdx, page, size);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> post(int spaceIdx, int postIdx) {
		return spaceBoardBIZ.post(spaceIdx, postIdx);
	}

	@Override
	public int create(MemberSessionVo user, int spaceIdx, PostForm form, String ip) {
		return spaceBoardBIZ.create(user, spaceIdx, form, ip);
	}

	@Override
	public void update(MemberSessionVo user, int spaceIdx, int postIdx, PostForm form) {
		spaceBoardBIZ.update(user, spaceIdx, postIdx, form);
	}

	@Override
	public void delete(MemberSessionVo user, int spaceIdx, int postIdx) {
		spaceBoardBIZ.delete(user, spaceIdx, postIdx);
	}

	@Override
	public void addHit(int spaceIdx, int postIdx) {
		spaceBoardBIZ.addHit(spaceIdx, postIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Map<String, Object>> comments(int postIdx) {
		return spaceBoardBIZ.comments(postIdx);
	}

	@Override
	@Transactional(readOnly = true)
	public Integer commentAuthor(int postIdx, int commentIdx) {
		return spaceBoardBIZ.commentAuthor(postIdx, commentIdx);
	}

	@Override
	public void createComment(MemberSessionVo user, int postIdx, String text, String ip) {
		spaceBoardBIZ.createComment(user, postIdx, text, ip);
	}

	@Override
	public void updateComment(int postIdx, int commentIdx, String text) {
		spaceBoardBIZ.updateComment(postIdx, commentIdx, text);
	}

	@Override
	public void deleteComment(int postIdx, int commentIdx) {
		spaceBoardBIZ.deleteComment(postIdx, commentIdx);
	}
}
