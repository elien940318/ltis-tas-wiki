package com.ltis.taswiki.web.space.view.biz.dao.vo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.ltis.taswiki.api.WikiTreeNodeVo;

/**
 * 공간 메인 위키 트리 (35-space-view-screens): 글타래(parent=글타래 번호, order=순서, depth=깊이)로 묶기,
 * 맨 위 묶음 정렬, 맨 위 문서가 지워진 글타래, 10개 단위 페이지
 */
public class WikiTreeTest {

	/** thread: 글타래 번호(맨 위 문서는 자기 번호) */
	private static WikiTreeNodeVo node(int idx, Integer thread, int order, int depth, String updatedAt) {
		WikiTreeNodeVo n = new WikiTreeNodeVo();
		n.setWikiIdx(idx);
		n.setParentIdx(thread);
		n.setOrderIdx(order);
		n.setDepthIdx(depth);
		n.setTitle("w" + idx);
		n.setUpdatedAt(updatedAt);
		return n;
	}

	private static final String D = "2026-11-01 00:00:00";

	private static List<Integer> ids(List<WikiTreeNodeVo> nodes) {
		List<Integer> ids = new ArrayList<Integer>();
		for (WikiTreeNodeVo n : nodes) {
			ids.add(n.getWikiIdx());
		}
		return ids;
	}

	@Test
	public void 글타래_순서와_깊이로_하위_문서를_묶는다() {
		// 글타래 1: 1 ─ 2 ─ 4 / └ 3   (순서 0,1,2,3 / 깊이 0,1,2,1). 행은 섞여서 와도 된다
		List<WikiTreeNodeVo> roots = WikiTree.build(new ArrayList<WikiTreeNodeVo>(Arrays.asList(
				node(3, 1, 3, 1, D),
				node(1, 1, 0, 0, D),
				node(4, 1, 2, 2, D),
				node(2, 1, 1, 1, D))));
		assertEquals(Arrays.asList(1), ids(roots));
		assertEquals(Arrays.asList(2, 3), ids(roots.get(0).getChildren()));
		assertEquals(Arrays.asList(4), ids(roots.get(0).getChildren().get(0).getChildren()));
		assertTrue(roots.get(0).getChildren().get(1).getChildren().isEmpty());
	}

	@Test
	public void 글타래마다_따로_묶고_맨_위는_묶음_안에서_가장_최근에_바뀐_순서() {
		List<WikiTreeNodeVo> roots = WikiTree.build(new ArrayList<WikiTreeNodeVo>(Arrays.asList(
				node(1, 1, 0, 0, "2026-11-01 00:00:00"),
				node(5, 1, 1, 1, "2026-11-20 00:00:00"), // 글타래 1의 하위 문서가 가장 최근
				node(2, 2, 0, 0, "2026-11-10 00:00:00"),
				node(3, 3, 0, 0, "2026-11-10 00:00:00")))); // 2와 같은 날이면 번호가 큰 것부터
		assertEquals(Arrays.asList(1, 3, 2), ids(roots));
		assertEquals(Arrays.asList(5), ids(roots.get(0).getChildren()));
	}

	@Test
	public void 맨_위_문서가_지워진_글타래는_가장_얕은_문서들이_맨_위() {
		// 글타래 1의 맨 위 문서(1)는 지워져 목록에 없다: 2(깊이 1) 아래 3(깊이 2), 4(깊이 1)
		List<WikiTreeNodeVo> roots = WikiTree.build(new ArrayList<WikiTreeNodeVo>(Arrays.asList(
				node(2, 1, 1, 1, "2026-11-02 00:00:00"),
				node(3, 1, 2, 2, "2026-11-02 00:00:00"),
				node(4, 1, 3, 1, "2026-11-03 00:00:00"))));
		assertEquals(Arrays.asList(4, 2), ids(roots));
		assertEquals(Arrays.asList(3), ids(roots.get(1).getChildren()));
	}

	@Test
	public void 글타래_번호가_없으면_자기_번호를_글타래로() {
		List<WikiTreeNodeVo> roots = WikiTree.build(new ArrayList<WikiTreeNodeVo>(Arrays.asList(
				node(7, null, 0, 0, "2026-11-02 00:00:00"),
				node(8, 0, 0, 0, "2026-11-01 00:00:00"))));
		assertEquals(Arrays.asList(7, 8), ids(roots));
	}

	@Test
	public void 맨_위_문서_10개_단위로_페이지를_나눈다() {
		List<WikiTreeNodeVo> rows = new ArrayList<WikiTreeNodeVo>();
		for (int i = 1; i <= 23; i++) {
			rows.add(node(i, i, 0, 0, String.format("2026-11-%02d 00:00:00", i)));
		}
		rows.add(node(100, 1, 1, 1, "2026-10-01 00:00:00")); // 하위 문서는 개수에 넣지 않는다
		List<WikiTreeNodeVo> roots = WikiTree.build(rows);

		WikiTree.Page first = WikiTree.page(roots, 1, 10);
		assertEquals(23, first.getTotalRoots());
		assertEquals(3, first.getTotalPages());
		assertEquals(10, first.getPageSize());
		assertEquals(10, first.getItems().size());
		assertEquals(Integer.valueOf(23), first.getItems().get(0).getWikiIdx());

		WikiTree.Page last = WikiTree.page(roots, 3, 10);
		assertEquals(Arrays.asList(3, 2, 1), ids(last.getItems()));
		assertEquals(Arrays.asList(100), ids(last.getItems().get(2).getChildren()));

		assertTrue(WikiTree.page(roots, 4, 10).getItems().isEmpty());
		assertTrue(WikiTree.page(roots, Integer.MAX_VALUE, 10).getItems().isEmpty()); // 넘침 없이 빈 페이지
		assertEquals(1, WikiTree.page(roots, 0, 10).getPage()); // 1보다 작으면 첫 페이지

		WikiTree.Page wide = WikiTree.page(roots, 1, 20); // 고른 개수(56)
		assertEquals(20, wide.getPageSize());
		assertEquals(2, wide.getTotalPages());
		assertEquals(20, wide.getItems().size());
		assertEquals(3, WikiTree.page(roots, 2, 20).getItems().size());
		assertEquals(1, WikiTree.page(roots, 1, 50).getTotalPages());
	}

	@Test
	public void 위키가_없으면_빈_페이지() {
		WikiTree.Page p = WikiTree.page(WikiTree.build(new ArrayList<WikiTreeNodeVo>()), 1, 10);
		assertEquals(0, p.getTotalRoots());
		assertEquals(0, p.getTotalPages());
		assertTrue(p.getItems().isEmpty());
	}
}
