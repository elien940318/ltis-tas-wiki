/**
 * 관리자 헤더 메뉴·접근 제어: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 헤더 메뉴({@code WE_MENU}, 맨 위 메뉴와 하위 메뉴, 볼 수 있는 등급)와 접근 제어(IP 차단, {@code WE_ACCESS}) 관리. 헤더가 읽는 메뉴
 * 목록({@code /api/menus})도 여기서 준다. 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면
 * {@code pages/AdminSystemPages.tsx}, API
 * {@code /api/admin/menus/**}·{@code access/**}({@code AdminSystemApiController}), 헤더 메뉴
 * {@code /api/menus}({@code MenuApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 관리는 등급 9, 헤더 메뉴 읽기는 로그인(메뉴의
 * 접근 레벨 ≤ 내 등급). 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.admin.system.biz;
