package com.ltis.taswiki.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

/** 내 그룹 API의 회원 번호 목록 읽기 (82, R-083) */
public class MyGroupApiControllerTest {

	@Test
	public void 쉼표로_구분한_번호를_읽는다() {
		assertEquals(Arrays.asList(2, 9), MyGroupApiController.ids(" 2, 9 ,"));
		assertEquals(Collections.emptyList(), MyGroupApiController.ids(null));
		assertEquals(Collections.emptyList(), MyGroupApiController.ids(""));
	}

	@Test
	public void 숫자가_아니면_400() {
		try {
			MyGroupApiController.ids("2,x");
			fail("400이어야 함");
		} catch (ApiException e) {
			assertEquals(400, e.getStatus());
		}
	}
}
