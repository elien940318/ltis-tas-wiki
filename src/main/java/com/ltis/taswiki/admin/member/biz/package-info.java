/**
 * 관리자 회원·그룹 관리: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 관리자 회원·그룹 관리: 가입 승인(기본 그룹에 넣음), 등급·포인트 수정, 비밀번호 초기화(임시 비밀번호는 한 번만 보임), 그룹 만들기·지우기·그룹 관리자 지정, 그룹 회원
 * 넣기·빼기. 내 그룹 화면({@code web.user.myinfo}의 {@code MyGroupBIZ})도 그룹 회원 업무를 여기서 빌려 쓴다. 이 폴더는 그 업무
 * 로직({@code XxxBIZ}, {@code @Component})이다. 화면 {@code pages/AdminMemberPages.tsx}, API
 * {@code /api/admin/users/**}·{@code groups/**}({@code AdminUserApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 등급 9. 자기 등급 바꾸기·기본 그룹 지우기는
 * 막는다. 그룹 회원 넣기·빼기는 그 그룹의 그룹 관리자도 한다. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.admin.member.biz;
