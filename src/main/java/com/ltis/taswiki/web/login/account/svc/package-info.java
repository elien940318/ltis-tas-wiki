/**
 * 가입·아이디 찾기·첫 화면 통계(로그인 전): 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 로그인 전 계정 기능: 가입, 아이디 찾기, 로그인 화면의 통계. 개발 환경 로그인 화면에 보일 시험 계정 목록({@code DevLoginAccounts}, 운영
 * {@code prod}에서는 꺼짐)도 둔다. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면
 * {@code pages/GuestPages.tsx}(로그인·가입), API
 * {@code /api/account/join}·{@code find-id}·{@code home}({@code AccountApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.login.account.svc;
