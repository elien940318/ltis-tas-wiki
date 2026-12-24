/**
 * 마크다운 위키 저장·첨부·템플릿·댓글: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 마크다운 위키: 문서 보기·작성·수정·하위 글·리비전 기록과 되돌리기, 첨부(올리기·내려받기·지우기), 템플릿, 댓글. 렌더러({@code MarkdownRenderer})와
 * 새니타이저({@code MarkdownHtmlPolicy})가 화면에 넣을 HTML을 만든다. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면
 * {@code pages/WikiViewPage.tsx}·{@code WikiEditPage.tsx}·{@code WikiRevisionsPage.tsx}·{@code TemplatesPage.tsx},
 * API
 * {@code /api/wikis/**}·{@code /api/spaces/{idx}/wikis}·{@code /api/markdown/**}({@code MarkdownWikiApiController}·{@code MarkdownTemplateApiController}),
 * 첨부 {@code /api/uploads}·{@code /api/files/{저장 이름}}({@code WikiFileApiController}), 댓글
 * {@code /api/wikis/{idx}/comments/**}({@code WikiPageApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.markdown.svc;
