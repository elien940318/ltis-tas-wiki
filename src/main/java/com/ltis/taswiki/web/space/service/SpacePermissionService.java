package com.ltis.taswiki.web.space.service;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.ltis.taswiki.framework.exception.ResourceNotFoundException;
import com.ltis.taswiki.framework.exception.SpaceAccessDeniedException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.AuthorityType;
import com.ltis.taswiki.web.common.biz.dao.vo.WeBbs;
import com.ltis.taswiki.web.common.biz.dao.vo.WeFile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiFile;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpaceJoin;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWiki;
import com.ltis.taswiki.web.space.biz.dao.SpaceDQM;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 공간 권한의 서버 판정 (R-043, sdd/02_plan/09_security/23-space-permission.md).
 * 전에는 화면 메뉴의 AJAX에서만 검사해서, 주소를 알면 권한 없는 공간의 위키를 보고 고칠 수 있었다.
 *
 * - 관리(공간 설정·가입 관리·초대): 등급 9, 개설자
 * - 수정(위키 작성·수정·삭제, 첨부 삭제, 리비전 되돌리기): 관리 + 수정 ALLGROUP + 수정 권한 행(그룹·회원)
 * - 조회(보기, 내보내기, 첨부 내려받기, 댓글·게시판 쓰기): 수정 + 조회 ALLGROUP + 조회 권한 행
 *
 * 대상의 공간은 화면이 보낸 값이 아니라 위키·글 번호로 서버가 찾는다(spaceOfWiki, spaceOfBoard).
 */
@Service("spacePermissionService")
public class SpacePermissionService {

	static final int ADMIN_GRADE = 9;

	@SuppressWarnings("rawtypes")
	@Resource(name = "entityService")
	EntityService entityService;

	@Resource(name = "spaceDQM")
	SpaceDQM spaceDQM;

	public boolean canManage(MemberSessionVo user, WeSpace space) {
		if (user == null || user.getWeUserIdx() == null || space == null) {
			return false;
		}
		if (isAdmin(user)) {
			return true;
		}
		return space.getWe_admin_idx() != null && space.getWe_admin_idx().intValue() == user.getWeUserIdx().intValue();
	}

	public boolean canEdit(MemberSessionVo user, WeSpace space) {
		if (canManage(user, space)) {
			return true;
		}
		if (user == null || user.getWeUserIdx() == null || space == null) {
			return false;
		}
		if (space.getWe_edit_privacy() == AuthorityType.ALLGROUP) {
			return true;
		}
		return hasAuthorityRow(space.getWe_edit_privacy(), space.getWe_space_idx(), user.getWeUserIdx(), "edit");
	}

	/** 수정할 수 있으면 볼 수도 있다(수정 권한만 있고 조회 권한이 없는 설정에서도 자기가 고칠 위키는 본다) */
	public boolean canView(MemberSessionVo user, WeSpace space) {
		if (user == null || user.getWeUserIdx() == null || space == null) {
			return false;
		}
		if (space.getWe_view_privacy() == AuthorityType.ALLGROUP) {
			return true;
		}
		if (canEdit(user, space)) {
			return true;
		}
		return hasAuthorityRow(space.getWe_view_privacy(), space.getWe_space_idx(), user.getWeUserIdx(), "view");
	}

	/** 목록을 거를 때: 공간 번호로 볼 수 있는지. 없는 공간은 false */
	@SuppressWarnings("unchecked")
	public boolean canViewSpace(MemberSessionVo user, Integer spaceIdx) throws Throwable {
		if (spaceIdx == null) {
			return false;
		}
		WeSpace space = (WeSpace) entityService.getRowEntity(new WeSpace(spaceIdx));
		return space != null && canView(user, space);
	}

	public WeSpace requireView(MemberSessionVo user, Integer spaceIdx) throws Throwable {
		WeSpace space = getSpace(spaceIdx);
		if (!canView(user, space)) {
			throw new SpaceAccessDeniedException("공간 조회 권한 없음: space=" + spaceIdx + ", user=" + userIdx(user));
		}
		return space;
	}

	public WeSpace requireEdit(MemberSessionVo user, Integer spaceIdx) throws Throwable {
		WeSpace space = getSpace(spaceIdx);
		if (!canEdit(user, space)) {
			throw new SpaceAccessDeniedException("공간 수정 권한 없음: space=" + spaceIdx + ", user=" + userIdx(user));
		}
		return space;
	}

	public WeSpace requireManage(MemberSessionVo user, Integer spaceIdx) throws Throwable {
		WeSpace space = getSpace(spaceIdx);
		if (!canManage(user, space)) {
			throw new SpaceAccessDeniedException("공간 관리 권한 없음: space=" + spaceIdx + ", user=" + userIdx(user));
		}
		return space;
	}

	/** 위키가 속한 공간 번호. 없는 위키는 404 */
	@SuppressWarnings("unchecked")
	public int spaceOfWiki(Integer wikiIdx) throws Throwable {
		if (wikiIdx == null) {
			throw new ResourceNotFoundException(WeWiki.class, null);
		}
		WeWiki query = new WeWiki();
		query.setWe_wiki_idx(wikiIdx);
		WeWiki wiki = (WeWiki) entityService.getRowEntity(query);
		if (wiki == null || wiki.getWe_space_idx() == null) {
			throw new ResourceNotFoundException(WeWiki.class, wikiIdx);
		}
		return wiki.getWe_space_idx();
	}

	/** 게시글이 속한 공간 번호. 없는 글은 404 */
	@SuppressWarnings("unchecked")
	public int spaceOfBoard(Integer bbsIdx) throws Throwable {
		if (bbsIdx == null) {
			throw new ResourceNotFoundException(WeBbs.class, null);
		}
		WeBbs query = new WeBbs();
		query.setWe_bbs_idx(bbsIdx);
		WeBbs bbs = (WeBbs) entityService.getRowEntity(query);
		if (bbs == null || bbs.getWe_space_idx() == null) {
			throw new ResourceNotFoundException(WeBbs.class, bbsIdx);
		}
		return bbs.getWe_space_idx();
	}

	public void requireViewWiki(MemberSessionVo user, Integer wikiIdx) throws Throwable {
		requireView(user, spaceOfWiki(wikiIdx));
	}

	public void requireEditWiki(MemberSessionVo user, Integer wikiIdx) throws Throwable {
		requireEdit(user, spaceOfWiki(wikiIdx));
	}

	/** 게시판 경로의 spaceIdx와 글의 실제 공간이 다르면 404(다른 공간 경로로 비공개 글을 여는 것을 막음) */
	public void requireBoardInSpace(Integer spaceIdx, Integer bbsIdx) throws Throwable {
		if (spaceIdx == null || spaceOfBoard(bbsIdx) != spaceIdx.intValue()) {
			throw new ResourceNotFoundException(WeBbs.class, bbsIdx);
		}
	}

	/** 위키 첨부(we_wiki_file)가 속한 위키 번호. 없으면 404 */
	@SuppressWarnings("unchecked")
	public int wikiOfFile(int wikiFileIdx) throws Throwable {
		WeWikiFile query = new WeWikiFile();
		query.setWe_file_idx(wikiFileIdx);
		WeWikiFile file = (WeWikiFile) entityService.getRowEntity(query);
		if (file == null || file.getWe_wiki_idx() == null) {
			throw new ResourceNotFoundException(WeWikiFile.class, wikiFileIdx);
		}
		return file.getWe_wiki_idx();
	}

	/** 위키 저장 전 임시 첨부(we_file): 올린 사람만 다룬다. 없으면 404 */
	@SuppressWarnings("unchecked")
	public void requireOwnTempFile(MemberSessionVo user, int tempFileIdx) throws Throwable {
		WeFile query = new WeFile();
		query.setWe_file_idx(tempFileIdx);
		WeFile file = (WeFile) entityService.getRowEntity(query);
		if (file == null) {
			throw new ResourceNotFoundException(WeFile.class, tempFileIdx);
		}
		if (isAdmin(user)) {
			return;
		}
		if (user == null || file.getWe_user_idx() == null || !file.getWe_user_idx().equals(user.getWeUserIdx())) {
			throw new SpaceAccessDeniedException("임시 첨부의 소유자가 아님: file=" + tempFileIdx + ", user=" + userIdx(user));
		}
	}

	/** 가입 신청·초대 행을 다룰 때: 그 행의 공간을 관리할 수 있어야 한다. 행을 돌려준다(없으면 404) */
	@SuppressWarnings("unchecked")
	public WeSpaceJoin requireManageJoin(MemberSessionVo user, int spaceJoinIdx) throws Throwable {
		WeSpaceJoin query = new WeSpaceJoin();
		query.setWe_space_join_idx(spaceJoinIdx);
		WeSpaceJoin join = (WeSpaceJoin) entityService.getRowEntity(query);
		if (join == null || join.getWe_space_idx() == null) {
			throw new ResourceNotFoundException(WeSpaceJoin.class, spaceJoinIdx);
		}
		requireManage(user, join.getWe_space_idx());
		return join;
	}

	public boolean isAdmin(MemberSessionVo user) {
		return user != null && user.getWeGrade() != null && user.getWeGrade().intValue() == ADMIN_GRADE;
	}

	@SuppressWarnings("unchecked")
	public WeSpace getSpace(Integer spaceIdx) throws Throwable {
		// 번호가 없으면 조건 없는 조회가 되어 아무 공간이나 돌아올 수 있다(자체 ORM은 값이 있는 필드로만 조건을 만든다)
		if (spaceIdx == null) {
			throw new ResourceNotFoundException(WeSpace.class, null);
		}
		WeSpace space = (WeSpace) entityService.getRowEntity(new WeSpace(spaceIdx));
		if (space == null) {
			throw new ResourceNotFoundException(WeSpace.class, spaceIdx);
		}
		return space;
	}

	private boolean hasAuthorityRow(AuthorityType type, Integer spaceIdx, int userIdx, String tranType) {
		if (type == null || spaceIdx == null) {
			return false;
		}
		if (type == AuthorityType.GROUP) {
			List<Map<String, Object>> rows = spaceDQM.checkGroupIntoMe(spaceIdx, userIdx, tranType);
			if (rows != null && !rows.isEmpty()) {
				return true;
			}
			// 36(2026-11-25 사용자 결정): 그룹 공개 공간도 회원 권한 행(가입 승인·초대 수락·설정에서 지정)을 인정한다
		}
		if (type == AuthorityType.GROUP || type == AuthorityType.USER) {
			Integer count = spaceDQM.checkUserIntoMe(spaceIdx, userIdx, tranType);
			return count != null && count.intValue() > 0;
		}
		return false;
	}

	private static Object userIdx(MemberSessionVo user) {
		return user == null ? null : user.getWeUserIdx();
	}
}
