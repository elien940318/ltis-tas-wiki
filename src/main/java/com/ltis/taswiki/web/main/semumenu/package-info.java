/**
 * 메뉴별 위키 트리(96-semu-menu-tree, R-096: SemuMenuSVC·SVCImpl → SemuMenuBIZ → SemuMenuDQM·WeSemuMenuDEM·WeSemuMenuWikiDEM). 대시보드 "메뉴별 위키" 상자.
 *
 * <p>하는 일: 대시보드 "메뉴별 위키" 트리: 업무 메뉴({@code WE_SEMU_MENU})를 보여 주고 메뉴마다 위키 하나를 연결({@code WE_SEMU_MENU_WIKI})한다. 메뉴 자체는
 * DB에 직접 넣는다(관리 화면 없음). 화면 {@code components/SemuMenuTree.tsx}, API
 * {@code GET /api/semu-menus}·{@code PUT /api/semu-menus/{menuId}/wiki}({@code SemuMenuApiController}). 권한: 로그인
 * 회원 누구나 연결 저장. 연결할 위키는 볼 수 있어야 하고({@code requireViewWiki}), 목록의 연결 위키 번호도 볼 수 있는 것만 나온다.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.main.semumenu;
