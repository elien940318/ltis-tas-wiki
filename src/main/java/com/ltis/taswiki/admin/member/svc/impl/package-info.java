/**
 * 관리자 회원·그룹 관리: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 관리자 회원·그룹 관리: 가입 승인(기본 그룹에 넣음), 등급·포인트 수정, 비밀번호 초기화(임시 비밀번호는 한 번만 보임), 그룹 만들기·지우기·그룹 관리자 지정, 그룹 회원
 * 넣기·빼기. 내 그룹 화면({@code web.user.myinfo}의 {@code MyGroupBIZ})도 그룹 회원 업무를 여기서 빌려 쓴다. 이 폴더는 서비스
 * 구현({@code XxxSVCImpl}, {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.admin.member.svc.impl;
