/**
 * 위키 이동: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 위키 이동: 다른 문서 아래나 공간 맨 위로, 하위 글을 함께 옮기고 즐겨찾기·알림 행의 공간도 바꾼다. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스
 * 인터페이스({@code XxxSVC})다. 화면 {@code components/WikiMoveDialog.tsx}, API
 * {@code /api/wikis/{idx}/move/**}({@code WikiMoveApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.move.svc;
