package com.ltis.taswiki.api;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 서버에서 나누는 목록의 한 번에 볼 개수 (56-list-paging, R-055). 화면의 선택 상자와 같은 값만 받는다.
 * 큰 값으로 서버를 무겁게 하지 못하게 정해진 값 밖은 기본값으로 한다. 기본값은 화면의 처음 값과 같은 20(57-page-size-global).
 */
public final class PageSizes {

	public static final int DEFAULT = 20;

	public static final List<Integer> ALLOWED = Collections.unmodifiableList(Arrays.asList(10, 20, 50, 100));

	private PageSizes() {
	}

	/** 10·20·50·100이면 그대로, 없거나 다른 값이면 20 */
	public static int of(Integer size) {
		return size != null && ALLOWED.contains(size) ? size : DEFAULT;
	}
}
