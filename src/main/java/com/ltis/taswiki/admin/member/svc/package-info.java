/**
 * 관리자 회원·그룹 관리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 관리자 회원·그룹 관리: 가입 승인(기본 그룹에 넣음), 등급·포인트 수정, 비밀번호 초기화(임시 비밀번호는 한 번만 보임), 그룹 만들기·지우기·그룹 관리자 지정, 그룹 회원
 * 넣기·빼기. 내 그룹 화면({@code web.user.myinfo}의 {@code MyGroupBIZ})도 그룹 회원 업무를 여기서 빌려 쓴다. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스
 * 인터페이스({@code XxxSVC})다. 화면 {@code pages/AdminMemberPages.tsx}, API
 * {@code /api/admin/users/**}·{@code groups/**}({@code AdminUserApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.admin.member.svc;
