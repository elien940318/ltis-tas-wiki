package com.ltis.taswiki.web.wiki.markdown;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.vladsch.flexmark.ast.AutoLink;
import com.vladsch.flexmark.ast.BlockQuote;
import com.vladsch.flexmark.ast.FencedCodeBlock;
import com.vladsch.flexmark.ast.Heading;
import com.vladsch.flexmark.ast.Link;
import com.vladsch.flexmark.ast.Paragraph;
import com.vladsch.flexmark.ast.Text;
import com.vladsch.flexmark.ext.autolink.AutolinkExtension;
import com.vladsch.flexmark.ext.footnotes.FootnoteBlock;
import com.vladsch.flexmark.ext.footnotes.FootnoteExtension;
import com.vladsch.flexmark.ext.gfm.strikethrough.StrikethroughExtension;
import com.vladsch.flexmark.ext.gfm.tasklist.TaskListExtension;
import com.vladsch.flexmark.ext.tables.TablesExtension;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.html.HtmlWriter;
import com.vladsch.flexmark.html.renderer.NodeRenderer;
import com.vladsch.flexmark.html.renderer.NodeRendererContext;
import com.vladsch.flexmark.html.renderer.NodeRenderingHandler;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Block;
import com.vladsch.flexmark.util.ast.Document;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.ast.TextCollectingVisitor;
import com.vladsch.flexmark.util.data.MutableDataSet;
import com.vladsch.flexmark.util.misc.Extension;
import com.vladsch.flexmark.util.sequence.BasedSequence;

/**
 * 위키 마크다운 렌더러 (R-016 8단계).
 * CommonMark + GFM(표·취소선·작업 목록·자동 링크·알림 블록) + 각주. 원문 HTML은 flexmark가 통과시키고
 * 결과 전체를 {@link MarkdownHtmlPolicy}로 거른다. ```mermaid 블록은 코드 블록 그대로 두고 화면이 그린다.
 * 파서·렌더러는 스레드에 안전하므로 하나를 같이 쓴다.
 */
@Component("markdownRenderer")
public class MarkdownRenderer {

	/** 원문 최대 길이(글자). 넘으면 {@link MarkdownTooLongException} */
	public static final int MAX_LENGTH = 200_000;

	private static final Pattern ALERT_MARKER = Pattern.compile(
			"^\\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\\][ \\t]*(?:\\r?\\n|$)", Pattern.CASE_INSENSITIVE);

	private static final Map<String, String> ALERT_TITLES = new LinkedHashMap<String, String>();
	static {
		ALERT_TITLES.put("note", "참고");
		ALERT_TITLES.put("tip", "팁");
		ALERT_TITLES.put("important", "중요");
		ALERT_TITLES.put("warning", "경고");
		ALERT_TITLES.put("caution", "주의");
	}

	private final Parser parser;
	private final HtmlRenderer renderer;

	public MarkdownRenderer() {
		MutableDataSet options = new MutableDataSet();
		List<Extension> extensions = Arrays.<Extension>asList(TablesExtension.create(), StrikethroughExtension.create(),
				TaskListExtension.create(), AutolinkExtension.create(), FootnoteExtension.create());
		options.set(Parser.EXTENSIONS, extensions);
		// GFM 표 규칙
		options.set(TablesExtension.COLUMN_SPANS, false);
		options.set(TablesExtension.APPEND_MISSING_COLUMNS, true);
		options.set(TablesExtension.DISCARD_EXTRA_COLUMNS, true);
		options.set(TablesExtension.HEADER_SEPARATOR_COLUMN_MATCH, true);
		// 제목 id(목차 이동)
		options.set(HtmlRenderer.GENERATE_HEADER_ID, true);
		options.set(HtmlRenderer.RENDER_HEADER_ID, true);

		this.parser = Parser.builder(options).build();
		this.renderer = HtmlRenderer.builder(options).nodeRendererFactory(o -> new AlertNodeRenderer()).build();
	}

	public RenderedMarkdown render(String markdown) {
		String source = markdown == null ? "" : markdown;
		if (source.length() > MAX_LENGTH) {
			throw new MarkdownTooLongException(source.length());
		}
		Document document = parser.parse(source);
		convertAlerts(document);

		String html = MarkdownHtmlPolicy.sanitize(renderer.render(document));

		List<RenderedMarkdown.Heading> headings = new ArrayList<RenderedMarkdown.Heading>();
		List<RenderedMarkdown.Footnote> footnotes = new ArrayList<RenderedMarkdown.Footnote>();
		Map<String, RenderedMarkdown.Link> links = new LinkedHashMap<String, RenderedMarkdown.Link>();
		int mermaid = 0;
		for (Node node : document.getDescendants()) {
			if (node instanceof Heading) {
				Heading heading = (Heading) node;
				headings.add(new RenderedMarkdown.Heading(heading.getLevel(), plainText(heading), heading.getAnchorRefId()));
			} else if (node instanceof Link || node instanceof AutoLink) {
				String url = ((com.vladsch.flexmark.ast.LinkNodeBase) node).getUrl().toString().trim();
				if (url.isEmpty() || url.startsWith("#") || !isSafeUrl(url) || links.containsKey(url)) {
					continue;
				}
				String text = node instanceof AutoLink ? url : plainText(node);
				links.put(url, new RenderedMarkdown.Link(url, text.isEmpty() ? url : text));
			} else if (node instanceof FootnoteBlock) {
				FootnoteBlock block = (FootnoteBlock) node;
				footnotes.add(new RenderedMarkdown.Footnote(block.getText().toString(), plainText(block)));
			} else if (node instanceof FencedCodeBlock) {
				String info = ((FencedCodeBlock) node).getInfo().toString().trim();
				if ("mermaid".equalsIgnoreCase(info)) {
					mermaid++;
				}
			}
		}
		return new RenderedMarkdown(html, headings, new ArrayList<RenderedMarkdown.Link>(links.values()), footnotes, mermaid);
	}

	/**
	 * 링크 목록(WE_WIKI_LINK)에 남길 주소: 새니타이저와 같은 스킴(http·https·mailto)과 상대 주소만.
	 * 목록은 구문 트리에서 뽑으므로 새니타이저를 거치지 않는다. 옛 화면이 이 값으로 링크를 만든다.
	 */
	static boolean isSafeUrl(String url) {
		Matcher m = URL_SCHEME.matcher(url);
		if (!m.find()) {
			return url.indexOf(':') < 0 || url.indexOf('/') >= 0 && url.indexOf('/') < url.indexOf(':');
		}
		String scheme = m.group(1).toLowerCase(Locale.ROOT);
		return "http".equals(scheme) || "https".equals(scheme) || "mailto".equals(scheme);
	}

	private static final Pattern URL_SCHEME = Pattern.compile("^([A-Za-z][A-Za-z0-9+.-]*):");

	private static String plainText(Node node) {
		return new TextCollectingVisitor().collectAndGetText(node).replaceAll("\\s+", " ").trim();
	}

	/**
	 * GitHub 알림 블록: 첫 줄이 [!NOTE] 등인 인용을 AlertBlock으로 바꾼다(첫 줄 표시는 지움).
	 * flexmark에 이 확장이 없어 직접 만든다.
	 */
	private static void convertAlerts(Document document) {
		List<BlockQuote> quotes = new ArrayList<BlockQuote>();
		for (Node node : document.getDescendants()) {
			if (node instanceof BlockQuote) {
				quotes.add((BlockQuote) node);
			}
		}
		for (BlockQuote quote : quotes) {
			Node first = quote.getFirstChild();
			if (!(first instanceof Paragraph)) {
				continue;
			}
			Matcher m = ALERT_MARKER.matcher(first.getChars());
			if (!m.find()) {
				continue;
			}
			if (!removeLeading((Paragraph) first, first.getStartOffset() + m.end())) {
				continue;
			}
			AlertBlock alert = new AlertBlock(m.group(1).toLowerCase(Locale.ROOT));
			quote.insertBefore(alert);
			Node child = quote.getFirstChild();
			while (child != null) {
				Node next = child.getNext();
				alert.appendChild(child);
				child = next;
			}
			quote.unlink();
		}
	}

	/** 문단 앞쪽에서 원문 위치 end까지의 내용을 지운다. 문단이 비면 문단도 지운다 */
	private static boolean removeLeading(Paragraph paragraph, int end) {
		Node child = paragraph.getFirstChild();
		while (child != null && child.getEndOffset() <= end) {
			Node next = child.getNext();
			child.unlink();
			child = next;
		}
		if (child != null && child.getStartOffset() < end) {
			if (!(child instanceof Text)) {
				return false;
			}
			BasedSequence rest = child.getChars().subSequence(end - child.getStartOffset());
			child.insertBefore(new Text(rest));
			child.unlink();
		}
		if (!paragraph.hasChildren()) {
			paragraph.unlink();
		}
		return true;
	}

	/** 알림 블록 노드 */
	static final class AlertBlock extends Block {
		private final String type;

		AlertBlock(String type) {
			this.type = type;
		}

		String getType() {
			return type;
		}

		@Override
		public BasedSequence[] getSegments() {
			return EMPTY_SEGMENTS;
		}
	}

	private static final class AlertNodeRenderer implements NodeRenderer {
		@Override
		public Set<NodeRenderingHandler<?>> getNodeRenderingHandlers() {
			return new HashSet<NodeRenderingHandler<?>>(Collections.singletonList(
					new NodeRenderingHandler<AlertBlock>(AlertBlock.class, AlertNodeRenderer::render)));
		}

		private static void render(AlertBlock node, NodeRendererContext context, HtmlWriter html) {
			html.line().raw("<div class=\"markdown-alert markdown-alert-" + node.getType() + "\">").line();
			html.raw("<p class=\"markdown-alert-title\">" + ALERT_TITLES.get(node.getType()) + "</p>").line();
			context.renderChildren(node);
			html.raw("</div>").line();
		}
	}
}
