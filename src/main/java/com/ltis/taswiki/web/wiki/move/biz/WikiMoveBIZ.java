package com.ltis.taswiki.web.wiki.move.biz;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.WikiTreeNodeVo;
import com.ltis.taswiki.web.common.biz.dao.WeAlarmInfoDEM;
import com.ltis.taswiki.web.common.biz.dao.WeFavoriteDEM;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.common.biz.dao.WeWikiDEM;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.space.view.biz.dao.SpaceViewDQM;
import com.ltis.taswiki.web.space.view.biz.dao.vo.WikiTree;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.MarkdownWikiDQM;
import com.ltis.taswiki.web.wiki.move.biz.dao.WikiMoveDQM;
import com.ltis.taswiki.web.wiki.move.svc.WikiMoveSVC;
import com.ltis.taswiki.web.wiki.move.svc.impl.WikiMoveSVCImpl;

/**
 * 위키 이동 (65-wiki-move, R-066 사용자 결정 2026-12-08).
 * - 누가: 처음 쓴 사람(WE_INS_USER) 또는 시스템 관리자(등급 9). 원래 공간과 옮길 공간 양쪽에 수정 권한이 있어야 한다.
 *   등급 3·8은 원래 공간이 자기가 관리하는 그룹(WE_GROUP_OWNER)의 공간이면 남의 문서도 옮긴다(66, R-067 사용자 결정 2026-12-09)
 * - 무엇을: 문서와 하위 글(같은 글타래에서 뒤에 이어지는 더 깊은 사용 중인 문서, 43 countChildren·트리와 같은 기준)
 * - 어디로: 다른 문서 아래(그 문서의 마지막 하위 글 다음, 32 placeChild와 같은 계산) 또는 공간의 맨 위(새 글타래)
 * - 딸린 데이터: 첨부·댓글·태그·리비전은 위키 번호로 이어져 그대로 따라온다. 공간 번호를 가진 즐겨찾기·알림 행만 고친다
 * 수정 시각·리비전은 바꾸지 않는다(내용이 그대로다).
 * R-091 90에서 옛 {@code WikiMoveService}의 이름을 바꿨다. 트랜잭션은 {@code WikiMoveSVCImpl}(컨트롤러 → WikiMoveSVC → WikiMoveSVCImpl → 이 클래스).
 */
@Component
public class WikiMoveBIZ {

	@Autowired
	WikiMoveDQM wikiMoveDQM;

	@Autowired
	WeWikiDEM weWikiDEM;

	@Autowired
	WeFavoriteDEM weFavoriteDEM;

	@Autowired
	WeAlarmInfoDEM weAlarmInfoDEM;

	@Autowired
	MarkdownWikiDQM markdownWikiDQM;

	@Autowired
	SpaceViewDQM spaceViewDQM;

	@Resource(name = "spacePermissionService")
	SpacePermissionService spacePermissionService;

	/**
	 * 원래 공간 수정 권한(canEditSource)이 있을 때 등급 9, 처음 쓴 사람, 또는
	 * 등급 3·8이면서 원래 공간이 내가 관리하는 그룹의 공간(managesSourceGroup, 66 R-067)
	 */
	public static boolean decideMove(MemberSessionVo user, Object authorIdx, boolean canEditSource, boolean managesSourceGroup) {
		if (!canEditSource || user == null || user.isGuest() || user.getWeUserIdx() == null) {
			return false;
		}
		return isAdminOrAuthor(user, authorIdx) || (isGroupManagerGrade(user) && managesSourceGroup);
	}

	/** 위키 조회 API와 이동 API가 쓰는 판정. 그룹 공간 조회는 등급 9·처음 쓴 사람이 아닌 등급 3·8일 때만 한다 */
	public boolean canMove(MemberSessionVo user, int sourceSpaceIdx, Object authorIdx, boolean canEditSource) {
		if (!canEditSource || user == null || user.isGuest() || user.getWeUserIdx() == null) {
			return false;
		}
		if (isAdminOrAuthor(user, authorIdx)) {
			return true;
		}
		return isGroupManagerGrade(user) && wikiMoveDQM.managesSpaceGroup(user.getWeUserIdx(), sourceSpaceIdx) > 0;
	}

	private static boolean isAdminOrAuthor(MemberSessionVo user, Object authorIdx) {
		Integer grade = user.getWeGrade();
		if (grade != null && grade.intValue() == 9) {
			return true;
		}
		return authorIdx instanceof Number && ((Number) authorIdx).intValue() == user.getWeUserIdx().intValue();
	}

	private static boolean isGroupManagerGrade(MemberSessionVo user) {
		Integer grade = user.getWeGrade();
		return grade != null && (grade.intValue() == 3 || grade.intValue() == 8);
	}

	/** 옮길 수 있는 공간(사용 중, 수정 권한). current는 지금 공간 */
	public List<Map<String, Object>> spaces(MemberSessionVo user, int wikiIdx) throws Throwable {
		Map<String, Object> info = requireMovable(user, wikiIdx);
		int current = num(info.get("spaceIdx"));
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> row : wikiMoveDQM.spaces()) {
			int spaceIdx = num(row.get("spaceIdx"));
			if (!spacePermissionService.canEdit(user, spacePermissionService.getSpace(spaceIdx))) {
				continue;
			}
			Map<String, Object> item = new LinkedHashMap<String, Object>();
			item.put("spaceIdx", spaceIdx);
			item.put("name", row.get("name"));
			item.put("current", spaceIdx == current);
			list.add(item);
		}
		return list;
	}

	/** 그 공간에서 부모로 고를 수 있는 문서(트리 순서, level은 트리에서의 깊이). 옮기는 문서와 그 아래는 뺀다 */
	public List<Map<String, Object>> parents(MemberSessionVo user, int wikiIdx, Integer spaceIdx) throws Throwable {
		requireMovable(user, wikiIdx);
		requireTargetSpace(user, spaceIdx);
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		flatten(WikiTree.build(spaceViewDQM.wikiTreeRows(spaceIdx)), 0, wikiIdx, list);
		return list;
	}

	static void flatten(List<WikiTreeNodeVo> nodes, int level, int excludeIdx, List<Map<String, Object>> out) {
		for (WikiTreeNodeVo node : nodes) {
			if (node.getWikiIdx() != null && node.getWikiIdx().intValue() == excludeIdx) {
				continue;
			}
			Map<String, Object> item = new LinkedHashMap<String, Object>();
			item.put("wikiIdx", node.getWikiIdx());
			item.put("title", node.getTitle());
			item.put("level", level);
			out.add(item);
			flatten(node.getChildren(), level + 1, excludeIdx, out);
		}
	}

	/**
	 * 옮기기. parentIdx가 있으면 그 문서 아래(옮길 공간은 그 문서의 공간, spaceIdx가 다르면 400), 없으면 spaceIdx 공간의 맨 위.
	 * data: {wikiIdx, spaceIdx, parentIdx, moved}
	 */
	public Map<String, Object> move(MemberSessionVo user, int wikiIdx, Integer spaceIdx, Integer parentIdx) throws Throwable {
		Map<String, Object> info = requireMovable(user, wikiIdx);
		int targetSpace;
		Map<String, Object> parent = null;
		if (parentIdx != null) {
			parent = wikiMoveDQM.info(parentIdx);
			if (parent == null) {
				throw ApiException.badRequest("옮길 위치의 문서를 찾을 수 없습니다.");
			}
			targetSpace = num(parent.get("spaceIdx"));
			if (spaceIdx != null && spaceIdx.intValue() != targetSpace) {
				throw ApiException.badRequest("옮길 위치의 문서가 고른 공간에 없습니다.");
			}
		} else {
			if (spaceIdx == null) {
				throw ApiException.badRequest("옮길 공간을 고르세요.");
			}
			targetSpace = spaceIdx;
		}
		requireTargetSpace(user, targetSpace);

		// 원래 글타래와 옮길 글타래를 번호 순으로 잠그고(동시에 하위 글을 쓰거나 옮길 때 순서가 겹치지 않게) 다시 읽는다
		int sourceThread = num(info.get("threadIdx"));
		int targetThread = parent != null ? num(parent.get("threadIdx")) : wikiIdx;
		wikiMoveDQM.lock(Math.min(sourceThread, targetThread));
		if (sourceThread != targetThread) {
			wikiMoveDQM.lock(Math.max(sourceThread, targetThread));
		}
		info = wikiMoveDQM.info(wikiIdx);
		if (info == null || num(info.get("threadIdx")) != sourceThread) {
			throw ApiException.conflict("그 사이 문서 위치가 바뀌었습니다. 다시 시도하세요.");
		}
		if (parent != null) {
			parent = wikiMoveDQM.info(parentIdx);
			if (parent == null || num(parent.get("threadIdx")) != targetThread) {
				throw ApiException.conflict("그 사이 옮길 위치가 바뀌었습니다. 다시 시도하세요.");
			}
		}

		List<Map<String, Object>> rows = wikiMoveDQM.threadRows(sourceThread);
		List<Map<String, Object>> moving = subtree(wikiIdx, rows);
		List<Integer> idxs = idxs(moving);
		if (parentIdx != null && idxs.contains(parentIdx)) {
			throw ApiException.badRequest("자기 자신이나 하위 글 아래로는 옮길 수 없습니다.");
		}
		Integer currentParent = currentParent(wikiIdx, rows);
		if (num(info.get("spaceIdx")) == targetSpace && same(currentParent, parentIdx)) {
			throw ApiException.badRequest("지금과 같은 위치입니다.");
		}

		int start;
		int baseDepth;
		if (parent != null) {
			int order = num(parent.get("orderIdx"));
			int depth = num(parent.get("depthIdx"));
			Integer sibling = markdownWikiDQM.nextSiblingOrder(targetThread, order, depth);
			start = sibling != null ? sibling : markdownWikiDQM.lastOrder(targetThread) + 1;
			if (sibling != null) {
				weWikiDEM.shiftOrdersBy(targetThread, start, moving.size());
			}
			baseDepth = depth + 1;
		} else {
			Integer max = wikiMoveDQM.maxOrderExcept(targetThread, idxs);
			start = max == null ? 0 : max + 1;
			baseDepth = 0;
		}
		for (int[] p : positions(moving, start, baseDepth)) {
			weWikiDEM.updatePosition(p[0], targetSpace, targetThread, p[1], p[2]);
		}
		if (num(info.get("spaceIdx")) != targetSpace) {
			weFavoriteDEM.moveFavorites(idxs, targetSpace);
			weAlarmInfoDEM.moveAlarms(idxs, targetSpace);
		}

		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("wikiIdx", wikiIdx);
		data.put("spaceIdx", targetSpace);
		data.put("parentIdx", parentIdx);
		data.put("moved", moving.size());
		return data;
	}

	/** 사용 중인 문서이고 원래 공간 수정 권한 + (처음 쓴 사람, 등급 9, 그룹 공간의 등급 3·8 관리자). 아니면 404·403 */
	private Map<String, Object> requireMovable(MemberSessionVo user, int wikiIdx) throws Throwable {
		Map<String, Object> info = wikiMoveDQM.info(wikiIdx);
		if (info == null) {
			throw ApiException.notFound("위키를 찾을 수 없습니다.");
		}
		int sourceSpace = num(info.get("spaceIdx"));
		spacePermissionService.requireEdit(user, sourceSpace);
		if (!canMove(user, sourceSpace, info.get("authorIdx"), true)) {
			throw ApiException.forbidden();
		}
		return info;
	}

	/** 옮길 공간: 사용 중이고 수정 권한. 지운 공간은 404 */
	private void requireTargetSpace(MemberSessionVo user, Integer spaceIdx) throws Throwable {
		if (spaceIdx == null) {
			throw ApiException.badRequest("옮길 공간을 고르세요.");
		}
		WeSpace space = spacePermissionService.requireEdit(user, spaceIdx);
		if (!"Y".equals(space.getWe_use_yn())) {
			throw ApiException.notFound("공간을 찾을 수 없습니다.");
		}
	}

	/** rows(글타래의 사용 중인 문서, 순서대로)에서 그 문서와 하위 글. 없으면 빈 목록 */
	static List<Map<String, Object>> subtree(int wikiIdx, List<Map<String, Object>> rows) {
		List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
		int mine = indexOf(wikiIdx, rows);
		if (mine < 0) {
			return out;
		}
		int depth = num(rows.get(mine).get("depthIdx"));
		out.add(rows.get(mine));
		for (int i = mine + 1; i < rows.size() && num(rows.get(i).get("depthIdx")) > depth; i++) {
			out.add(rows.get(i));
		}
		return out;
	}

	/** 트리에서의 지금 부모(앞에 나온 문서 중 자기보다 얕은 가장 가까운 문서, WikiTree와 같은 기준). 맨 위면 null */
	static Integer currentParent(int wikiIdx, List<Map<String, Object>> rows) {
		int mine = indexOf(wikiIdx, rows);
		if (mine < 0) {
			return null;
		}
		int depth = num(rows.get(mine).get("depthIdx"));
		for (int i = mine - 1; i >= 0; i--) {
			if (num(rows.get(i).get("depthIdx")) < depth) {
				return num(rows.get(i).get("wikiIdx"));
			}
		}
		return null;
	}

	/** 옮길 문서마다 {위키 번호, 새 순서, 새 깊이}. 순서는 start부터 하나씩, 깊이는 baseDepth + 원래 상대 깊이 */
	static List<int[]> positions(List<Map<String, Object>> moving, int start, int baseDepth) {
		List<int[]> out = new ArrayList<int[]>();
		if (moving.isEmpty()) {
			return out;
		}
		int top = num(moving.get(0).get("depthIdx"));
		for (int i = 0; i < moving.size(); i++) {
			Map<String, Object> row = moving.get(i);
			out.add(new int[] { num(row.get("wikiIdx")), start + i, baseDepth + num(row.get("depthIdx")) - top });
		}
		return out;
	}

	private static int indexOf(int wikiIdx, List<Map<String, Object>> rows) {
		for (int i = 0; i < rows.size(); i++) {
			if (num(rows.get(i).get("wikiIdx")) == wikiIdx) {
				return i;
			}
		}
		return -1;
	}

	private static List<Integer> idxs(List<Map<String, Object>> rows) {
		List<Integer> out = new ArrayList<Integer>();
		for (Map<String, Object> row : rows) {
			out.add(num(row.get("wikiIdx")));
		}
		return out;
	}

	private static boolean same(Integer a, Integer b) {
		return a == null ? b == null : a.equals(b);
	}

	private static int num(Object o) {
		return o instanceof Number ? ((Number) o).intValue() : 0;
	}
}
