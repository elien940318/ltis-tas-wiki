package com.ltis.taswiki.web.wiki.markdown.biz;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.web.common.biz.dao.WeTemplateDEM;
import com.ltis.taswiki.web.common.biz.dao.vo.MemberSessionVo;
import com.ltis.taswiki.web.wiki.markdown.MarkdownRenderer;
import com.ltis.taswiki.web.wiki.markdown.biz.dao.MarkdownWikiDQM;
import com.ltis.taswiki.web.wiki.markdown.svc.MarkdownTemplateSVC;
import com.ltis.taswiki.web.wiki.markdown.svc.impl.MarkdownTemplateSVCImpl;

/**
 * 마크다운 템플릿 (R-016 8단계, 32-markdown-wiki-extras). WE_TEMPLATE에서 형식이 MARKDOWN인 것만 다룬다.
 * 템플릿은 공간에 딸리지 않는다(옛 템플릿과 같음). 지우기는 작성자·관리자(옛 /template/delete와 같은 기준).
 * 고치기(81, R-082)도 지우기와 같은 기준이다. 리비전은 없어 나중 저장이 이긴다.
 * R-091 90에서 옛 {@code MarkdownTemplateService}의 이름을 바꿨다. 트랜잭션은 {@code MarkdownTemplateSVCImpl}(컨트롤러 → MarkdownTemplateSVC → MarkdownTemplateSVCImpl → 이 클래스).
 */
@Component
public class MarkdownTemplateBIZ {

	public static final int NAME_MAX = 100;

	@Autowired
	private MarkdownWikiDQM markdownWikiDQM;

	@Autowired
	private WeTemplateDEM weTemplateDEM;

	public List<Map<String, Object>> list() {
		return markdownWikiDQM.getTemplates();
	}

	/** 없거나 지운 것이면 404 */
	public Map<String, Object> get(int templateIdx) {
		Map<String, Object> row = markdownWikiDQM.getTemplate(templateIdx);
		if (row == null) {
			throw ApiException.notFound("템플릿을 찾을 수 없습니다.");
		}
		return row;
	}

	public int create(MemberSessionVo user, String name, String markdown) {
		String n = cleanName(name);
		checkMarkdown(markdown);
		Map<String, Object> p = new HashMap<String, Object>();
		p.put("name", n);
		p.put("markdown", markdown);
		p.put("userIdx", user.getWeUserIdx());
		weTemplateDEM.insertTemplate(p);
		return ((Number) p.get("templateIdx")).intValue();
	}

	/** 이름·원문 고치기(81, R-082). 없거나 지운 것이면 404, 작성자·관리자가 아니면 403 */
	public void update(MemberSessionVo user, int templateIdx, String name, String markdown) {
		Map<String, Object> row = get(templateIdx);
		if (!canEdit(user, row.get("authorIdx"))) {
			throw ApiException.forbidden();
		}
		String n = cleanName(name);
		checkMarkdown(markdown);
		if (weTemplateDEM.updateTemplate(templateIdx, n, markdown, user.getWeUserIdx()) == 0) {
			throw ApiException.notFound("템플릿을 찾을 수 없습니다.");
		}
	}

	public void delete(MemberSessionVo user, int templateIdx) {
		Map<String, Object> row = get(templateIdx);
		if (!canDelete(user, row.get("authorIdx"))) {
			throw ApiException.forbidden();
		}
		weTemplateDEM.disableTemplate(templateIdx, user.getWeUserIdx());
	}

	/** 작성자 본인 또는 관리자(등급 9) */
	public static boolean canDelete(MemberSessionVo user, Object authorIdx) {
		if (user == null) {
			return false;
		}
		if (user.getWeGrade() != null && user.getWeGrade() == ApiResponses.ADMIN_GRADE) {
			return true;
		}
		return authorIdx != null && ((Number) authorIdx).intValue() == user.getWeUserIdx().intValue();
	}

	/** 고치기는 지우기와 같은 기준(작성자 본인 또는 관리자, 81) */
	public static boolean canEdit(MemberSessionVo user, Object authorIdx) {
		return canDelete(user, authorIdx);
	}

	static void checkMarkdown(String markdown) {
		if (markdown == null || markdown.trim().isEmpty()) {
			throw ApiException.badRequest("템플릿 본문이 비어 있습니다.");
		}
		if (markdown.length() > MarkdownRenderer.MAX_LENGTH) {
			throw ApiException.badRequest("본문은 " + MarkdownRenderer.MAX_LENGTH + "자까지 쓸 수 있습니다.");
		}
	}

	static String cleanName(String name) {
		String n = name == null ? "" : name.trim();
		if (n.isEmpty()) {
			throw ApiException.badRequest("템플릿 이름을 입력하세요.");
		}
		if (n.length() > NAME_MAX) {
			throw ApiException.badRequest("템플릿 이름은 " + NAME_MAX + "자까지 쓸 수 있습니다.");
		}
		return n;
	}
}
