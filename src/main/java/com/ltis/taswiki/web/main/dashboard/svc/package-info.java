/**
 * 대시보드: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 로그인 첫 화면인 대시보드: 최근 위키·최근 공간·전체 위키와 수·최근 공지사항·최근 업데이트·랭킹 3종. 목록은 구간별로 5건씩 더 보기. 이 폴더는 그 기능을 컨트롤러에 열어 주는
 * 서비스 인터페이스({@code XxxSVC})다. 화면 {@code pages/DashboardPage.tsx}, API
 * {@code /api/dashboard}·{@code /api/dashboard/{section}}({@code DashboardApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.main.dashboard.svc;
