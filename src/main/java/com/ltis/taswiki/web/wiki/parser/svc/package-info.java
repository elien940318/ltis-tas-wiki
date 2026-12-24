/**
 * 위키 공감·신고·즐겨찾기: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 위키 공감·신고(포인트 반영)와 위키 즐겨찾기 추가. 패키지 이름({@code parser})은 원본 구조에서 온 것이다(옛 위키 문법 해석기는 없어졌다). 이 폴더는 그 기능을
 * 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면 {@code pages/WikiViewPage.tsx}, API
 * {@code /api/wikis/{idx}/agree}·{@code report}({@code WikiApiController}),
 * {@code /api/wikis/{idx}/favorite}({@code WikiPageApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.parser.svc;
