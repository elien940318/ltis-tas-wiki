/**
 * 비밀번호 저장·비교·아이디 규칙(PasswordService, 공통 서비스). 로그인 회원 조회는 R-092에서 web.login.svc·biz로 옮겼다.
 *
 * <p>하는 일: 비밀번호 저장·비교(BCrypt, {@code encode}·{@code matches})와 아이디 규칙({@code normalizeUserId}: 소문자로, 허용 문자·길이 검사)을
 * 맡는 공통 서비스 {@code PasswordService}(R-018·R-034). 로그인·가입·비밀번호 변경·관리자 초기화가 모두 이것을 쓴다.</p>
 *
 * <p>규칙: 비밀번호는 여기서만 만들고 비교한다. 평문·저장 값·임시 비밀번호를 로그에 남기지 않는다. 표준 구조 밖의 공통
 * 서비스다({@code sdd/01_planning/03_architecture/application-layering.md} "공통 서비스").</p>
 */
package com.ltis.taswiki.web.login.service;
