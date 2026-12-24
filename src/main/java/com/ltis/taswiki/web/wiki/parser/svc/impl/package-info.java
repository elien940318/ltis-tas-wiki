/**
 * 위키 공감·신고·즐겨찾기: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 위키 공감·신고(포인트 반영)와 위키 즐겨찾기 추가. 패키지 이름({@code parser})은 원본 구조에서 온 것이다(옛 위키 문법 해석기는 없어졌다). 이 폴더는 서비스
 * 구현({@code XxxSVCImpl}, {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.web.wiki.parser.svc.impl;
