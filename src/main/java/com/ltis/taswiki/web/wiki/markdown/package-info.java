/**
 * 마크다운 위키: 렌더러·새니타이저, 문서 저장·리비전, 첨부, 템플릿, 댓글(MarkdownWikiDQM, 쓰기는 WeWikiDEM 등 테이블 DEM). 렌더러 소스 4개는 옛 문서 변환기도 함께 컴파일한다.
 *
 * <p>하는 일: 마크다운 위키: 문서 보기·작성·수정·하위 글·리비전 기록과 되돌리기, 첨부(올리기·내려받기·지우기), 템플릿, 댓글. 렌더러({@code MarkdownRenderer})와
 * 새니타이저({@code MarkdownHtmlPolicy})가 화면에 넣을 HTML을 만든다. 화면
 * {@code pages/WikiViewPage.tsx}·{@code WikiEditPage.tsx}·{@code WikiRevisionsPage.tsx}·{@code TemplatesPage.tsx},
 * API
 * {@code /api/wikis/**}·{@code /api/spaces/{idx}/wikis}·{@code /api/markdown/**}({@code MarkdownWikiApiController}·{@code MarkdownTemplateApiController}),
 * 첨부 {@code /api/uploads}·{@code /api/files/{저장 이름}}({@code WikiFileApiController}), 댓글
 * {@code /api/wikis/{idx}/comments/**}({@code WikiPageApiController}). 권한: 보기·댓글은 조회, 작성·수정·되돌리기는 수정, 첨부는 저장 전
 * 올린 사람·저장 뒤 그 위키의 조회 권한.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼) →
 * {@code biz/dao/vo}(VO). 규칙: {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 *
 * <p>이 패키지 바로 아래의 렌더러
 * 4개({@code MarkdownRenderer}·{@code MarkdownHtmlPolicy}·{@code RenderedMarkdown}·{@code MarkdownTooLongException})는
 * 옛 문서 변환기({@code converter/})도 함께 컴파일하므로 다른 앱 클래스에 의존하게 만들지 않는다. 허용 목록을 넓히면 {@code MarkdownRendererTest}의 XSS
 * 사례도 늘린다(R-016·R-017).</p>
 */
package com.ltis.taswiki.web.wiki.markdown;
