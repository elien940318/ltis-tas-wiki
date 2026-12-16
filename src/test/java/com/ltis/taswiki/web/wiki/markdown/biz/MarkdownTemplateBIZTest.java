package com.ltis.taswiki.web.wiki.markdown.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;

/** 템플릿 이름·원문 검사와 고치기·지우기 권한 (81, R-082) */
public class MarkdownTemplateBIZTest {

	private static MemberSessionVo user(int userIdx, int grade) {
		MemberSessionVo u = new MemberSessionVo();
		u.setWeUserIdx(userIdx);
		u.setWeGrade(grade);
		return u;
	}

	@Test
	public void 고치기는_작성자와_관리자만() {
		assertTrue(MarkdownTemplateBIZ.canEdit(user(7, 1), 7));
		assertTrue(MarkdownTemplateBIZ.canEdit(user(1, 9), 7));
		assertFalse(MarkdownTemplateBIZ.canEdit(user(8, 3), 7));
		assertFalse(MarkdownTemplateBIZ.canEdit(user(8, 1), null));
		assertFalse(MarkdownTemplateBIZ.canEdit(null, 7));
	}

	@Test
	public void 이름은_앞뒤_공백을_지우고_빈_이름과_긴_이름은_400() {
		assertEquals("개선 보고서", MarkdownTemplateBIZ.cleanName("  개선 보고서 "));
		StringBuilder longName = new StringBuilder();
		for (int i = 0; i <= MarkdownTemplateBIZ.NAME_MAX; i++) {
			longName.append('a');
		}
		for (String bad : new String[] { null, "", "   ", longName.toString() }) {
			try {
				MarkdownTemplateBIZ.cleanName(bad);
				fail("400이어야 함");
			} catch (ApiException e) {
				assertEquals(400, e.getStatus());
			}
		}
	}

	@Test
	public void 빈_본문과_긴_본문은_400() {
		MarkdownTemplateBIZ.checkMarkdown("## 항목");
		StringBuilder longText = new StringBuilder();
		for (int i = 0; i <= MarkdownRenderer.MAX_LENGTH; i++) {
			longText.append('a');
		}
		for (String bad : new String[] { null, "", " \n ", longText.toString() }) {
			try {
				MarkdownTemplateBIZ.checkMarkdown(bad);
				fail("400이어야 함");
			} catch (ApiException e) {
				assertEquals(400, e.getStatus());
			}
		}
	}
}
