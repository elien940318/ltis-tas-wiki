/**
 * 회원 활동·즐겨찾기·탈퇴: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 회원 활동: 내 즐겨찾기 목록, 공간 가입 신청·초대 상태 바꾸기(수락·취소), 회원 탈퇴 처리. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스
 * 인터페이스({@code XxxSVC})다. API {@code /api/me/favorites}({@code MeApiController}),
 * {@code /api/space-joins/{idx}}({@code UserApiController}). 탈퇴는 내 정보({@code MyInfoBIZ})가 부른다.</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.user.svc;
