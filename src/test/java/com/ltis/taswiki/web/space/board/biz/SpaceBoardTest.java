package com.ltis.taswiki.web.space.board.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.util.Collections;

import org.junit.Test;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.PageSizes;
import com.ltis.taswiki.web.space.controller.BoardController;
import com.ltis.taswiki.web.space.board.biz.SpaceBoardBIZ;
import com.ltis.taswiki.web.space.board.biz.dao.vo.PostForm;

/** 게시글 입력 검사, 쪽 계산, 옛 주소 이동 (38-space-board-screens) */
public class SpaceBoardTest {

	private static PostForm form(String title, String text) {
		PostForm f = new PostForm();
		f.setTitle(title);
		f.setText(text);
		return f;
	}

	private static void assertBadRequest(Runnable r) {
		try {
			r.run();
			fail("400이어야 한다");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}

	private static String repeat(String s, int n) {
		return String.join("", Collections.nCopies(n, s));
	}

	@Test
	public void 제목_본문은_앞뒤_공백을_빼고_길이를_검사한다() {
		PostForm f = form("  공지  ", "\n첫 줄\n둘째 줄\n ").normalize();
		assertEquals("공지", f.getTitle());
		assertEquals("첫 줄\n둘째 줄", f.getText()); // 안쪽 줄바꿈은 그대로

		assertBadRequest(() -> form("   ", "본문").normalize());
		assertBadRequest(() -> form(null, "본문").normalize());
		assertBadRequest(() -> form("제목", " ").normalize());
		assertBadRequest(() -> form(repeat("가", PostForm.TITLE_MAX + 1), "본문").normalize());
		assertBadRequest(() -> form("제목", repeat("a", PostForm.TEXT_MAX + 1)).normalize());

		assertEquals(PostForm.TITLE_MAX, form(repeat("가", PostForm.TITLE_MAX), "본문").normalize().getTitle().length());
		assertEquals("<script>alert(1)</script>", form("<script>alert(1)</script>", "x").normalize().getTitle()); // 저장 값은 원문
	}

	@Test
	public void 댓글은_1000자까지() {
		assertEquals("좋아요", PostForm.comment("  좋아요 "));
		assertBadRequest(() -> PostForm.comment(" "));
		assertBadRequest(() -> PostForm.comment(null));
		assertBadRequest(() -> PostForm.comment(repeat("a", PostForm.COMMENT_MAX + 1)));
		assertEquals(PostForm.COMMENT_MAX, PostForm.comment(repeat("a", PostForm.COMMENT_MAX)).length());
	}

	@Test
	public void 쪽_계산은_고른_개수_단위() {
		assertEquals(0, SpaceBoardBIZ.totalPages(0, 10));
		assertEquals(1, SpaceBoardBIZ.totalPages(1, 10));
		assertEquals(1, SpaceBoardBIZ.totalPages(10, 10));
		assertEquals(2, SpaceBoardBIZ.totalPages(11, 10));
		assertEquals(3, SpaceBoardBIZ.totalPages(101, 50));
		assertEquals(0, SpaceBoardBIZ.offset(1, 10));
		assertEquals(20, SpaceBoardBIZ.offset(3, 10));
		assertEquals(200, SpaceBoardBIZ.offset(3, 100));
		assertEquals(Integer.MAX_VALUE, SpaceBoardBIZ.offset(Integer.MAX_VALUE, 100)); // 넘침 없이
	}

	@Test
	public void 한_번에_볼_개수는_정한_값만_받는다() {
		assertEquals(20, PageSizes.of(null)); // 처음 값(57)
		assertEquals(10, PageSizes.of(10));
		assertEquals(20, PageSizes.of(20));
		assertEquals(50, PageSizes.of(50));
		assertEquals(100, PageSizes.of(100));
		assertEquals(20, PageSizes.of(0));
		assertEquals(20, PageSizes.of(-20));
		assertEquals(20, PageSizes.of(30));
		assertEquals(20, PageSizes.of(1000000));
	}

	@Test
	public void 옛_게시판_주소는_새_화면으로_이동한다() {
		BoardController c = new BoardController();
		assertEquals("redirect:/app/spaces/3/board", c.list(3));
		assertEquals("redirect:/app/spaces/3/board/new", c.createForm(3));
		assertEquals("redirect:/app/spaces/3/board/15", c.show(3, 15));
		assertEquals("redirect:/app/spaces/3/board/15/edit", c.updateForm(3, 15));
	}
}
