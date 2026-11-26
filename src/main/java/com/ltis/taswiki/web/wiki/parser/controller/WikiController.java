/**
 * @FileName  : WikiContoller.java
 * @Project   : NightHawk
 * @Date      : 2012. 7. 4.
 * @작성자    : @author yion

 * @변경이력     : 47-legacy-wiki-removal(2026-11-26) 옛 위키 화면(JSP)·저장 경로·옛 태그 파서를 지우고 옛 주소만 React 화면으로 이동시킨다.
 *                 옛 형식(GLIDER) 문서도 React가 안내·원문으로 보여 주고, 수정하면 마크다운 문서가 된다(사용자 결정)
 * @프로그램 설명   : 위키 옛 주소(메뉴·북마크·문서 안 링크가 쓴다)
 */
package com.ltis.taswiki.web.wiki.parser.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * 옛 위키 주소. 권한은 이동한 React 화면이 부르는 API가 검사한다.
 */
@Controller
@RequestMapping(value = "/wiki")
public class WikiController {

	/** 내 위키 목록(34) */
	@RequestMapping(value = "/mywiki", method = RequestMethod.GET)
	public String myWikiList() {
		return "redirect:/app/my/wikis";
	}

	/** 보기·PDF 화면·전체 화면 → React 보기(인쇄·전체 화면은 그 화면에서) */
	@RequestMapping(value = { "/{wikiIdx:\\d+}", "/pdf/{wikiIdx:\\d+}", "/fullscreen/{wikiIdx:\\d+}" }, method = RequestMethod.GET)
	public String view(@PathVariable("wikiIdx") int wikiIdx) {
		return "redirect:/app/wikis/" + wikiIdx;
	}

	@RequestMapping(value = "/edit/{wikiIdx:\\d+}", method = RequestMethod.GET)
	public String edit(@PathVariable("wikiIdx") int wikiIdx) {
		return "redirect:/app/wikis/" + wikiIdx + "/edit";
	}

	@RequestMapping(value = { "/new/{spaceIdx:\\d+}", "/editor/{spaceIdx:\\d+}" }, method = RequestMethod.GET)
	public String create(@PathVariable("spaceIdx") int spaceIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/wikis/new";
	}

	@RequestMapping(value = "/new/{spaceIdx:\\d+}/{parentIdx:\\d+}", method = RequestMethod.GET)
	public String createChild(@PathVariable("spaceIdx") int spaceIdx, @PathVariable("parentIdx") int parentIdx) {
		return "redirect:/app/spaces/" + spaceIdx + "/wikis/new?parent=" + parentIdx;
	}

	/** 리비전 목록·비교 → React 리비전 기록 */
	@RequestMapping(value = { "/engine/{wikiIdx:\\d+}", "/diff/{wikiIdx:\\d+}/**" }, method = RequestMethod.GET)
	public String revisions(@PathVariable("wikiIdx") int wikiIdx) {
		return "redirect:/app/wikis/" + wikiIdx + "/revisions";
	}
}
