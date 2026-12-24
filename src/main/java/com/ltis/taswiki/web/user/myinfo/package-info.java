/**
 * 내 정보: 프로필·사진·비밀번호·탈퇴·공간 가입·인맥(서비스 + MyInfoDQM, 쓰기는 테이블 DEM).
 *
 * <p>하는 일: 내 정보: 프로필(이름·닉네임·사이트)·사진·비밀번호·탈퇴·공간 가입 현황·인맥, 그리고 그룹 관리자의 내 그룹 회원 관리({@code MyGroupBIZ}, 82). 화면
 * {@code pages/MyInfoPages.tsx}, API
 * {@code /api/me/profile}·{@code photo}·{@code password}·{@code away}·{@code space-joins}·{@code friends}({@code MyInfoApiController}),
 * {@code /api/me/groups/**}({@code MyGroupApiController}). 권한: 본인. 회원 번호를 요청 값으로 받지 않는다. 내 그룹은 그 그룹의 그룹 관리자이고 등급
 * 3 이상.</p>
 *
 * <p>구성: {@code svc}(SVC) → {@code svc/impl}(SVCImpl, 트랜잭션) → {@code biz}(BIZ, 업무 로직·권한) → {@code biz/dao}(매퍼). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.user.myinfo;
