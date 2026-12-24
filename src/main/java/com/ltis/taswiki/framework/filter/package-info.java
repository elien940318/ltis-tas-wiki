/**
 * 요청 단위 안전망 필터(트랜잭션 누수 정리).
 *
 * <p>하는 일: 요청이 끝났는데 작업 스레드에 트랜잭션 자원이 남아 있으면 정리하는 안전망 필터({@code TransactionLeakGuardFilter}). 정리하면 로그에
 * {@code 트랜잭션 누수} ERROR를 남긴다.</p>
 *
 * <p>주의: 안전망일 뿐이다. 이 로그가 보이면 커밋·롤백 없이 빠져나간 코드를 찾아 고친다(R-040). 새 코드는 선언 방식({@code @Transactional}, 경계는 SVCImpl)을 쓴다.</p>
 */
package com.ltis.taswiki.framework.filter;
