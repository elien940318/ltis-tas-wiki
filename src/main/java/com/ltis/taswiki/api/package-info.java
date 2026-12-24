/**
 * React 화면이 부르는 REST API(/api/**) 컨트롤러와 응답 전용 값·공통 도우미. 규칙은 sdd/01_planning/05_api/api-conventions.md.
 *
 * <p>하는 일: React 화면이 부르는 REST API 컨트롤러({@code XxxApiController})와 응답 전용 VO(camelCase 이름), 공통
 * 도우미({@code ApiResponses}·{@code ApiException}, 업로드 그림 검사 {@code UploadedImage} 등). 컨트롤러는 요청을 받아 SVC를 부르고 JSON을
 * 돌려줄 뿐이다.</p>
 *
 * <p>규칙: 회원 번호는 요청 값으로 받지 않고 로그인 세션({@code @LoginUser})에서 가져온다. 도메인 객체({@code WeUser} 등)를 그대로 내보내지 않는다(R-022). 상태를
 * 바꾸는 요청은 GET이 아니다(CSRF, R-026). 공간에 딸린 데이터는 {@code SpacePermissionService}로 권한을 검사한다(R-043, 검사는 BIZ에서). 주소·응답
 * 규칙: {@code sdd/01_planning/05_api/api-conventions.md}.</p>
 */
package com.ltis.taswiki.api;
