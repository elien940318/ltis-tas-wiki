/**
 * 로그인 회원 조회·가입 저장·비밀번호 변경: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 로그인할 때 회원 읽기(Spring Security의 {@code MetanetUserDetailService}가 부름), 가입 저장, 비밀번호 저장 값 읽기·변경, 마지막 방문 시각.
 * 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 로그인 폼 {@code POST /user/login}(Spring Security), 비밀번호 변경
 * {@code /api/me/password}({@code MyInfoApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.login.svc;
