package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.wiki.common.svc.CommonSVC;
import com.ltis.taswiki.web.space.view.svc.SpaceViewSVC;
import com.ltis.taswiki.web.space.view.biz.SpaceViewBIZ;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.common.biz.dao.vo.FavorityType;
import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.space.view.biz.dao.vo.WikiTree;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 공간 보기 API (35-space-view-screens, R-019 9-2). 옛 화면 /space, /space/main/{공간}, /space/{공간}을 대체한다.
 * 공간 하나를 읽는 API는 requireView로 검사한다(R-043). 가입 신청만 조회 권한 없이 받는다(응답에 공간 내용이 없다).
 */
@Controller
public class SpaceApiController {

	@Autowired
	private SpaceViewSVC spaceViewSVC;

	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	@Autowired
	private CommonSVC commonSVC;

	/** 공간 목록. scope: all(기본) | joined | owned */
	@RequestMapping(value = "/api/spaces", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> spaces(@LoginUser MemberSessionVo loginUser, @RequestParam(value = "scope", required = false) String scope) {
		return ApiResponses.ok(spaceViewSVC.spaces(ApiResponses.requireLogin(loginUser).getWeUserIdx(), scope));
	}

	/** 공간 정보와 이 회원의 권한·가입 상태 */
	@RequestMapping(value = "/api/spaces/{spaceIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> space(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		WeSpace space = spacePermissionService.requireView(loginUser, spaceIdx);
		Map<String, Object> data = spaceViewSVC.space(loginUser.getWeUserIdx(), spaceIdx);
		data.put("canEdit", spacePermissionService.canEdit(loginUser, space));
		data.put("canManage", spacePermissionService.canManage(loginUser, space));
		SpaceViewBIZ.JoinInfo join = spaceViewSVC.joinInfo(loginUser.getWeUserIdx(), spacePermissionService.isAdmin(loginUser), spaceIdx);
		data.put("joinStatus", join.getState().name());
		data.put("canRequestJoin", join.isCanRequestJoin());
		return ApiResponses.ok(data);
	}

	/** 위키 트리. 맨 위 문서 size개 단위(10·20·50·100, 기본 20, 56·57) */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/wiki-tree", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> wikiTree(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestParam(value = "page", required = false, defaultValue = "1") int page,
			@RequestParam(value = "size", required = false) Integer size) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireView(loginUser, spaceIdx);
		WikiTree.Page p = spaceViewSVC.wikiTree(spaceIdx, page, size);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("page", p.getPage());
		data.put("pageSize", p.getPageSize());
		data.put("totalRoots", p.getTotalRoots());
		data.put("totalPages", p.getTotalPages());
		data.put("items", p.getItems());
		return ApiResponses.ok(data);
	}

	/** 공간 즐겨찾기 추가. 지우기는 DELETE /api/favorites/SPACE/{공간} */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/favorite", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> favorite(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireView(loginUser, spaceIdx);
		int result = commonSVC.addFavorite(loginUser.getWeUserIdx(), FavorityType.SPACE, spaceIdx, 0);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("added", result > 0);
		return ApiResponses.ok(data);
	}

	/** 가입 신청. 볼 권한이 없어도 받는다. 신청할 수 없으면 409, 공간이 없으면 404 */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/join-requests", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> requestJoin(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spaceViewSVC.requestJoin(loginUser.getWeUserIdx(), spacePermissionService.isAdmin(loginUser), spaceIdx);
		return ApiResponses.message("가입 신청했습니다. 공간 관리자가 승인하면 볼 수 있습니다.");
	}
}
