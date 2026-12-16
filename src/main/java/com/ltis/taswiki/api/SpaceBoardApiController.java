package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.space.board.svc.SpaceBoardSVC;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.common.biz.dao.vo.WeSpace;
import com.ltis.taswiki.web.space.board.biz.dao.vo.PostForm;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 공간 게시판 API (38-space-board-screens, R-019 9-2). 옛 화면 /space/{공간}/board…와 그 폼·AJAX 주소를 대체한다.
 * 모두 공간 조회 권한(R-043, 글쓰기도 조회 권한: 사용자 결정). 글·댓글 수정·삭제는 작성자 또는 공간 관리 권한(개설자·등급 9).
 * 글은 경로의 공간 것이어야 하고(아니면 404) 댓글은 그 글의 것이어야 한다(아니면 404).
 */
@Controller
public class SpaceBoardApiController {

	@Autowired
	private SpaceBoardSVC spaceBoardSVC;

	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> posts(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestParam(value = "page", required = false) Integer page,
			@RequestParam(value = "size", required = false) Integer size) throws Throwable {
		requireView(loginUser, spaceIdx);
		return ApiResponses.ok(spaceBoardSVC.page(spaceIdx, page, size));
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> create(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestBody PostForm form, HttpServletRequest http) throws Throwable {
		requireView(loginUser, spaceIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("postIdx", spaceBoardSVC.create(loginUser, spaceIdx, form == null ? new PostForm() : form, http.getRemoteAddr()));
		return ApiResponses.ok(data);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> post(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx) throws Throwable {
		WeSpace space = requireView(loginUser, spaceIdx);
		Map<String, Object> post = new LinkedHashMap<String, Object>(spaceBoardSVC.post(spaceIdx, postIdx));
		post.put("canEdit", canModify(loginUser, space, post.get("authorIdx")));
		return ApiResponses.ok(post);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> update(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx, @RequestBody PostForm form) throws Throwable {
		requirePostAuthorOrManager(loginUser, spaceIdx, postIdx);
		spaceBoardSVC.update(loginUser, spaceIdx, postIdx, form == null ? new PostForm() : form);
		return ApiResponses.ok(null);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> delete(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx) throws Throwable {
		requirePostAuthorOrManager(loginUser, spaceIdx, postIdx);
		spaceBoardSVC.delete(loginUser, spaceIdx, postIdx);
		return ApiResponses.ok(null);
	}

	/** 조회수 +1. 보기 화면이 한 번 부른다(GET에서 상태를 바꾸지 않는다) */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}/views", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> view(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx) throws Throwable {
		requireView(loginUser, spaceIdx);
		spaceBoardSVC.addHit(spaceIdx, postIdx);
		return ApiResponses.ok(null);
	}

	/** 댓글 목록. canEdit: 작성자·공간 관리 권한(위키 댓글 API와 같은 모양) */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}/comments", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> comments(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx) throws Throwable {
		WeSpace space = requireView(loginUser, spaceIdx);
		spaceBoardSVC.post(spaceIdx, postIdx);
		List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> row : spaceBoardSVC.comments(postIdx)) {
			Map<String, Object> item = new LinkedHashMap<String, Object>(row);
			item.put("canEdit", canModify(loginUser, space, row.get("authorIdx")));
			items.add(item);
		}
		return ApiResponses.ok(items);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}/comments", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> createComment(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx, @RequestBody PostForm body, HttpServletRequest http) throws Throwable {
		requireView(loginUser, spaceIdx);
		spaceBoardSVC.post(spaceIdx, postIdx);
		spaceBoardSVC.createComment(loginUser, postIdx, body == null ? null : body.getText(), http.getRemoteAddr());
		return ApiResponses.ok(null);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}/comments/{commentIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateComment(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx, @PathVariable("commentIdx") Integer commentIdx, @RequestBody PostForm body) throws Throwable {
		requireCommentAuthorOrManager(loginUser, spaceIdx, postIdx, commentIdx);
		spaceBoardSVC.updateComment(postIdx, commentIdx, body == null ? null : body.getText());
		return ApiResponses.ok(null);
	}

	@RequestMapping(value = "/api/spaces/{spaceIdx}/posts/{postIdx}/comments/{commentIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteComment(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@PathVariable("postIdx") Integer postIdx, @PathVariable("commentIdx") Integer commentIdx) throws Throwable {
		requireCommentAuthorOrManager(loginUser, spaceIdx, postIdx, commentIdx);
		spaceBoardSVC.deleteComment(postIdx, commentIdx);
		return ApiResponses.ok(null);
	}

	private WeSpace requireView(MemberSessionVo loginUser, Integer spaceIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		return spacePermissionService.requireView(loginUser, spaceIdx);
	}

	private void requirePostAuthorOrManager(MemberSessionVo loginUser, Integer spaceIdx, Integer postIdx) throws Throwable {
		WeSpace space = requireView(loginUser, spaceIdx);
		Map<String, Object> post = spaceBoardSVC.post(spaceIdx, postIdx);
		if (!canModify(loginUser, space, post.get("authorIdx"))) {
			throw ApiException.forbidden();
		}
	}

	private void requireCommentAuthorOrManager(MemberSessionVo loginUser, Integer spaceIdx, Integer postIdx, Integer commentIdx) throws Throwable {
		WeSpace space = requireView(loginUser, spaceIdx);
		spaceBoardSVC.post(spaceIdx, postIdx);
		if (!canModify(loginUser, space, spaceBoardSVC.commentAuthor(postIdx, commentIdx))) {
			throw ApiException.forbidden();
		}
	}

	/** 작성자 본인 또는 공간 관리 권한(개설자·등급 9) */
	private boolean canModify(MemberSessionVo loginUser, WeSpace space, Object authorIdx) {
		return isAuthor(loginUser, authorIdx) || spacePermissionService.canManage(loginUser, space);
	}

	static boolean isAuthor(MemberSessionVo loginUser, Object authorIdx) {
		return authorIdx instanceof Number && loginUser.getWeUserIdx() != null
				&& ((Number) authorIdx).intValue() == loginUser.getWeUserIdx().intValue();
	}
}
