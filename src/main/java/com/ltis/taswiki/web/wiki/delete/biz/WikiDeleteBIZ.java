package com.ltis.taswiki.web.wiki.delete.biz;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.admin.biz.AdminWikiBIZ;
import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.delete.biz.dao.WikiDeleteDQM;
import com.ltis.taswiki.web.wiki.delete.svc.WikiDeleteSVC;
import com.ltis.taswiki.web.wiki.delete.svc.impl.WikiDeleteSVCImpl;

/**
 * 위키 삭제 (43-author-wiki-delete, R-051 사용자 결정 2026-11-26).
 * - 누가: 공간 수정 권한이 있고, 등급 3·8·9이거나 그 문서를 처음 쓴 사람(WE_INS_USER, 남이 고친 리비전이 있어도). 작성자는 서버가 위키 번호로 찾는다(R-043)
 * - 어떻게: 행을 지우지 않고 사용 여부 N·보호 코드 9와 지운 회원·시각(WE_DEL_USER·WE_DEL_DATE, V7·V8)을 남긴다. 관리자 삭제와 같은 처리(AdminWikiBIZ.entityDeleteWiki)
 * - 하위 글: 지우지 않는다(위키 트리가 위 단계로 올려 보여 준다). 화면은 childCount로 확인 창에 알린다
 * 트랜잭션은 WikiDeleteSVCImpl이 연다(R-091 90. 전에는 entityDeleteWiki가 프로그램 방식 트랜잭션을 스스로 열었다).
 * R-091 90에서 옛 {@code WikiDeleteService}의 이름을 바꿨다. 트랜잭션은 {@code WikiDeleteSVCImpl}(컨트롤러 → WikiDeleteSVC → WikiDeleteSVCImpl → 이 클래스).
 */
@Component
public class WikiDeleteBIZ {

	@Autowired
	private WikiDeleteDQM wikiDeleteDQM;

	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	@Autowired
	private AdminWikiBIZ adminWikiBIZ;

	/** 공간 수정 권한(canEdit)이 있을 때 등급 3·8·9 또는 처음 쓴 사람 */
	public static boolean canDelete(MemberSessionVo user, Object authorIdx, boolean canEdit) {
		if (!canEdit || user == null || user.isGuest()) {
			return false;
		}
		Integer grade = user.getWeGrade();
		if (grade != null && (grade == 3 || grade == 8 || grade == 9)) {
			return true;
		}
		return authorIdx instanceof Number && user.getWeUserIdx() != null
				&& ((Number) authorIdx).intValue() == user.getWeUserIdx().intValue();
	}

	/** 하위 글 수(같은 글타래에서 이 문서 뒤, 이 문서보다 깊은 문서가 이어지는 동안). 없거나 지운 문서면 0 */
	public int childCount(int wikiIdx) {
		Map<String, Object> info = wikiDeleteDQM.info(wikiIdx);
		if (info == null || !(info.get("threadIdx") instanceof Number)) {
			return 0;
		}
		return countChildren(wikiIdx, wikiDeleteDQM.threadRows(((Number) info.get("threadIdx")).intValue()));
	}

	/** rows: 글타래의 문서(순서대로). 단위 테스트에서 부른다 */
	static int countChildren(int wikiIdx, List<Map<String, Object>> rows) {
		int mine = -1;
		for (int i = 0; i < rows.size(); i++) {
			if (num(rows.get(i).get("wikiIdx")) == wikiIdx) {
				mine = i;
				break;
			}
		}
		if (mine < 0) {
			return 0;
		}
		int depth = num(rows.get(mine).get("depthIdx"));
		int count = 0;
		for (int i = mine + 1; i < rows.size() && num(rows.get(i).get("depthIdx")) > depth; i++) {
			count++;
		}
		return count;
	}

	private static int num(Object o) {
		return o instanceof Number ? ((Number) o).intValue() : 0;
	}

	/** 삭제. 수정 권한이 없으면 403(requireEditWiki), 지울 수 없는 회원 403, 없거나 이미 지운 문서 404. data: {flag, msg} */
	public Map<String, Object> delete(MemberSessionVo user, int wikiIdx, int revision) throws Throwable {
		spacePermissionService.requireEditWiki(user, wikiIdx);
		Map<String, Object> info = wikiDeleteDQM.info(wikiIdx);
		if (info == null) {
			throw ApiException.notFound("위키를 찾을 수 없습니다.");
		}
		if (!canDelete(user, info.get("authorIdx"), true)) {
			throw ApiException.forbidden();
		}
		return adminWikiBIZ.entityDeleteWiki(wikiIdx, revision, user.getWeUserIdx());
	}
}
