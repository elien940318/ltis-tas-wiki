/**
 * 관리자 첫 화면·공간·위키·키워드·게시판 관리: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 관리자 첫 화면(현황 수)과 공간·위키·키워드·게시판 관리: 공간 정보 고치기·지우기, 위키 찾기·상태 바꾸기·여러 개 지우기·삭제 이력, 태그 지우기, 모든 공간의 게시글 보기. 이
 * 폴더는 그 기능을 컨트롤러에 열어 주는 서비스 인터페이스({@code XxxSVC})다. 화면 {@code pages/AdminPages.tsx}, API
 * {@code /api/admin/overview}·{@code spaces}·{@code wikis}·{@code keywords}·{@code posts}({@code AdminContentApiController}).</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.admin.content.svc;
