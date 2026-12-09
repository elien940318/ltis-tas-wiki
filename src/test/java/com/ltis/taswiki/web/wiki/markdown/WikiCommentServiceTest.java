package com.ltis.taswiki.web.wiki.markdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;

/** 위키 댓글 값 검사 (31). 잠금 문서 판정은 R-077에서 기능과 함께 지웠다 */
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
}
