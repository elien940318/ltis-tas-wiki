/**
 * 공간 목록·공간 메인·위키 트리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 공간 목록, 공간 메인(위키 트리, 맨 위 문서 단위로 페이지 나눔), 공간 정보, 가입 신청. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스
 * 인터페이스({@code XxxSVC})다. 화면 {@code pages/SpacesPage.tsx}·{@code SpaceMainPage.tsx}·{@code SpaceInfoPage.tsx},
 * API {@code /api/spaces}, {@code /api/spaces/{idx}}, {@code /wiki-tree},
 * {@code /join-requests}({@code SpaceApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.space.view.svc;
