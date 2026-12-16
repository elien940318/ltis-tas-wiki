package com.ltis.taswiki.api;

import org.springframework.beans.factory.annotation.Autowired;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownTemplateSVC;
import com.ltis.taswiki.web.wiki.markdown.biz.MarkdownTemplateBIZ;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import com.ltis.taswiki.web.system.argumentresolver.LoginUser;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/**
 * 마크다운 템플릿 API (32-markdown-wiki-extras). 템플릿은 공간에 딸리지 않아 로그인만 보면 읽을 수 있다(옛 템플릿과 같음).
 * 지우기·고치기(81, R-082)는 작성자·관리자. 옛 템플릿(GLIDER)은 여기서 보이지 않는다.
 */
@Controller
public class MarkdownTemplateApiController {

	@Autowired
	private MarkdownTemplateSVC markdownTemplateSVC;

	@RequestMapping(value = "/api/markdown/templates", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> list(@LoginUser MemberSessionVo loginUser) {
		ApiResponses.requireLogin(loginUser);
		List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
		for (Map<String, Object> row : markdownTemplateSVC.list()) {
			Map<String, Object> item = new LinkedHashMap<String, Object>(row);
			item.put("canDelete", MarkdownTemplateBIZ.canDelete(loginUser, row.get("authorIdx")));
			item.put("canEdit", MarkdownTemplateBIZ.canEdit(loginUser, row.get("authorIdx")));
			items.add(item);
		}
		return ApiResponses.ok(items);
	}

	@RequestMapping(value = "/api/markdown/templates/{templateIdx}", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> get(@LoginUser MemberSessionVo loginUser, @PathVariable("templateIdx") Integer templateIdx) {
		ApiResponses.requireLogin(loginUser);
		Map<String, Object> row = markdownTemplateSVC.get(templateIdx);
		Map<String, Object> data = new LinkedHashMap<String, Object>(row);
		data.put("canEdit", MarkdownTemplateBIZ.canEdit(loginUser, row.get("authorIdx")));
		data.put("canDelete", MarkdownTemplateBIZ.canDelete(loginUser, row.get("authorIdx")));
		return ApiResponses.ok(data);
	}

	@RequestMapping(value = "/api/markdown/templates", method = RequestMethod.POST)
	@ResponseBody
	public Map<String, Object> create(@LoginUser MemberSessionVo loginUser, @RequestBody TemplateRequest request) {
		ApiResponses.requireLogin(loginUser);
		int idx = markdownTemplateSVC.create(loginUser, request.getName(), request.getMarkdown());
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("templateIdx", idx);
		return ApiResponses.ok(data);
	}

	/** 이름·원문 고치기(81, R-082). 작성자·관리자 */
	@RequestMapping(value = "/api/markdown/templates/{templateIdx}", method = RequestMethod.PUT)
	@ResponseBody
	public Map<String, Object> update(@LoginUser MemberSessionVo loginUser, @PathVariable("templateIdx") Integer templateIdx,
			@RequestBody TemplateRequest request) {
		ApiResponses.requireLogin(loginUser);
		markdownTemplateSVC.update(loginUser, templateIdx, request.getName(), request.getMarkdown());
		Map<String, Object> data = new LinkedHashMap<String, Object>();
		data.put("templateIdx", templateIdx);
		return ApiResponses.ok(data);
	}

	@RequestMapping(value = "/api/markdown/templates/{templateIdx}", method = RequestMethod.DELETE)
	@ResponseBody
	public Map<String, Object> delete(@LoginUser MemberSessionVo loginUser, @PathVariable("templateIdx") Integer templateIdx) {
		ApiResponses.requireLogin(loginUser);
		markdownTemplateSVC.delete(loginUser, templateIdx);
		return ApiResponses.ok(null);
	}

	public static class TemplateRequest {
		private String name;
		private String markdown;

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getMarkdown() {
			return markdown;
		}

		public void setMarkdown(String markdown) {
			this.markdown = markdown;
		}
	}
}
