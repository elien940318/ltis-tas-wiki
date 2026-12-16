package com.ltis.taswiki.web.wiki.markdown.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;

/** 마크다운 위키 첨부의 이름·종류 판정 (32) */
public class MarkdownFileBIZTest {

	@Test
	public void 저장_이름만_주소로_받는다() {
		assertTrue(MarkdownFileBIZ.isValidSaveName("20261125123456789012.png"));
		assertFalse(MarkdownFileBIZ.isValidSaveName("../20261125123456789.png"));
		assertFalse(MarkdownFileBIZ.isValidSaveName("20261125123456789.PNG")); // 저장 이름의 확장자는 소문자
		assertFalse(MarkdownFileBIZ.isValidSaveName("a.png"));
		assertFalse(MarkdownFileBIZ.isValidSaveName("20261125123456789"));
		assertFalse(MarkdownFileBIZ.isValidSaveName(null));
	}

	@Test
	public void 이미지만_바로_보이고_HTML_SWF는_내려받기() {
		assertEquals("image/png", MarkdownFileBIZ.imageContentType("1.png"));
		assertEquals("image/jpeg", MarkdownFileBIZ.imageContentType("1.JPG"));
		assertNull(MarkdownFileBIZ.imageContentType("1.html"));
		assertNull(MarkdownFileBIZ.imageContentType("1.htm"));
		assertNull(MarkdownFileBIZ.imageContentType("1.swf"));
		assertNull(MarkdownFileBIZ.imageContentType("1.svg"));
		assertNull(MarkdownFileBIZ.imageContentType("noext"));
	}

	@Test
	public void 원래_이름은_컬럼_길이에_맞추고_확장자는_남긴다() {
		assertEquals("보고서.pdf", MarkdownFileBIZ.fitName("C:\\Users\\me\\보고서.pdf"));
		StringBuilder longName = new StringBuilder();
		for (int i = 0; i < 80; i++) {
			longName.append('가');
		}
		String fitted = MarkdownFileBIZ.fitName(longName + ".xlsx");
		assertEquals(MarkdownFileBIZ.NAME_MAX, fitted.length());
		assertTrue(fitted.endsWith(".xlsx"));
	}

	@Test
	public void 저장할_때의_첨부_목록() {
		assertEquals(Arrays.asList("20261125000000001.png", "20261125000000002.zip"), MarkdownFileBIZ.cleanSaveNames(
				Arrays.asList(" 20261125000000001.png", "", null, "20261125000000002.zip", "20261125000000001.png")));
		assertEquals(0, MarkdownFileBIZ.cleanSaveNames(null).size());
		try {
			MarkdownFileBIZ.cleanSaveNames(Arrays.asList("../../etc/passwd"));
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
		List<String> many = new ArrayList<String>();
		for (int i = 0; i <= MarkdownFileBIZ.UPLOADS_PER_SAVE_MAX; i++) {
			many.add("202611250000000" + (100 + i) + ".png");
		}
		try {
			MarkdownFileBIZ.cleanSaveNames(many);
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	@Test
	public void 데이터_폴더_밖은_가리키지_않는다() {
		String root = new File("target/test-root").getAbsolutePath();
		File ok = MarkdownFileBIZ.resolve(root, "/3/20261125/", "20261125000000001.png");
		assertNotNull(ok);
		assertTrue(ok.getPath().endsWith("20261125000000001.png"));
		assertNull(MarkdownFileBIZ.resolve(root, "/../../", "20261125000000001.png"));
	}

	@Test
	public void 하위_글_자리() {
		assertEquals(4, MarkdownWikiBIZ.childPosition(4, 9)); // 다음 형제 자리에 끼운다
		assertEquals(10, MarkdownWikiBIZ.childPosition(null, 9)); // 글타래 끝
		assertEquals(1, MarkdownWikiBIZ.childPosition(null, 0));
	}

	@Test
	public void 템플릿_이름과_지우기_권한() {
		assertEquals("회의록", MarkdownTemplateBIZ.cleanName("  회의록 "));
		try {
			MarkdownTemplateBIZ.cleanName("  ");
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
		com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo user = new com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo();
		user.setWeUserIdx(3);
		user.setWeGrade(1);
		assertTrue(MarkdownTemplateBIZ.canDelete(user, 3));
		assertFalse(MarkdownTemplateBIZ.canDelete(user, 4));
		assertFalse(MarkdownTemplateBIZ.canDelete(user, null));
		user.setWeGrade(9);
		assertTrue(MarkdownTemplateBIZ.canDelete(user, 4));
	}
}
