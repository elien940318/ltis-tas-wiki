/**
 * 내 정보: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 내 정보: 프로필(이름·닉네임·사이트)·사진·비밀번호·탈퇴·공간 가입 현황·인맥, 그리고 그룹 관리자의 내 그룹 회원 관리({@code MyGroupBIZ}, 82). 이 폴더는 서비스
 * 구현({@code XxxSVCImpl}, {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.web.user.myinfo.svc.impl;
