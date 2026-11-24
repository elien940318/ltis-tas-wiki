package com.ltis.taswiki.web.wiki.markdown;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.framework.util.DateUtil;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.domain.WePoint;
import com.ltis.taswiki.web.domain.WeWiki;
import com.ltis.taswiki.web.domain.WeWikiBak;
import com.ltis.taswiki.web.domain.WeWikiLink;
import com.ltis.taswiki.web.domain.WeWikiLog;
import com.ltis.taswiki.web.domain.WeWikiNote;
import com.ltis.taswiki.web.domain.WeWikiSummary;
import com.ltis.taswiki.web.domain.WeWikiTag;
import com.ltis.taswiki.web.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.common.service.CommonService;
import com.ltis.taswiki.web.wiki.parser.dao.WikiDao;

/**
 * 마크다운 위키 문서 저장 (R-016 8단계, 30-markdown-engine).
 * 원문(WE_WIKI_TEXT)은 받은 그대로 저장하고, WE_WIKI_MARKUP에는 새니타이즈된 HTML을 둔다.
 * 파생 데이터(제목·링크·각주)는 리비전별로 다시 만든다. 권한 검사는 호출하는 쪽(API)이 먼저 한다(R-043).
 * 선언 방식 트랜잭션(R-040): 예외가 나면 위키·백업·파생 데이터가 함께 롤백된다.
 */
@Service("markdownWikiService")
@Transactional(rollbackFor = Throwable.class)
public class MarkdownWikiService {

	public static final String FORMAT_MARKDOWN = "MARKDOWN";
	public static final String FORMAT_GLIDER = "GLIDER";

	@Resource(name = "markdownRenderer")
	private MarkdownRenderer markdownRenderer;

	@Resource(name = "entityService")
	private EntityService entityService;

	@Resource(name = "wikiDao")
	private WikiDao wikiDao;

	@Resource(name = "commonService")
	private CommonService commonService;

	@Resource(name = "markdownWikiDao")
	private MarkdownWikiDao markdownWikiDao;

	/** 위키 형식. 없는 위키는 null */
	@Transactional(readOnly = true)
	public String getFormat(int wikiIdx) {
		return markdownWikiDao.getFormat(wikiIdx);
	}

	/** 화면용 조회 값(사용 중인 위키만). 없으면 null */
	@Transactional(readOnly = true)
	public Map<String, Object> getWiki(int wikiIdx) {
		return markdownWikiDao.getWiki(wikiIdx);
	}

	@Transactional(readOnly = true)
	public List<WeWikiTag> getTags(int wikiIdx, int revision) throws Throwable {
		return commonService.getWeWikiTagList(wikiIdx, revision);
	}

	/** 새 마크다운 위키(공간의 맨 위 글). 돌려주는 값은 위키 번호 */
	public int create(MemberSessionVo user, int spaceIdx, WikiDraft draft, String ip) throws Throwable {
		RenderedMarkdown rendered = markdownRenderer.render(draft.getMarkdown());

		WeWiki wiki = new WeWiki();
		wiki.setWe_space_idx(spaceIdx);
		wiki.setWe_wiki_title(draft.getTitle());
		wiki.setWe_wiki_text(draft.getMarkdown());
		wiki.setWe_wiki_markup(rendered.getHtml());
		wiki.setWe_user_ip(ip);
		wiki.setWe_ins_user(user.getWeUserIdx());
		markdownWikiDao.insertWiki(wiki);
		int wikiIdx = wiki.getWe_wiki_idx();

		saveDerived(wikiIdx, 1, rendered, draft.getTags());
		writeLog(wikiIdx, 1, user.getWeUserIdx(), "I");
		commonService.updateUserPoint(user.getWeUserIdx(), WePoint.REGIST_WIKI.point);
		return wikiIdx;
	}

	/**
	 * 마크다운 위키 수정. baseRevision이 지금 리비전과 다르면 409(다른 사람이 먼저 저장).
	 * 돌려주는 값은 새 리비전.
	 */
	public int update(MemberSessionVo user, int wikiIdx, WikiDraft draft, int baseRevision, String ip) throws Throwable {
		Map<String, Object> current = markdownWikiDao.lockWiki(wikiIdx);
		if (current == null) {
			throw ApiException.notFound("위키를 찾을 수 없습니다.");
		}
		if (!FORMAT_MARKDOWN.equals(current.get("format"))) {
			throw ApiException.badRequest("마크다운 문서가 아닙니다. 기존 편집기로 수정하세요.");
		}
		if (isProtected(current.get("protect")) && !canEditProtected(user)) {
			// 31: 옛 화면은 잠긴 문서의 수정을 화면 JS로만 막았다. 서버에서 막는다
			throw new ApiException(403, "FORBIDDEN", "잠긴 문서는 수정할 수 없습니다.");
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
		wikiDao.insertSelectedWikiBak(bak);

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
		if (markdownWikiDao.updateWiki(wiki) != 1) {
			throw new IllegalStateException("위키 수정 실패: wiki=" + wikiIdx);
		}

		// 이전 리비전의 파생 데이터는 사용 안 함으로, 첨부는 새 리비전으로(옛 수정 저장과 같음)
		wikiDao.delWeWikiLink(wikiIdx, revision, "N");
		wikiDao.delWeWikiSummary(wikiIdx, revision, "N");
		wikiDao.delWeWikiNote(wikiIdx, revision, "N");
		wikiDao.delWeWikiTag(wikiIdx, revision, "N");
		wikiDao.delWeWikiGraph(wikiIdx, revision, "N");
		wikiDao.updateWikiFile(wikiIdx, next, "Y");

		saveDerived(wikiIdx, next, rendered, draft.getTags());
		writeLog(wikiIdx, next, user.getWeUserIdx(), "U");
		commonService.updateUserPoint(user.getWeUserIdx(), WePoint.UPDATE_WIKI.point);
		return next;
	}

	/** 보호 상태 2(잠금). wiki/show.jsp와 같은 기준 */
	public static boolean isProtected(Object protect) {
		return protect != null && "2".equals(String.valueOf(protect).trim());
	}

	/** 잠긴 문서를 고칠 수 있는 등급(3 이상, wiki/show.jsp의 protectWiki와 같음) */
	public static boolean canEditProtected(MemberSessionVo user) {
		return user != null && user.getWeGrade() != null && user.getWeGrade() >= 3;
	}

	/** 조회수 +1 */
	public void increaseViewCount(int wikiIdx) {
		markdownWikiDao.increaseViewCount(wikiIdx);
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
		wikiDao.insertWikiLog(log);
	}

	static String cut(String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() > max ? value.substring(0, max) : value;
	}
}
