/**
 * 내 정보: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 내 정보: 프로필(이름·닉네임·사이트)·사진·비밀번호·탈퇴·공간 가입 현황·인맥, 그리고 그룹 관리자의 내 그룹 회원 관리({@code MyGroupBIZ}, 82). 이 폴더는 그 업무
 * 로직({@code XxxBIZ}, {@code @Component})이다. 화면 {@code pages/MyInfoPages.tsx}, API
 * {@code /api/me/profile}·{@code photo}·{@code password}·{@code away}·{@code space-joins}·{@code friends}({@code MyInfoApiController}),
 * {@code /api/me/groups/**}({@code MyGroupApiController}).</p>
 *
 * <p>흐름: {@code svc/impl}의 SVCImpl(또는 다른 BIZ)이 부르고, 이 기능의 {@code biz/dao} 매퍼와 공통 매퍼({@code web.common.biz.dao}), 공통
 * 서비스({@code SpacePermissionService}·{@code PasswordService} 등)를 부른다. 권한 검사는 여기서 한다: 본인. 회원 번호를 요청 값으로 받지 않는다. 내
 * 그룹은 그 그룹의 그룹 관리자이고 등급 3 이상. 트랜잭션은 직접 열지 않는다(SVCImpl이 연다).</p>
 */
package com.ltis.taswiki.web.user.myinfo.biz;
