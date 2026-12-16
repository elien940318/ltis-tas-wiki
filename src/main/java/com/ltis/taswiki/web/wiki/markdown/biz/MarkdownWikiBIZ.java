package com.ltis.taswiki.web.wiki.markdown.biz;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.WePoint;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWiki;
import com.ltis.taswiki.web.common.biz.dao.WeWikiBakDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiFileDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiLinkDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiLogDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiNoteDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiSummaryDEM;
import com.ltis.taswiki.web.common.biz.dao.WeWikiTagDEM;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiBak;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiLink;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiLog;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiNote;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiSummary;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiTag;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.biz.CommonBIZ;
import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;
import com.ltis.taswiki.web.wiki.markdown.RenderedMarkdown;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.MarkdownWikiDQM;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.vo.WikiDraft;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownWikiSVC;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.MarkdownWikiSVCImpl;

/**
 * 마크다운 위키 문서 저장 (R-016 8단계, 30-markdown-engine).
 * 원문(WE_WIKI_TEXT)은 받은 그대로 저장하고, WE_WIKI_MARKUP에는 새니타이즈된 HTML을 둔다.
 * 파생 데이터(제목·링크·각주)는 리비전별로 다시 만든다. 권한 검사는 호출하는 쪽(API)이 먼저 한다(R-043).
 * 선언 방식 트랜잭션(R-040, MarkdownWikiSVCImpl): 예외가 나면 위키·백업·파생 데이터가 함께 롤백된다.
 * R-091 90에서 옛 {@code MarkdownWikiService}의 이름을 바꿨다. 트랜잭션은 {@code MarkdownWikiSVCImpl}(컨트롤러 → MarkdownWikiSVC → MarkdownWikiSVCImpl → 이 클래스).
 */
@Component
public class MarkdownWikiBIZ {

	public static final String FORMAT_MARKDOWN = "MARKDOWN";
	public static final String FORMAT_GLIDER = "GLIDER";

	@Resource(name = "markdownRenderer")
	private MarkdownRenderer markdownRenderer;

	@Resource(name = "entityService")
	private EntityService entityService;

	@Autowired
	private WeWikiDEM weWikiDEM;

	@Autowired
	private WeWikiBakDEM weWikiBakDEM;

	@Autowired
	private WeWikiLinkDEM weWikiLinkDEM;

	@Autowired
	private WeWikiSummaryDEM weWikiSummaryDEM;

	@Autowired
	private WeWikiNoteDEM weWikiNoteDEM;

	@Autowired
	private WeWikiTagDEM weWikiTagDEM;

	@Autowired
	private WeWikiFileDEM weWikiFileDEM;

	@Autowired
	private WeWikiLogDEM weWikiLogDEM;

	@Autowired
	private CommonBIZ commonBIZ;

	@Autowired
	private MarkdownWikiDQM markdownWikiDQM;

	@Autowired
	private MarkdownFileBIZ markdownFileBIZ;

	/** 화면용 조회 값(사용 중인 위키만). 없으면 null */
	public Map<String, Object> getWiki(int wikiIdx) {
		return markdownWikiDQM.getWiki(wikiIdx);
	}

	public List<WeWikiTag> getTags(int wikiIdx, int revision) throws Throwable {
		return commonBIZ.getWeWikiTagList(wikiIdx, revision);
	}

	/** 새 마크다운 위키(공간의 맨 위 글). 돌려주는 값은 위키 번호 */
	public int create(MemberSessionVo user, int spaceIdx, WikiDraft draft, String ip) throws Throwable {
		return create(user, spaceIdx, null, draft, java.util.Collections.<String>emptyList(), ip);
	}

	/**
	 * 새 마크다운 위키. parentIdx가 있으면 그 위키의 하위 글(32): 부모는 같은 공간의 사용 중인 위키여야 하고(아니면 400),
	 * 자리는 옛 하위 글 저장과 같게 계산한다(부모 뒤의 첫 형제 자리에 끼우거나 글타래 끝, 깊이 = 부모 + 1).
	 * uploads는 본문에 넣은 임시 첨부의 저장 이름(올린 사람 본인 것만).
	 */
	public int create(MemberSessionVo user, int spaceIdx, Integer parentIdx, WikiDraft draft, List<String> uploads, String ip)
			throws Throwable {
		RenderedMarkdown rendered = markdownRenderer.render(draft.getMarkdown());

		WeWiki wiki = new WeWiki();
		wiki.setWe_space_idx(spaceIdx);
		wiki.setWe_wiki_title(draft.getTitle());
		wiki.setWe_wiki_text(draft.getMarkdown());
		wiki.setWe_wiki_markup(rendered.getHtml());
		wiki.setWe_user_ip(ip);
		wiki.setWe_ins_user(user.getWeUserIdx());
		if (parentIdx == null) {
			// 글타래 맨 위 글: 자기 자신이 글타래(부모) 번호다
			wiki.setWe_wiki_parent_idx(0);
			wiki.setWe_wiki_order_idx(0);
			wiki.setWe_wiki_depth_idx(0);
			weWikiDEM.insertWiki(wiki);
			weWikiDEM.setSelfParent(wiki.getWe_wiki_idx());
		} else {
			placeChild(wiki, spaceIdx, parentIdx);
			weWikiDEM.insertWiki(wiki);
		}
		int wikiIdx = wiki.getWe_wiki_idx();

		markdownFileBIZ.attach(user, wikiIdx, 1, uploads);
		saveDerived(wikiIdx, 1, rendered, draft.getTags());
		writeLog(wikiIdx, 1, user.getWeUserIdx(), "I");
		commonBIZ.updateUserPoint(user.getWeUserIdx(), WePoint.REGIST_WIKI.point);
		return wikiIdx;
	}

	/**
	 * 마크다운 위키 수정. baseRevision이 지금 리비전과 다르면 409(다른 사람이 먼저 저장).
	 * 돌려주는 값은 새 리비전.
	 */
	public int update(MemberSessionVo user, int wikiIdx, WikiDraft draft, int baseRevision, String ip) throws Throwable {
		return update(user, wikiIdx, draft, java.util.Collections.<String>emptyList(), baseRevision, ip);
	}

	/**
	 * 수정. uploads는 이번에 본문에 넣은 임시 첨부(새 리비전에 붙는다).
	 * 47: 옛 형식(GLIDER) 문서도 받는다. 저장하면 마크다운 문서가 되고 옛 본은 리비전 백업에 남는다(사용자 결정, 옛 태그 파서는 지웠다)
	 */
	public int update(MemberSessionVo user, int wikiIdx, WikiDraft draft, List<String> uploads, int baseRevision, String ip)
			throws Throwable {
		Map<String, Object> current = markdownWikiDQM.lockWiki(wikiIdx);
		if (current == null) {
			throw ApiException.notFound("위키를 찾을 수 없습니다.");
		}
		int revision = ((Number) current.get("revision")).intValue();
		if (revision != baseRevision) {
			throw ApiException.conflict("다른 사용자가 먼저 저장했습니다(지금 리비전 " + revision + "). 최신 내용을 확인한 뒤 다시 저장하세요.");
		}
		RenderedMarkdown rendered = markdownRenderer.render(draft.getMarkdown());
		String reason = draft.getEditReason() == null || draft.getEditReason().isEmpty()
				? user.getWeUserNick() + "님이 수정" : draft.getEditReason();

		// 지금 본을 리비전 백업으로(형식 포함)
		WeWikiBak bak = new WeWikiBak();
		bak.setWe_wiki_idx(wikiIdx);
		weWikiBakDEM.insertSelectedWikiBak(bak);

		int next = revision + 1;
		WeWiki wiki = new WeWiki();
		wiki.setWe_wiki_idx(wikiIdx);
		wiki.setWe_wiki_title(draft.getTitle());
		wiki.setWe_wiki_text(draft.getMarkdown());
		wiki.setWe_wiki_markup(rendered.getHtml());
		wiki.setWe_wiki_revision(next);
		wiki.setWe_edit_text(reason);
		wiki.setWe_user_ip(ip);
		wiki.setWe_upd_user(user.getWeUserIdx());
		if (weWikiDEM.updateWiki(wiki) != 1) {
			throw new IllegalStateException("위키 수정 실패: wiki=" + wikiIdx);
		}

		// 이전 리비전의 파생 데이터는 사용 안 함으로, 첨부는 새 리비전으로(옛 수정 저장과 같음)
		weWikiLinkDEM.delWeWikiLink(wikiIdx, revision, "N");
		weWikiSummaryDEM.delWeWikiSummary(wikiIdx, revision, "N");
		weWikiNoteDEM.delWeWikiNote(wikiIdx, revision, "N");
		weWikiTagDEM.delWeWikiTag(wikiIdx, revision, "N");
		weWikiFileDEM.updateWikiFile(wikiIdx, next, "Y");
		markdownFileBIZ.attach(user, wikiIdx, next, uploads);

		saveDerived(wikiIdx, next, rendered, draft.getTags());
		writeLog(wikiIdx, next, user.getWeUserIdx(), "U");
		commonBIZ.updateUserPoint(user.getWeUserIdx(), WePoint.UPDATE_WIKI.point);
		return next;
	}

	/** 조회수 +1 */
	public void increaseViewCount(int wikiIdx) {
		weWikiDEM.increaseViewCount(wikiIdx);
	}

	/** 리비전 목록(새 것부터, 32) */
	public List<Map<String, Object>> getRevisions(int wikiIdx) {
		return markdownWikiDQM.getRevisions(wikiIdx);
	}

	/** 리비전 하나(제목·형식·원문). 없으면 null */
	public Map<String, Object> getRevision(int wikiIdx, int revision) {
		return markdownWikiDQM.getRevision(wikiIdx, revision);
	}

	/**
	 * 리비전 되돌리기(32): 그 리비전의 제목·원문으로 새 리비전을 만든다. 태그는 지금 것을 둔다.
	 * 마크다운 리비전만(옛 형식 리비전은 400). 리비전 충돌 검사는 update와 같다.
	 */
	public int restore(MemberSessionVo user, int wikiIdx, int revision, int baseRevision, String ip) throws Throwable {
		Map<String, Object> target = markdownWikiDQM.getRevision(wikiIdx, revision);
		if (target == null) {
			throw ApiException.notFound("리비전을 찾을 수 없습니다.");
		}
		if (!FORMAT_MARKDOWN.equals(target.get("format"))) {
			throw ApiException.badRequest("마크다운 리비전만 되돌릴 수 있습니다.");
		}
		List<String> tags = new java.util.ArrayList<String>();
		for (WeWikiTag tag : commonBIZ.getWeWikiTagList(wikiIdx, baseRevision)) {
			tags.add(tag.getWe_tag());
		}
		WikiDraft draft = WikiDraft.of((String) target.get("title"), (String) target.get("markdown"), tags,
				"리비전 " + revision + "(으)로 되돌림");
		return update(user, wikiIdx, draft, baseRevision, ip);
	}

	/** 하위 글 자리(옛 WikiRegistDao.getMinDepthIdx·getMaxDepthIdx·updateParentDepthIdx와 같은 계산) */
	private void placeChild(WeWiki wiki, int spaceIdx, int parentIdx) {
		Map<String, Object> parent = markdownWikiDQM.getThreadPosition(parentIdx);
		if (parent == null || ((Number) parent.get("spaceIdx")).intValue() != spaceIdx) {
			throw ApiException.badRequest("이 공간의 위키에만 하위 글을 쓸 수 있습니다.");
		}
		int thread = ((Number) parent.get("threadIdx")).intValue();
		markdownWikiDQM.lockThread(thread);
		// 잠근 뒤 다시 읽는다(그 사이 다른 하위 글이 순서를 밀었을 수 있다)
		parent = markdownWikiDQM.getThreadPosition(parentIdx);
		int order = ((Number) parent.get("orderIdx")).intValue();
		int depth = ((Number) parent.get("depthIdx")).intValue();
		Integer sibling = markdownWikiDQM.nextSiblingOrder(thread, order, depth);
		int position = childPosition(sibling, markdownWikiDQM.lastOrder(thread));
		if (sibling != null) {
			weWikiDEM.shiftOrders(thread, position);
		}
		wiki.setWe_wiki_parent_idx(thread);
		wiki.setWe_wiki_order_idx(position);
		wiki.setWe_wiki_depth_idx(depth + 1);
	}

	/** 다음 형제 자리가 있으면 그 자리(뒤는 한 칸씩 민다), 없으면 글타래 끝 다음 */
	static int childPosition(Integer nextSiblingOrder, int lastOrder) {
		return nextSiblingOrder != null ? nextSiblingOrder : lastOrder + 1;
	}

	@SuppressWarnings("unchecked")
	private void saveDerived(int wikiIdx, int revision, RenderedMarkdown rendered, List<String> tags) throws Throwable {
		for (RenderedMarkdown.Heading h : rendered.getHeadings()) {
			WeWikiSummary summary = new WeWikiSummary();
			summary.setWe_wiki_idx(wikiIdx);
			summary.setWe_wiki_revision(revision);
			summary.setWe_summary_tag("h" + h.getLevel());
			summary.setWe_summary_title(cut(h.getText(), 400));
			summary.setWe_use_yn("Y");
			entityService.insertEntity(summary);
		}
		for (RenderedMarkdown.Link l : rendered.getLinks()) {
			if (l.getUrl().length() > 500) {
				continue; // 컬럼보다 긴 주소는 목록에서 뺀다(본문 링크는 그대로)
			}
			WeWikiLink link = new WeWikiLink();
			link.setWe_wiki_idx(wikiIdx);
			link.setWe_wiki_revision(revision);
			link.setWe_link_url(l.getUrl());
			link.setWe_link_title(cut(l.getText(), 100));
			// 옛 화면이 HTML로 출력하는 컬럼이라 이스케이프해서 만든다
			String text = "<a href='" + HtmlUtils.htmlEscape(l.getUrl()) + "' target='_blank' rel='noopener'>"
					+ HtmlUtils.htmlEscape(cut(l.getText(), 100)) + "</a>";
			link.setWe_link_text(text.length() > 400 ? null : text);
			link.setWe_use_yn("Y");
			entityService.insertEntity(link);
		}
		for (RenderedMarkdown.Footnote f : rendered.getFootnotes()) {
			WeWikiNote note = new WeWikiNote();
			note.setWe_wiki_idx(wikiIdx);
			note.setWe_wiki_revision(revision);
			note.setWe_wiki_note_name(cut(f.getLabel(), 40));
			note.setWe_wiki_note_desc(cut(f.getText(), 400));
			note.setWe_use_yn("Y");
			entityService.insertEntity(note);
		}
		String now = DateUtil.getTodayTime();
		for (String t : tags) {
			WeWikiTag tag = new WeWikiTag();
			tag.setWe_wiki_idx(wikiIdx);
			tag.setWe_wiki_revision(revision);
			tag.setWe_tag(t);
			tag.setWe_ins_date(now);
			tag.setWe_use_yn("Y");
			entityService.insertEntity(tag);
		}
	}

	private void writeLog(int wikiIdx, int revision, Integer userIdx, String action) throws Throwable {
		WeWikiLog log = new WeWikiLog();
		log.setWe_wiki_idx(wikiIdx);
		log.setWe_wiki_revision(revision);
		log.setWe_wiki_status("S");
		log.setWe_user_idx(userIdx);
		log.setWe_wiki_action_type(action);
		weWikiLogDEM.insertWikiLog(log);
	}

	static String cut(String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() > max ? value.substring(0, max) : value;
	}
}
