/**
 * 여러 기능이 함께 쓰는 VO: 자체 ORM 엔티티(WE_* 테이블 한 행, 옛 구조)·업무 열거형·로그인 세션 값 등(옛 web/domain·web/vo) (R-092).
 *
 * <p>하는 일: 여러 기능이 함께 쓰는 값: 자체 ORM 엔티티({@code We*}, {@code WE_*} 테이블 한 행), 업무 열거형(공개 범위 {@code AuthorityType}, 가입 상태
 * {@code JoinStatus} 등), 로그인 세션 값({@code MemberSessionVo}), 업로드 파일 정보.</p>
 *
 * <p>주의: 엔티티는 자체 ORM이 모든 컬럼을 INSERT·UPDATE하므로 새 컬럼을 넣지 않는다(새 컬럼은 매퍼에서만). {@code WeUser}처럼 비밀번호 저장 값이 든 객체를 API로
 * 내보내지 않고, {@code MemberSessionVo}에 비밀번호를 담지 않는다(R-018·R-022).</p>
 */
package com.ltis.taswiki.web.common.biz.dao.vo;
