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
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.space.service.SpacePermissionService;
import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.markdown.MarkdownFileService;
import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;
import com.ltis.taswiki.web.wiki.markdown.MarkdownWikiService;
import com.ltis.taswiki.web.wiki.markdown.RenderedMarkdown;
import com.ltis.taswiki.web.wiki.markdown.WikiDraft;
import com.ltis.taswiki.web.wiki.delete.WikiDeleteService;
import com.ltis.taswiki.web.wiki.move.WikiMoveService;

/**
 * 마크다운 위키 문서 API (R-016 8단계, 30-markdown-engine). React 위키 화면(31)이 쓴다.
 * 새 API라서 camelCase 전용 값으로 내보낸다. 회원은 로그인 세션, 공간은 서버가 위키 번호로 찾는다(R-043).
 * 화면에 넣을 수 있는 HTML은 서버 렌더러가 새니타이즈한 값(html)뿐이다. 옛 형식(GLIDER) 문서의 HTML은 내보내지 않는다.
 */
@Controller
public class MarkdownWikiApiController {

	@Resource(name = "markdownRenderer")
	private MarkdownRenderer markdownRenderer;

	@Resource(name = "markdownWikiService")
	private MarkdownWikiService markdownWikiService;

	@Resource(name = "wikiDeleteService")
	private WikiDeleteService wikiDeleteService;

	@Resource(name = "spacePermissionService")
	private SpacePermissionService spacePermissionService;

	@Resource(name = "wikiMoveService")
	private WikiMoveService wikiMoveService;

	/** 미리보기(저장하지 않음) */
	@RequestMapping(value = "/api/markdown/render", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> render(@LoginUser MemberSessionVo loginUser, @RequestBody RenderRequest request) {
		ApiResponses.requireLogin(loginUser);
		String markdown = request.getMarkdown() == null ? "" : request.getMarkdown();
		if (markdown.length() > MarkdownRenderer.MAX_LENGTH) {
			throw ApiException.badRequest("본문은 " + MarkdownRenderer.MAX_LENGTH + "자까지 쓸 수 있습니다.");
		}
		RenderedMarkdown rendered = markdownRenderer.render(markdown);
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("html", rendered.getHtml());
		data.put("headings", headings(rendered));
		data.put("mermaidCount", rendered.getMermaidCount());
		return ApiResponses.ok(data);
	}

	/** 위키 문서 조회. 조회수는 올리지 않는다 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> get(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		WeSpace space = spacePermissionService.requireView(loginUser, spacePermissionService.spaceOfWiki(wikiIdx));
		Map<String, Object> row = markdownWikiService.getWiki(wikiIdx);
		if (row == null) {
			throw ApiException.notFound("위키를 찾을 수 없습니다.");
		}
		String format = (String) row.get("format");
		int revision = ((Number) row.get("revision")).intValue();

		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("wikiIdx", wikiIdx);
		data.put("spaceIdx", row.get("spaceIdx"));
		data.put("spaceName", row.get("spaceName"));
		data.put("title", row.get("title"));
		data.put("format", format);
		data.put("revision", revision);
		data.put("authorIdx", row.get("authorIdx"));
		data.put("authorNick", row.get("authorNick"));
		data.put("createdAt", row.get("createdAt"));
		data.put("updatedAt", row.get("updatedAt"));
		data.put("viewCount", row.get("viewCount"));
		data.put("agreeCount", row.get("agreeCount"));
		boolean canEdit = spacePermissionService.canEdit(loginUser, space);
		boolean locked = MarkdownWikiService.isProtected(row.get("protect"));
		data.put("locked", locked);
		// 잠긴 문서는 등급 3 이상만 수정(31, 서버도 PUT에서 검사)
		data.put("canEdit", canEdit && (!locked || MarkdownWikiService.canEditProtected(loginUser)));
		// 잠금 버튼: 등급 3·8·9 + 공간 수정 권한(WikiApiController와 같은 기준)
		Integer grade = loginUser.getWeGrade();
		data.put("canManage", canEdit && grade != null && (grade == 3 || grade == 8 || grade == 9));
		// 삭제 버튼: 공간 수정 권한 + (등급 3·8·9 또는 처음 쓴 사람), 하위 글 수는 확인 창 안내용(R-051 43)
		data.put("canDelete", WikiDeleteService.canDelete(loginUser, row.get("authorIdx"), canEdit));
		data.put("childCount", wikiDeleteService.childCount(wikiIdx));
		// 이동 버튼: 공간 수정 권한 + (처음 쓴 사람, 등급 9, 관리하는 그룹 공간의 등급 3·8)(R-066 65, R-067 66). 옮길 공간 권한은 이동 API가 검사한다
		data.put("canMove", wikiMoveService.canMove(loginUser, space.getWe_space_idx(), row.get("authorIdx"), canEdit));
		List<String> tags = new ArrayList<String>();
		for (WeWikiTag tag : markdownWikiService.getTags(wikiIdx, revision)) {
			tags.add(tag.getWe_tag());
		}
		data.put("tags", tags);
		if (MarkdownWikiService.FORMAT_MARKDOWN.equals(format)) {
			String markdown = (String) row.get("markdown");
			RenderedMarkdown rendered = markdownRenderer.render(markdown);
			data.put("markdown", markdown);
			data.put("html", rendered.getHtml());
			data.put("headings", headings(rendered));
			data.put("mermaidCount", rendered.getMermaidCount());
		} else {
			// 47: 옛 형식(GLIDER) 문서는 원문만 낸다(화면이 글자로 보여 주고, 수정하면 마크다운 문서가 된다). HTML은 만들지 않는다
			data.put("source", row.get("markdown"));
		}
		return ApiResponses.ok(data);
	}

	/** 새 마크다운 위키(공간의 맨 위 글) */
	@RequestMapping(value = "/api/spaces/{spaceIdx}/wikis", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> create(@LoginUser MemberSessionVo loginUser, @PathVariable("spaceIdx") Integer spaceIdx,
			@RequestBody WikiRequest request, HttpServletRequest http) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireEdit(loginUser, spaceIdx);
		WikiDraft draft = WikiDraft.of(request.getTitle(), request.getMarkdown(), request.getTags(), null);
		List<String> uploads = MarkdownFileService.cleanSaveNames(request.getUploads());
		// parentIdx가 있으면 그 위키의 하위 글(같은 공간이어야 함, 32)
		int wikiIdx = markdownWikiService.create(loginUser, spaceIdx, request.getParentIdx(), draft, uploads, http.getRemoteAddr());
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("wikiIdx", wikiIdx);
		data.put("revision", 1);
		return ApiResponses.ok(data);
	}

	/** 마크다운 위키 수정. baseRevision은 편집을 시작할 때의 리비전(다르면 409 CONFLICT) */
	@RequestMapping(value = "/api/wikis/{wikiIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> update(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@RequestBody WikiRequest request, HttpServletRequest http) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireEditWiki(loginUser, wikiIdx);
		if (request.getBaseRevision() == null) {
			throw ApiException.badRequest("편집을 시작한 리비전(baseRevision)이 없습니다.");
		}
		WikiDraft draft = WikiDraft.of(request.getTitle(), request.getMarkdown(), request.getTags(), request.getEditReason());
		List<String> uploads = MarkdownFileService.cleanSaveNames(request.getUploads());
		int revision = markdownWikiService.update(loginUser, wikiIdx, draft, uploads, request.getBaseRevision(), http.getRemoteAddr());
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("wikiIdx", wikiIdx);
		data.put("revision", revision);
		return ApiResponses.ok(data);
	}

	/** 리비전 목록(새 것부터, 조회 권한, 32) */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/revisions", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> revisions(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireViewWiki(loginUser, wikiIdx);
		List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> row : markdownWikiService.getRevisions(wikiIdx)) {
			Map<String, Object> item = new LinkedHashMap<String, Object>(row);
			item.put("current", row.get("current") != null && ((Number) row.get("current")).intValue() == 1);
			items.add(item);
		}
		return ApiResponses.ok(items);
	}

	/** 리비전 하나(조회 권한). 마크다운 리비전이면 원문과 서버가 새니타이즈한 html, 옛 형식이면 제목·형식만 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/revisions/{revision}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> revision(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@PathVariable("revision") Integer revision) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireViewWiki(loginUser, wikiIdx);
		Map<String, Object> row = markdownWikiService.getRevision(wikiIdx, revision);
		if (row == null) {
			throw ApiException.notFound("리비전을 찾을 수 없습니다.");
		}
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("wikiIdx", wikiIdx);
		data.put("revision", row.get("revision"));
		data.put("title", row.get("title"));
		data.put("format", row.get("format"));
		if (MarkdownWikiService.FORMAT_MARKDOWN.equals(row.get("format"))) {
			String markdown = (String) row.get("markdown");
			data.put("markdown", markdown);
			data.put("html", markdownRenderer.render(markdown).getHtml());
		}
		return ApiResponses.ok(data);
	}

	/** 리비전 되돌리기(수정 권한·잠금 검사). 그 리비전의 제목·원문으로 새 리비전. baseRevision이 지금과 다르면 409 */
	@RequestMapping(value = "/api/wikis/{wikiIdx}/revisions/{revision}/restore", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> restore(@LoginUser MemberSessionVo loginUser, @PathVariable("wikiIdx") Integer wikiIdx,
			@PathVariable("revision") Integer revision, @RequestBody WikiRequest request, HttpServletRequest http) throws Throwable {
		ApiResponses.requireLogin(loginUser);
		spacePermissionService.requireEditWiki(loginUser, wikiIdx);
		if (request.getBaseRevision() == null) {
			throw ApiException.badRequest("지금 리비전(baseRevision)이 없습니다.");
		}
		int next = markdownWikiService.restore(loginUser, wikiIdx, revision, request.getBaseRevision(), http.getRemoteAddr());
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("wikiIdx", wikiIdx);
		data.put("revision", next);
		return ApiResponses.ok(data);
	}

	private static List<Map<String, Object>> headings(RenderedMarkdown rendered) {
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		for (RenderedMarkdown.Heading h : rendered.getHeadings()) {
			Map<String, Object> item = new LinkedHashMap<String, Object>();
			item.put("level", h.getLevel());
			item.put("text", h.getText());
			item.put("id", h.getId());
			list.add(item);
		}
		return list;
	}

	public static class RenderRequest {
		private String markdown;

		public String getMarkdown() {
			return markdown;
		}

		public void setMarkdown(String markdown) {
			this.markdown = markdown;
		}
	}

	public static class WikiRequest {
		private String title;
		private String markdown;
		private List<String> tags;
		private String editReason;
		private Integer baseRevision;
		private Integer parentIdx;
		private List<String> uploads;

		public Integer getParentIdx() {
			return parentIdx;
		}

		public void setParentIdx(Integer parentIdx) {
			this.parentIdx = parentIdx;
		}

		public List<String> getUploads() {
			return uploads;
		}

		public void setUploads(List<String> uploads) {
			this.uploads = uploads;
		}

		public String getTitle() {
			return title;
		}

		public void setTitle(String title) {
			this.title = title;
		}

		public String getMarkdown() {
			return markdown;
		}

		public void setMarkdown(String markdown) {
			this.markdown = markdown;
		}

		public List<String> getTags() {
			return tags;
		}

		public void setTags(List<String> tags) {
			this.tags = tags;
		}

		public String getEditReason() {
			return editReason;
		}

		public void setEditReason(String editReason) {
			this.editReason = editReason;
		}

		public Integer getBaseRevision() {
			return baseRevision;
		}

		public void setBaseRevision(Integer baseRevision) {
			this.baseRevision = baseRevision;
		}
	}
}
