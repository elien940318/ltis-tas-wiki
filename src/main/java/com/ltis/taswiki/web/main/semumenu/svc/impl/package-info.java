/**
 * 메뉴별 위키: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-096).
 *
 * <p>하는 일: 대시보드 "메뉴별 위키" 트리: 업무 메뉴({@code WE_SEMU_MENU})를 보여 주고 메뉴마다 위키 하나를 연결({@code WE_SEMU_MENU_WIKI})한다. 메뉴 자체는
 * DB에 직접 넣는다(관리 화면 없음). 이 폴더는 서비스 구현({@code XxxSVCImpl}, {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.web.main.semumenu.svc.impl;
