/**
 * 관리자 헤더 메뉴·접근 제어: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 헤더 메뉴({@code WE_MENU}, 맨 위 메뉴와 하위 메뉴, 볼 수 있는 등급)와 접근 제어(IP 차단, {@code WE_ACCESS}) 관리. 헤더가 읽는 메뉴
 * 목록({@code /api/menus})도 여기서 준다. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면
 * {@code pages/AdminSystemPages.tsx}, API
 * {@code /api/admin/menus/**}·{@code access/**}({@code AdminSystemApiController}), 헤더 메뉴
 * {@code /api/menus}({@code MenuApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.admin.system.svc;
