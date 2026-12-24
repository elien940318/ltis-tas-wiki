/**
 * 공간 게시판: 이 기능만 쓰는 VO (R-092).
 *
 * <p>하는 일: 공간 게시판: 글 목록·읽기·쓰기·고치기·지우기와 댓글. 이 폴더는 이 기능에서만 쓰는 값 객체(요청 본문, 검사를 마친 값, 조회 결과 묶음)다.</p>
 *
 * <p>규칙: 여러 기능이 함께 쓰는 VO·엔티티는 {@code web.common.biz.dao.vo}에 둔다. 비밀번호 저장 값이 든 도메인 객체({@code WeUser} 등)를 API 응답으로
 * 그대로 내보내지 않는다(R-022, 응답은 {@code api} 패키지의 전용 VO).</p>
 */
package com.ltis.taswiki.web.space.board.biz.dao.vo;
