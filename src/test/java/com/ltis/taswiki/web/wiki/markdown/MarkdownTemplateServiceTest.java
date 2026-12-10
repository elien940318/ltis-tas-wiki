package com.ltis.taswiki.web.wiki.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/** 템플릿 이름·원문 검사와 고치기·지우기 권한 (81, R-082) */
public class MarkdownTemplateServiceTest {

	private static MemberSessionVo user(int userIdx, int grade) {
		MemberSessionVo u = new MemberSessionVo();
		u.setWeUserIdx(userIdx);
		u.setWeGrade(grade);
		return u;
	}

	@Test
	public void 고치기는_작성자와_관리자만() {
		assertTrue(MarkdownTemplateService.canEdit(user(7, 1), 7));
		assertTrue(MarkdownTemplateService.canEdit(user(1, 9), 7));
		assertFalse(MarkdownTemplateService.canEdit(user(8, 3), 7));
		assertFalse(MarkdownTemplateService.canEdit(user(8, 1), null));
		assertFalse(MarkdownTemplateService.canEdit(null, 7));
	}

	@Test
	public void 이름은_앞뒤_공백을_지우고_빈_이름과_긴_이름은_400() {
		assertEquals("개선 보고서", MarkdownTemplateService.cleanName("  개선 보고서 "));
		StringBuilder longName = new StringBuilder();
		for (int i = 0; i <= MarkdownTemplateService.NAME_MAX; i++) {
			longName.append('a');
		}
		for (String bad : new String[] { null, "", "   ", longName.toString() }) {
			try {
				MarkdownTemplateService.cleanName(bad);
				fail("400이어야 함");
			} catch (ApiException e) {
				assertEquals(400, e.getStatus());
			}
		}
	}

	@Test
	public void 빈_본문과_긴_본문은_400() {
		MarkdownTemplateService.checkMarkdown("## 항목");
		StringBuilder longText = new StringBuilder();
		for (int i = 0; i <= MarkdownRenderer.MAX_LENGTH; i++) {
			longText.append('a');
		}
		for (String bad : new String[] { null, "", " \n ", longText.toString() }) {
			try {
				MarkdownTemplateService.checkMarkdown(bad);
				fail("400이어야 함");
			} catch (ApiException e) {
				assertEquals(400, e.getStatus());
			}
		}
	}
}
