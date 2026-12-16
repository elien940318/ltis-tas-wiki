package com.ltis.taswiki.web.wiki.delete.biz;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;

/** 위키 삭제 권한(처음 쓴 사람·등급·공간 수정 권한)과 하위 글 수 (43-author-wiki-delete, R-051) */
public class WikiDeleteBIZTest {

	private static MemberSessionVo user(int idx, int grade) {
		MemberSessionVo vo = new MemberSessionVo(idx, "u" + idx, "회원" + idx);
		vo.setWeGrade(grade);
		return vo;
	}

	@Test
	public void 처음_쓴_사람은_수정_권한이_있으면_지울_수_있다() {
		assertTrue(WikiDeleteBIZ.canDelete(user(5, 1), 5, true));
		assertTrue(WikiDeleteBIZ.canDelete(user(5, 1), Long.valueOf(5), true)); // DB 숫자 형식이 달라도
		assertFalse(WikiDeleteBIZ.canDelete(user(5, 1), 5, false)); // 공간 수정 권한이 없으면
		assertFalse(WikiDeleteBIZ.canDelete(user(6, 1), 5, true)); // 남의 글
		assertFalse(WikiDeleteBIZ.canDelete(user(6, 1), null, true));
		assertFalse(WikiDeleteBIZ.canDelete(MemberSessionVo.GUEST_USER, 0, true));
	}

	@Test
	public void 등급_3_8_9는_남의_글도_지울_수_있다() {
		for (int grade : new int[] { 3, 8, 9 }) {
			assertTrue(WikiDeleteBIZ.canDelete(user(6, grade), 5, true));
			assertFalse(WikiDeleteBIZ.canDelete(user(6, grade), 5, false));
		}
		assertFalse(WikiDeleteBIZ.canDelete(user(6, 2), 5, true));
	}

	private static Map<String, Object> row(int wikiIdx, int depth) {
		Map<String, Object> r = new LinkedHashMap<String, Object>();
		r.put("wikiIdx", wikiIdx);
		r.put("depthIdx", depth);
		return r;
	}

	@Test
	public void 하위_글은_뒤에_이어지는_더_깊은_문서() {
		// 글타래: 10(0) ─ 11(1) ─ 12(2), 13(1) / 다음 같은 깊이가 나오면 끝
		List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
		rows.add(row(10, 0));
		rows.add(row(11, 1));
		rows.add(row(12, 2));
		rows.add(row(13, 1));
		assertEquals(3, WikiDeleteBIZ.countChildren(10, rows));
		assertEquals(1, WikiDeleteBIZ.countChildren(11, rows));
		assertEquals(0, WikiDeleteBIZ.countChildren(12, rows));
		assertEquals(0, WikiDeleteBIZ.countChildren(13, rows));
		assertEquals(0, WikiDeleteBIZ.countChildren(99, rows)); // 글타래에 없음
	}
}
