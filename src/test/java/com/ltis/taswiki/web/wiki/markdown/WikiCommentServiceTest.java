package com.ltis.taswiki.web.wiki.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/** 위키 댓글 값 검사와 잠금 문서 판정 (31) */
public class WikiCommentServiceTest {

	@Test
	public void 댓글은_앞뒤_공백만_지운다() {
		assertEquals("<b>안녕</b>  하세요", WikiCommentService.clean("  <b>안녕</b>  하세요\n"));
	}

	@Test
	public void 빈_댓글과_긴_댓글은_400() {
		StringBuilder longText = new StringBuilder();
		for (int i = 0; i <= WikiCommentService.TEXT_MAX; i++) {
			longText.append('a');
		}
		for (String bad : new String[] { null, "", "   ", longText.toString() }) {
			try {
				WikiCommentService.clean(bad);
				fail("400이어야 함");
			} catch (ApiException e) {
				assertEquals(400, e.getStatus());
			}
		}
	}

	@Test
	public void 잠금은_보호_상태_2_수정은_등급_3_이상() {
		assertTrue(MarkdownWikiService.isProtected("2"));
		assertFalse(MarkdownWikiService.isProtected("0"));
		assertFalse(MarkdownWikiService.isProtected("1"));
		assertFalse(MarkdownWikiService.isProtected(null));
		assertFalse(MarkdownWikiService.canEditProtected(member(1)));
		assertTrue(MarkdownWikiService.canEditProtected(member(3)));
		assertTrue(MarkdownWikiService.canEditProtected(member(9)));
		assertFalse(MarkdownWikiService.canEditProtected(member(null)));
	}

	private static MemberSessionVo member(Integer grade) {
		MemberSessionVo m = new MemberSessionVo();
		m.setWeGrade(grade);
		return m;
	}
}
