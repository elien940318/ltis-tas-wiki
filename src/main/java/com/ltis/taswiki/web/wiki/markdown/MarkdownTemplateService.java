package com.ltis.taswiki.web.wiki.markdown;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ltis.taswiki.api.ApiException;
import com.ltis.taswiki.api.ApiResponses;
import com.ltis.taswiki.web.vo.MemberSessionVo;

/**
 * 마크다운 템플릿 (R-016 8단계, 32-markdown-wiki-extras). WE_TEMPLATE에서 형식이 MARKDOWN인 것만 다룬다.
 * 템플릿은 공간에 딸리지 않는다(옛 템플릿과 같음). 지우기는 작성자·관리자(옛 /template/delete와 같은 기준).
 */
@Service("markdownTemplateService")
@Transactional(rollbackFor = Throwable.class)
public class MarkdownTemplateService {

	public static final int NAME_MAX = 100;

	@Resource(name = "markdownWikiDao")
	private MarkdownWikiDao markdownWikiDao;

	@Transactional(readOnly = true)
	public List<Map<String, Object>> list() {
		return markdownWikiDao.getTemplates();
	}

	/** 없거나 지운 것이면 404 */
	@Transactional(readOnly = true)
	public Map<String, Object> get(int templateIdx) {
		Map<String, Object> row = markdownWikiDao.getTemplate(templateIdx);
		if (row == null) {
			throw ApiException.notFound("템플릿을 찾을 수 없습니다.");
		}
		return row;
	}

	public int create(MemberSessionVo user, String name, String markdown) {
		String n = cleanName(name);
		if (markdown == null || markdown.trim().isEmpty()) {
			throw ApiException.badRequest("템플릿 본문이 비어 있습니다.");
		}
		if (markdown.length() > MarkdownRenderer.MAX_LENGTH) {
			throw ApiException.badRequest("본문은 " + MarkdownRenderer.MAX_LENGTH + "자까지 쓸 수 있습니다.");
		}
		return markdownWikiDao.insertTemplate(n, markdown, user.getWeUserIdx());
	}

	public void delete(MemberSessionVo user, int templateIdx) {
		Map<String, Object> row = get(templateIdx);
		if (!canDelete(user, row.get("authorIdx"))) {
			throw ApiException.forbidden();
		}
		markdownWikiDao.disableTemplate(templateIdx, user.getWeUserIdx());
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
