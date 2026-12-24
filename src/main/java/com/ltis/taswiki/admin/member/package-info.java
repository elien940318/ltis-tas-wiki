/**
 * 관리자 회원·그룹 관리(서비스 + AdminMemberDQM, 쓰기는 테이블 DEM).
 *
 * <p>하는 일: 관리자 회원·그룹 관리: 가입 승인(기본 그룹에 넣음), 등급·포인트 수정, 비밀번호 초기화(임시 비밀번호는 한 번만 보임), 그룹 만들기·지우기·그룹 관리자 지정, 그룹 회원
 * 넣기·빼기. 내 그룹 화면({@code web.user.myinfo}의 {@code MyGroupBIZ})도 그룹 회원 업무를 여기서 빌려 쓴다. 화면
 * {@code pages/AdminMemberPages.tsx}, API
 * {@code /api/admin/users/**}·{@code groups/**}({@code AdminUserApiController}). 권한: 등급 9. 자기 등급 바꾸기·기본 그룹 지우기는
 * 막는다. 그룹 회원 넣기·빼기는 그 그룹의 그룹 관리자도 한다.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.admin.member;
