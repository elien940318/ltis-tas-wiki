/**
 * 관리자 첫 화면·공간·위키·키워드·게시판 관리: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 관리자 첫 화면(현황 수)과 공간·위키·키워드·게시판 관리: 공간 정보 고치기·지우기, 위키 찾기·상태 바꾸기·여러 개 지우기·삭제 이력, 태그 지우기, 모든 공간의 게시글 보기. 이
 * 폴더는 서비스 구현({@code XxxSVCImpl}, {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.admin.content.svc.impl;
