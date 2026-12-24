/**
 * 마크다운 위키 저장·첨부·템플릿·댓글: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 마크다운 위키: 문서 보기·작성·수정·하위 글·리비전 기록과 되돌리기, 첨부(올리기·내려받기·지우기), 템플릿, 댓글. 렌더러({@code MarkdownRenderer})와
 * 새니타이저({@code MarkdownHtmlPolicy})가 화면에 넣을 HTML을 만든다. 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면
 * {@code pages/WikiViewPage.tsx}·{@code WikiEditPage.tsx}·{@code WikiRevisionsPage.tsx}·{@code TemplatesPage.tsx},
 * API
 * {@code /api/wikis/**}·{@code /api/spaces/{idx}/wikis}·{@code /api/markdown/**}({@code MarkdownWikiApiController}·{@code MarkdownTemplateApiController}),
 * 첨부 {@code /api/uploads}·{@code /api/files/{저장 이름}}({@code WikiFileApiController}), 댓글
 * {@code /api/wikis/{idx}/comments/**}({@code WikiPageApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 보기·댓글은 조회, 작성·수정·되돌리기는 수정,
 * 첨부는 저장 전 올린 사람·저장 뒤 그 위키의 조회 권한. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.wiki.markdown.biz;
