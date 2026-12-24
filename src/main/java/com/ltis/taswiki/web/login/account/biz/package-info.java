/**
 * 가입·아이디 찾기·첫 화면 통계(로그인 전): 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 로그인 전 계정 기능: 가입, 아이디 찾기, 로그인 화면의 통계. 개발 환경 로그인 화면에 보일 시험 계정 목록({@code DevLoginAccounts}, 운영
 * {@code prod}에서는 꺼짐)도 둔다. 이 폴더는 그 업무 로직({@code XxxBIZ}, {@code @Component})이다. 화면
 * {@code pages/GuestPages.tsx}(로그인·가입), API
 * {@code /api/account/join}·{@code find-id}·{@code home}({@code AccountApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 비로그인 허용(보안 설정의 몇 안 되는 예외,
 * R-041). 가입한 계정은 관리자가 승인해야 로그인할 수 있다. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.login.account.biz;
