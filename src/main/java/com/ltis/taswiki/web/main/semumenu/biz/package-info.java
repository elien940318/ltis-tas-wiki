/**
 * 메뉴별 위키: 업무 로직(BIZ) (R-096).
 *
 * <p>하는 일: 대시보드 "메뉴별 위키" 트리: 업무 메뉴({@code WE_SEMU_MENU})를 보여 주고 메뉴마다 위키 하나를 연결({@code WE_SEMU_MENU_WIKI})한다. 메뉴 자체는
 * DB에 직접 넣는다(관리 화면 없음). 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면
 * {@code components/SemuMenuTree.tsx}, API
 * {@code GET /api/semu-menus}·{@code PUT /api/semu-menus/{menuId}/wiki}({@code SemuMenuApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 로그인 회원 누구나 연결 저장. 연결할 위키는 볼
 * 수 있어야 하고({@code requireViewWiki}), 목록의 연결 위키 번호도 볼 수 있는 것만 나온다. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.main.semumenu.biz;
