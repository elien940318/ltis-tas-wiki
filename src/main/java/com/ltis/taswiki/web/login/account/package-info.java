/**
 * 로그인 전 계정 기능: 첫 화면 통계, 가입, 아이디 찾기(새 구조, AccountDQM).
 *
 * <p>하는 일: 로그인 전 계정 기능: 가입, 아이디 찾기, 로그인 화면의 통계. 개발 환경 로그인 화면에 보일 시험 계정 목록({@code DevLoginAccounts}, 운영
 * {@code prod}에서는 꺼짐)도 둔다. 화면 {@code pages/GuestPages.tsx}(로그인·가입), API
 * {@code /api/account/join}·{@code find-id}·{@code home}({@code AccountApiController}). 권한: 비로그인 허용(보안 설정의 몇 안
 * 되는 예외, R-041). 가입한 계정은 관리자가 승인해야 로그인할 수 있다.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 *
 * <p>이 패키지 바로 아래의 {@code DevLoginAccounts}는 개발 환경 로그인 화면에만 보이는 시험 계정 목록이다.</p>
 */
package com.ltis.taswiki.web.login.account;
