/**
 * 공간 만들기·설정·로고·가입 관리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 공간 만들기·설정(이름·설명·공개 범위·그룹·회원 권한)·로고, 가입 신청 승인·거절, 초대. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다.
 * 화면 {@code pages/SpaceFormPage.tsx}·{@code SpaceMembersPage.tsx}, API {@code POST /api/spaces},
 * {@code /api/spaces/{idx}/settings}·{@code logo}·{@code joins},
 * {@code /api/space-members/*}({@code SpaceSettingsApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.space.settings.svc;
