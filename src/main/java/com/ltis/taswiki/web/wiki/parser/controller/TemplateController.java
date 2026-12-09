/**
 * @FileName  : TemplateController.java
 * @Project   : NightHawk
 * @Date      : 2012. 10. 26.
 * @작성자      : @author yion

 * @변경이력    : 47-legacy-wiki-removal(2026-11-26) 옛 템플릿 저장·삭제·불러오기(옛 태그 파서)를 지움. 템플릿은 React와 /api/markdown/templates
 * @프로그램 설명 : 템플릿 옛 주소
 */
package com.ltis.taswiki.web.wiki.parser.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 옛 템플릿 주소를 React 템플릿 화면(/app/templates)으로 이동시킨다.
 *
 * @author yion
 */
@Controller
public class TemplateController {

	@RequestMapping(value = "/template", method = RequestMethod.GET)
	public String templateNew() {
		return "redirect:/app/templates/new";
	}

	@RequestMapping(value = "/template/list", method = RequestMethod.GET)
	public String templateList() {
		return "redirect:/app/templates";
	}

	@RequestMapping(value = "/template/view/{weTemplateIdx:\\d+}", method = RequestMethod.GET)
	public String templateView(@PathVariable("weTemplateIdx") int weTemplateIdx) {
		return "redirect:/app/templates/" + weTemplateIdx;
	}
}
