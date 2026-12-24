/**
 * 관리자 헤더 메뉴·접근 제어: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 헤더 메뉴({@code WE_MENU}, 맨 위 메뉴와 하위 메뉴, 볼 수 있는 등급)와 접근 제어(IP 차단, {@code WE_ACCESS}) 관리. 헤더가 읽는 메뉴
 * 목록({@code /api/menus})도 여기서 준다. 이 폴더는 서비스 구현({@code XxxSVCImpl}, {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에
 * 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.admin.system.svc.impl;
