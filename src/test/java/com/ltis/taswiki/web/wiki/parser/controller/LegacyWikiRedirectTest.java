package com.ltis.taswiki.web.wiki.parser.controller;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** 옛 위키·템플릿 주소는 React 화면으로 이동만 한다 (47-legacy-wiki-removal) */
public class LegacyWikiRedirectTest {

	@Test
	public void 옛_위키_주소() {
		WikiController c = new WikiController();
		assertEquals("redirect:/app/wikis/7", c.view(7));
		assertEquals("redirect:/app/wikis/7/edit", c.edit(7));
		assertEquals("redirect:/app/spaces/2/wikis/new", c.create(2));
		assertEquals("redirect:/app/spaces/2/wikis/new?parent=7", c.createChild(2, 7));
		assertEquals("redirect:/app/wikis/7/revisions", c.revisions(7));
		assertEquals("redirect:/app/my/wikis", c.myWikiList());
	}

	@Test
	public void 옛_템플릿_주소() {
		TemplateController c = new TemplateController();
		assertEquals("redirect:/app/templates/new", c.templateNew());
		assertEquals("redirect:/app/templates", c.templateList());
		assertEquals("redirect:/app/templates/3", c.templateView(3));
	}
}
