package com.ltis.taswiki.web.wiki.markdown.biz.dao.vo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;

/** 마크다운 위키 저장 값 검사 (R-016 8단계) */
public class WikiDraftTest {

	@Test
	public void 원문은_그대로_제목과_태그는_정리() {
		String md = "  # 제목\r\n\r\n본문  \n";
		WikiDraft d = WikiDraft.of("  문서  ", md, Arrays.asList(" a ", "", "b", "a", null), "  사유 ");
		assertEquals("문서", d.getTitle());
		assertEquals(md, d.getMarkdown());
		assertEquals(Arrays.asList("a", "b"), d.getTags());
		assertEquals("사유", d.getEditReason());
	}

	@Test
	public void 태그와_사유는_없어도_된다() {
		WikiDraft d = WikiDraft.of("t", "", null, null);
		assertEquals(0, d.getTags().size());
		assertEquals("", d.getEditReason());
	}

	@Test
	public void 틀린_값은_400() {
		List<String> manyTags = new ArrayList<String>();
		for (int i = 0; i <= WikiDraft.TAG_COUNT_MAX; i++) {
			manyTags.add("t" + i);
		}
		assertBadRequest(null, "x", null, null);
		assertBadRequest("   ", "x", null, null);
		assertBadRequest(repeat('가', WikiDraft.TITLE_MAX + 1), "x", null, null);
		assertBadRequest("t", null, null, null);
		assertBadRequest("t", repeat('a', MarkdownRenderer.MAX_LENGTH + 1), null, null);
		assertBadRequest("t", "x", Arrays.asList(repeat('a', WikiDraft.TAG_MAX + 1)), null);
		assertBadRequest("t", "x", manyTags, null);
		assertBadRequest("t", "x", null, repeat('a', WikiDraft.REASON_MAX + 1));
	}

	private static void assertBadRequest(String title, String md, List<String> tags, String reason) {
		try {
			WikiDraft.of(title, md, tags, reason);
			fail("400이어야 함: title=" + title);
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	private static String repeat(char c, int n) {
		StringBuilder sb = new StringBuilder(n);
		for (int i = 0; i < n; i++) {
			sb.append(c);
		}
		return sb.toString();
	}
}
