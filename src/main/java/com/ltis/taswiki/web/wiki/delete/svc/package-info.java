/**
 * 위키 삭제: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 위키 삭제: 삭제 표시({@code WE_USE_YN = 'N'}, 보호 코드 9, 지운 회원·시각 {@code WE_DEL_USER}·{@code WE_DEL_DATE}), 하위 글 수
 * 확인. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면 {@code pages/WikiViewPage.tsx}의 삭제 단추, API
 * {@code DELETE /api/wikis/{idx}}({@code WikiApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.delete.svc;
