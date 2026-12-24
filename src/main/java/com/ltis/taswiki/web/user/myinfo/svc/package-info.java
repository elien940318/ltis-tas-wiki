/**
 * 내 정보: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 내 정보: 프로필(이름·닉네임·사이트)·사진·비밀번호·탈퇴·공간 가입 현황·인맥, 그리고 그룹 관리자의 내 그룹 회원 관리({@code MyGroupBIZ}, 82). 이 폴더는 그
 * 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면 {@code pages/MyInfoPages.tsx}, API
 * {@code /api/me/profile}·{@code photo}·{@code password}·{@code away}·{@code space-joins}·{@code friends}({@code MyInfoApiController}),
 * {@code /api/me/groups/**}({@code MyGroupApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.user.myinfo.svc;
