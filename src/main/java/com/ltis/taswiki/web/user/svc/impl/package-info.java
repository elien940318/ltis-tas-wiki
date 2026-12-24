/**
 * 회원 활동·즐겨찾기·탈퇴: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 회원 활동: 내 즐겨찾기 목록, 공간 가입 신청·초대 상태 바꾸기(수락·취소), 회원 탈퇴 처리. 이 폴더는 서비스 구현({@code XxxSVCImpl},
 * {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.web.user.svc.impl;
