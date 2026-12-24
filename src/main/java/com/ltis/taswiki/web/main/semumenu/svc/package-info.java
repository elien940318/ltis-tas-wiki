/**
 * 메뉴별 위키: 서비스 인터페이스(SVC) (R-096).
 *
 * <p>하는 일: 대시보드 "메뉴별 위키" 트리: 업무 메뉴({@code WE_SEMU_MENU})를 보여 주고 메뉴마다 위키 하나를 연결({@code WE_SEMU_MENU_WIKI})한다. 메뉴 자체는
 * DB에 직접 넣는다(관리 화면 없음). 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면
 * {@code components/SemuMenuTree.tsx}, API
 * {@code GET /api/semu-menus}·{@code PUT /api/semu-menus/{menuId}/wiki}({@code SemuMenuApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.main.semumenu.svc;
