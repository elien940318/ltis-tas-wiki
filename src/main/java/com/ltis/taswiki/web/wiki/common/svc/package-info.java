/**
 * 즐겨찾기·인맥·임시 첨부·포인트 등 공통 업무: 서비스 인터페이스(SVC, 컨트롤러가 부르는 메서드) (R-092).
 *
 * <p>하는 일: 여러 기능이 함께 쓰는 업무: 공간·위키 즐겨찾기 추가·삭제, 인맥 삭제, 저장 전 임시 첨부, 활동 포인트. 이 폴더는 그 기능을 컨트롤러에 열어 주는 서비스
 * 인터페이스({@code XxxSVC})다. API {@code /api/favorites/**}·{@code /api/friends}({@code UserApiController}) 등. 다른
 * BIZ도 부른다.</p>
 *
 * <p>흐름: API 컨트롤러가 이 인터페이스를 주입받아({@code @Autowired}) 부르고, 구현은 {@code svc/impl}에 있다. 회원은 요청 값이 아니라 로그인
 * 세션({@code @LoginUser})에서 받은 값을 넘긴다(R-022). 규칙:
 * {@code sdd/01_planning/03_architecture/application-layering.md}.</p>
 */
package com.ltis.taswiki.web.wiki.common.svc;
