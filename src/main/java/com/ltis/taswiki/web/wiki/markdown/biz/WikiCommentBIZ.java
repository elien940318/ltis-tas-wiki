package com.ltis.taswiki.web.wiki.markdown.biz;

import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.web.common.service.EntityService;
import com.ltis.taswiki.web.common.biz.dao.vo.WeWikiComment;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.MarkdownWikiDQM;
import com.ltis.taswiki.web.wiki.markdown.svc.WikiCommentSVC;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.WikiCommentSVCImpl;

/**
 * 위키 댓글 (31, React 보기 화면). 권한 검사(조회·작성자·공간 관리)는 호출하는 쪽(API)이 한다(R-043).
 * 저장 값은 원문 그대로(R-025: 출력할 때 이스케이프. React는 글자로 출력한다).
 * R-091 90에서 옛 {@code WikiCommentService}의 이름을 바꿨다. 트랜잭션은 {@code WikiCommentSVCImpl}(컨트롤러 → WikiCommentSVC → WikiCommentSVCImpl → 이 클래스).
 */
@Component
public class WikiCommentBIZ {

	public static final int TEXT_MAX = 1000;

	@Autowired
	private MarkdownWikiDQM markdownWikiDQM;

	@Resource(name = "entityService")
	private EntityService entityService;

	public List<Map<String, Object>> list(int wikiIdx) {
		return markdownWikiDQM.getComments(wikiIdx);
	}

	/** 이 위키의 사용 중인 댓글. 없거나 다른 위키의 것이면 404 */
	@SuppressWarnings("unchecked")
	public WeWikiComment get(int wikiIdx, int commentIdx) throws Throwable {
		WeWikiComment query = new WeWikiComment();
		query.setWe_wiki_comment_idx(commentIdx);
		WeWikiComment comment = (WeWikiComment) entityService.getRowEntity(query);
		if (comment == null || comment.getWe_wiki_idx() == null || comment.getWe_wiki_idx() != wikiIdx
				|| !"Y".equals(comment.getWe_use_yn())) {
			throw ApiException.notFound("댓글을 찾을 수 없습니다.");
		}
		return comment;
	}

	@SuppressWarnings("unchecked")
	public void create(MemberSessionVo user, int wikiIdx, String text, String ip) throws Throwable {
		WeWikiComment comment = new WeWikiComment();
		comment.setWe_wiki_idx(wikiIdx);
		comment.setWe_bbs_text(clean(text));
		comment.setWe_ins_user(user.getWeUserIdx());
		comment.setWe_ins_name(user.getWeUserNick());
		comment.setWe_ins_date(new Date());
		comment.setWe_user_ip(ip);
		comment.setWe_use_yn("Y");
		entityService.insertEntity(comment);
	}

	@SuppressWarnings("unchecked")
	public void update(WeWikiComment comment, String text) throws Throwable {
		comment.setWe_bbs_text(clean(text));
		entityService.updateEntity(comment);
	}

	@SuppressWarnings("unchecked")
	public void delete(WeWikiComment comment) throws Throwable {
		comment.setWe_use_yn("N");
		entityService.updateEntity(comment);
	}

	/** 앞뒤 공백 제거, 비었거나 길면 400 */
	static String clean(String text) {
		String t = text == null ? "" : text.trim();
		if (t.isEmpty()) {
			throw ApiException.badRequest("댓글 내용을 입력하세요.");
		}
		if (t.length() > TEXT_MAX) {
			throw ApiException.badRequest("댓글은 " + TEXT_MAX + "자까지 쓸 수 있습니다.");
		}
		return t;
	}
}
