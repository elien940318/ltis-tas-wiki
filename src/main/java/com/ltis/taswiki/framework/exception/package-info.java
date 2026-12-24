/**
 * 앱 공통 예외와 화면 요청 예외 처리기.
 *
 * <p>하는 일: 앱 공통 예외(부모 {@code MetanetException}, 자원 없음 {@code ResourceNotFoundException}, 공간 권한 없음
 * {@code SpaceAccessDeniedException}, 로그인 실패 예외 등)와 화면 요청의 예외를 상태 코드로 바꿔 오류 화면으로 넘기는
 * 처리기({@code MetanetHandlerExceptionResolver}).</p>
 *
 * <p>흐름: 화면 요청의 예외·접근 거부는 {@code sendError(상태)}로 {@code /error}({@code ErrorPageController})에 넘기고, 원래 주소가
 * {@code /api/**}이면 JSON이다(R-044). 옛 예외({@code MsgException}·{@code PageMoveException}·FTP 예외)는 새 코드에서 쓰지 않는다.</p>
 */
package com.ltis.taswiki.framework.exception;
