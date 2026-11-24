-- V3 위키 문서 형식 (R-016 8단계, 2026-11-25, sdd 30-markdown-engine)
-- GLIDER: 옛 자체 태그 문서(기존 문서 전부), MARKDOWN: 마크다운 원문 문서.
-- 리비전 백업(WE_WIKI_BAK)도 그 리비전의 형식을 남긴다(WikiManage.insertSelectedWikiBak이 복사).
-- 이 컬럼은 자체 ORM 엔티티(WeWiki)에 넣지 않고 MarkdownWiki.xml 쿼리로만 다룬다.

ALTER TABLE WE_WIKI
	ADD COLUMN WE_WIKI_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER' COMMENT '문서 형식 : GLIDER(옛 위키 태그), MARKDOWN' AFTER WE_WIKI_MARKUP;

ALTER TABLE WE_WIKI_BAK
	ADD COLUMN WE_WIKI_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER' COMMENT '문서 형식 : GLIDER(옛 위키 태그), MARKDOWN' AFTER WE_WIKI_MARKUP;
