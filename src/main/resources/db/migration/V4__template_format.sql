-- V4 템플릿 형식 (R-016 8단계, 2026-11-25, sdd 32-markdown-wiki-extras)
-- GLIDER: 옛 편집기 템플릿(기존 템플릿 전부), MARKDOWN: React 작성 화면의 마크다운 템플릿.
-- 옛 편집기의 템플릿 목록은 GLIDER만 보여 준다(WikiManage.getWeTemplateIdx·getWeTemplateList).
-- 이 컬럼은 자체 ORM 엔티티(WeTemplate)에 넣지 않고 MarkdownWiki.xml 쿼리로만 다룬다(WE_WIKI_FORMAT과 같은 이유).

ALTER TABLE WE_TEMPLATE
	ADD COLUMN WE_TEMPLATE_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER' COMMENT '템플릿 형식 : GLIDER(옛 위키 태그), MARKDOWN' AFTER WE_TEMPLATE_NAME;
