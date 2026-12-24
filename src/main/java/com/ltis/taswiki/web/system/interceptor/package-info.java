/**
 * MVC 인터셉터(관리자가 비밀번호를 초기화한 회원의 다른 요청 막기).
 *
 * <p>하는 일: 관리자가 비밀번호를 초기화한 회원({@code WE_USER_PWD_RESET_YN = 'Y'})은 비밀번호를 바꾸기 전까지 다른 화면·API를 쓰지 못하게
 * 막는다({@code PasswordChangeRequiredInterceptor}). API는 {@code PASSWORD_CHANGE_REQUIRED} 응답을 주고,
 * 화면({@code api/client.ts})이 비밀번호 화면으로 보낸다.</p>
 *
 * <p>허용: 비밀번호 변경 화면, 화면 파일({@code /app/assets/**}), 화면이 부르는 {@code GET /api/me}·{@code POST /api/me/password}, 옛 주소
 * {@code GET /user/password}, 오류 화면 {@code /error}. 로그아웃은 보안 필터가 처리해 여기를 지나지 않는다. 더 열어야 하면 이 클래스의 허용 조건을 고친다.</p>
 */
package com.ltis.taswiki.web.system.interceptor;
