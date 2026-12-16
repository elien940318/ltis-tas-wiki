package com.ltis.taswiki.web.space.view.biz.dao.vo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.ltis.taswiki.api.WikiTreeNodeVo;

/**
 * 공간 위키를 상하위 관계로 묶고 맨 위 문서 단위로 페이지를 나눈다 (35-space-view-screens, 사용자 결정 2026-11-25).
 *
 * 위키의 상하위는 옛 게시판 답글 방식으로 저장되어 있다(옛 공간 메인 쿼리, 35에서 지움. 하위 글 저장은 32 MarkdownWikiBIZ.placeChild):
 * - we_wiki_parent_idx = 글타래 번호(맨 위 문서의 번호. 맨 위 문서는 자기 번호, MarkdownWiki.setSelfParent)
 * - we_wiki_order_idx = 글타래 안의 순서(앞에서부터 깊이 우선), we_wiki_depth_idx = 들여쓰기 깊이(맨 위 0)
 * 그래서 글타래별로 순서대로 놓고, 각 문서를 앞에 나온 문서 중 자기보다 얕은 가장 가까운 문서 아래에 붙인다.
 * 맨 위 문서가 지워져 없으면 그 글타래에서 가장 얕은 문서들이 맨 위가 된다.
 *
 * 맨 위 묶음 순서: 묶음(자신과 아래 문서) 안에서 가장 최근에 바뀐 날이 최근인 것부터, 같으면 번호가 큰 것부터.
 * DB와 상관없는 순수 로직이라 단위 테스트한다(WikiTreeTest).
 */
public final class WikiTree {

	private WikiTree() {
	}

	/** 묶은 맨 위 문서 목록(정렬됨) */
	public static List<WikiTreeNodeVo> build(List<WikiTreeNodeVo> rows) {
		Map<Integer, List<WikiTreeNodeVo>> threads = new LinkedHashMap<Integer, List<WikiTreeNodeVo>>();
		for (WikiTreeNodeVo row : rows) {
			row.setChildren(new ArrayList<WikiTreeNodeVo>());
			Integer thread = row.getParentIdx() != null && row.getParentIdx() > 0 ? row.getParentIdx() : row.getWikiIdx();
			List<WikiTreeNodeVo> list = threads.get(thread);
			if (list == null) {
				list = new ArrayList<WikiTreeNodeVo>();
				threads.put(thread, list);
			}
			list.add(row);
		}

		List<WikiTreeNodeVo> roots = new ArrayList<WikiTreeNodeVo>();
		for (List<WikiTreeNodeVo> thread : threads.values()) {
			Collections.sort(thread, new Comparator<WikiTreeNodeVo>() {
				@Override
				public int compare(WikiTreeNodeVo a, WikiTreeNodeVo b) {
					int c = Integer.compare(nz(a.getOrderIdx()), nz(b.getOrderIdx()));
					return c != 0 ? c : Integer.compare(a.getWikiIdx(), b.getWikiIdx());
				}
			});
			// 앞에서부터 깊이가 얕아지는 문서들을 쌓아 두고, 자기보다 얕은 가장 가까운 문서 아래에 붙인다
			Deque<WikiTreeNodeVo> stack = new ArrayDeque<WikiTreeNodeVo>();
			for (WikiTreeNodeVo row : thread) {
				while (!stack.isEmpty() && nz(stack.peek().getDepthIdx()) >= nz(row.getDepthIdx())) {
					stack.pop();
				}
				if (stack.isEmpty()) {
					roots.add(row);
				} else {
					stack.peek().getChildren().add(row);
				}
				stack.push(row);
			}
		}

		final Map<WikiTreeNodeVo, String> latest = new LinkedHashMap<WikiTreeNodeVo, String>();
		for (WikiTreeNodeVo root : roots) {
			latest.put(root, latestUpdate(root));
		}
		Collections.sort(roots, new Comparator<WikiTreeNodeVo>() {
			@Override
			public int compare(WikiTreeNodeVo a, WikiTreeNodeVo b) {
				int c = latest.get(b).compareTo(latest.get(a));
				return c != 0 ? c : Integer.compare(b.getWikiIdx(), a.getWikiIdx());
			}
		});
		return roots;
	}

	/** page는 1부터. 범위를 넘으면 빈 목록. size는 맨 위 문서 개수(1보다 작으면 1, 호출하는 쪽이 PageSizes로 거름) */
	public static Page page(List<WikiTreeNodeVo> roots, int page, int size) {
		int p = Math.max(page, 1);
		int s = Math.max(size, 1);
		int total = roots.size();
		int from = (int) Math.min((long) (p - 1) * s, total);
		int to = Math.min(from + s, total);
		return new Page(p, s, total, new ArrayList<WikiTreeNodeVo>(roots.subList(from, to)));
	}

	private static String latestUpdate(WikiTreeNodeVo node) {
		String max = node.getUpdatedAt() == null ? "" : node.getUpdatedAt();
		for (WikiTreeNodeVo child : node.getChildren()) {
			String c = latestUpdate(child);
			if (c.compareTo(max) > 0) {
				max = c;
			}
		}
		return max;
	}

	private static int nz(Integer i) {
		return i == null ? 0 : i;
	}

	/** 한 페이지: 맨 위 문서 pageSize개와 그 아래 문서 전부 */
	public static final class Page {
		private final int page;
		private final int pageSize;
		private final int totalRoots;
		private final List<WikiTreeNodeVo> items;

		Page(int page, int pageSize, int totalRoots, List<WikiTreeNodeVo> items) {
			this.page = page;
			this.pageSize = pageSize;
			this.totalRoots = totalRoots;
			this.items = items;
		}

		public int getPage() {
			return page;
		}

		public int getPageSize() {
			return pageSize;
		}

		public int getTotalRoots() {
			return totalRoots;
		}

		public int getTotalPages() {
			return (totalRoots + pageSize - 1) / pageSize;
		}

		public List<WikiTreeNodeVo> getItems() {
			return items;
		}
	}
}
