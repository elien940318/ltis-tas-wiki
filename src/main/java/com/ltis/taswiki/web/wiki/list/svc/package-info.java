/**
 * 위키 목록·검색·키워드: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 여러 공간을 가로지르는 위키 목록: 내 위키, 검색, 키워드(태그)와 태그로 찾기. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면
 * {@code pages/MyWikisPage.tsx}·{@code SearchPage.tsx}·{@code TagsPage.tsx}, API {@code /api/me/wikis},
 * {@code /api/search/wikis}, {@code /api/tags}, {@code /api/tags/wikis}({@code WikiListApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.list.svc;
