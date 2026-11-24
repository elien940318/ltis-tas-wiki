package com.ltis.taswiki.web.wiki.markdown;

import java.util.Collections;
import java.util.List;

/**
 * 마크다운 렌더링 결과 (R-016 8단계).
 * html은 새니타이저를 거친 값이다. 화면에 그대로 넣을 수 있는 HTML은 이것뿐이다.
 */
public final class RenderedMarkdown {

	private final String html;
	private final List<Heading> headings;
	private final List<Link> links;
	private final List<Footnote> footnotes;
	private final int mermaidCount;

	RenderedMarkdown(String html, List<Heading> headings, List<Link> links, List<Footnote> footnotes, int mermaidCount) {
		this.html = html;
		this.headings = Collections.unmodifiableList(headings);
		this.links = Collections.unmodifiableList(links);
		this.footnotes = Collections.unmodifiableList(footnotes);
		this.mermaidCount = mermaidCount;
	}

	public String getHtml() {
		return html;
	}

	/** 제목 목록(목차·WE_WIKI_SUMMARY). id는 html의 제목 id와 같다 */
	public List<Heading> getHeadings() {
		return headings;
	}

	/** 문서 안 링크(WE_WIKI_LINK). 문서 안 이동(#...)은 빼고, 같은 주소는 한 번만 */
	public List<Link> getLinks() {
		return links;
	}

	/** 각주(WE_WIKI_NOTE) */
	public List<Footnote> getFootnotes() {
		return footnotes;
	}

	/** ```mermaid 코드 블록 수(화면이 다이어그램 라이브러리를 불러올지 정할 때) */
	public int getMermaidCount() {
		return mermaidCount;
	}

	public static final class Heading {
		private final int level;
		private final String text;
		private final String id;

		Heading(int level, String text, String id) {
			this.level = level;
			this.text = text;
			this.id = id;
		}

		public int getLevel() {
			return level;
		}

		public String getText() {
			return text;
		}

		public String getId() {
			return id;
		}
	}

	public static final class Link {
		private final String url;
		private final String text;

		Link(String url, String text) {
			this.url = url;
			this.text = text;
		}

		public String getUrl() {
			return url;
		}

		public String getText() {
			return text;
		}
	}

	public static final class Footnote {
		private final String label;
		private final String text;

		Footnote(String label, String text) {
			this.label = label;
			this.text = text;
		}

		public String getLabel() {
			return label;
		}

		public String getText() {
			return text;
		}
	}
}
