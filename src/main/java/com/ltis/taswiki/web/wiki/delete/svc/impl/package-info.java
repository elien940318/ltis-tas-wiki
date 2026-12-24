/**
 * 위키 삭제: 서비스 구현(SVCImpl, 트랜잭션 경계, BIZ에 위임만) (R-092).
 *
 * <p>하는 일: 위키 삭제: 삭제 표시({@code WE_USE_YN = 'N'}, 보호 코드 9, 지운 회원·시각 {@code WE_DEL_USER}·{@code WE_DEL_DATE}), 하위 글 수
 * 확인. 이 폴더는 서비스 구현({@code XxxSVCImpl}, {@code @Service})으로, 트랜잭션 경계만 두고 같은 기능의 BIZ에 그대로 위임한다.</p>
 *
 * <p>규칙: 클래스에 {@code @Transactional(rollbackFor = Throwable.class)}, 조회 메서드는
 * {@code @Transactional(readOnly = true)}. 업무 로직과 권한 검사는 여기 두지 않고 BIZ에 둔다. 프로그램 방식
 * 트랜잭션({@code tx.getTransaction()})을 새로 쓰지 않는다(R-040).</p>
 */
package com.ltis.taswiki.web.wiki.delete.svc.impl;
