package com.ltis.taswiki.api;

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
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.domain.WeSpace;
import com.ltis.taswiki.web.domain.WeWikiComment;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.markdown.MarkdownWikiService;
import com.ltis.taswiki.web.wiki.markdown.WikiCommentService;
import com.ltis.taswiki.web.wiki.parser.service.WikiService;

/**
 * React 위키 보기 화면의 동작 (31): 조회수, 즐겨찾기, 댓글.
 * 회원은 로그인 세션, 공간은 서버가 위키 번호로 찾는다(R-043). 공감·신고·잠금·삭제는 WikiApiController.
 */
@Controller
public class WikiPageApiController {

	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	@Resource(name = "markdownWikiService")
	private MarkdownWikiService markdownWikiService;

	@Resource(name = "wikiCommentService")
	private WikiCommentService wikiCommentService;

	@Resource(name = "wikiRegistService")
	private WikiService wikiService;

	/** 조회수 +1. 보기 화면이 처음 열릴 때 한 번 부른다(조회 API는 부작용 없이 둔다) */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/views", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> view(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireViewWiki(loginUser, wikiIdx);
		markdownWikiService.increaseViewCount(wikiIdx);
		return ApiResponses.ok(null);
	}

	/** 위키 즐겨찾기. data.added: 새로 넣었으면 true, 이미 있으면 false */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/favorite", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> favorite(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		int spaceIdx = spacePermissionService.spaceOfWiki(wikiIdx);
		spacePermissionService.requireView(loginUser, spaceIdx);
		int result = wikiService.addFavorite(loginUser.getWeUserIdx(), spaceIdx, wikiIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("added", result > 0);
		return ApiResponses.ok(data);
	}

	/** 댓글 목록. canEdit: 작성자·공간 관리자·등급 9 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/comments", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> comments(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		WeSpace space = spacePermissionService.requireView(loginUser, spacePermissionService.spaceOfWiki(wikiIdx));
		boolean manager = spacePermissionService.canManage(loginUser, space);
		List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> row : wikiCommentService.list(wikiIdx)) {
			Map<String, Object> item = new LinkedHashMap<String, Object>(row);
			Object author = row.get("authorIdx");
			boolean own = author != null && ((Number) author).intValue() == loginUser.getWeUserIdx().intValue();
			item.put("canEdit", own || manager);
			items.add(item);
		}
		return ApiResponses.ok(items);
	}

	@RequestMapping(value = "/api/wikis/{wikiIdx}/comments", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> createComment(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestBody CommentRequest request, HttpServletRequest http) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireViewWiki(loginUser, wikiIdx);
		wikiCommentService.create(loginUser, wikiIdx, request.getText(), http.getRemoteAddr());
		return ApiResponses.ok(null);
	}

	@RequestMapping(value = "/api/wikis/{wikiIdx}/comments/{commentIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> updateComment(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@PathVariable("commentIdx") Integer commentIdx, @RequestBody CommentRequest request) throws Throwable {
		WeWikiComment comment = requireCommentAuthorOrManager(loginUser, wikiIdx, commentIdx);
		wikiCommentService.update(comment, request.getText());
		return ApiResponses.ok(null);
	}

	@RequestMapping(value = "/api/wikis/{wikiIdx}/comments/{commentIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> deleteComment(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@PathVariable("commentIdx") Integer commentIdx) throws Throwable {
		WeWikiComment comment = requireCommentAuthorOrManager(loginUser, wikiIdx, commentIdx);
		wikiCommentService.delete(comment);
		return ApiResponses.ok(null);
	}

	/** 댓글 수정·삭제: 위키 조회 권한 + (작성자 또는 공간 관리자·등급 9). 옛 WikiController와 같은 기준 */
	private WeWikiComment requireCommentAuthorOrManager(MemberSessionVo loginUser, Integer wikiIdx, Integer commentIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		WeSpace space = spacePermissionService.requireView(loginUser, spacePermissionService.spaceOfWiki(wikiIdx));
		WeWikiComment comment = wikiCommentService.get(wikiIdx, commentIdx);
		boolean own = comment.getWe_ins_user() != null && comment.getWe_ins_user().intValue() == loginUser.getWeUserIdx().intValue();
		if (!own && !spacePermissionService.canManage(loginUser, space)) {
			throw ApiException.forbidden();
		}
		return comment;
	}

	public static class CommentRequest {
		private String text;

		public String getText() {
			return text;
		}

		public void setText(String text) {
			this.text = text;
		}
	}
}
