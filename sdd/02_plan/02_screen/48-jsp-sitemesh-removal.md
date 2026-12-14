# 48. JSP·SiteMesh·jQuery·태그 라이브러리 제거와 오류 화면 교체 (9단계 9-5, 2/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-044, R-025, R-036 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-5 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `47-legacy-wiki-removal`, `46-admin-system-screens`, `41-login-join-screens` |
| 작성일 | 2026-11-26 |
| 구현 기록 | `03_build/02_screen/48-jsp-sitemesh-removal.md` |
| 검증 기록 | `04_verify/02_screen/48-jsp-sitemesh-removal.md` |
| 이후 변경 | `86-titles-local-tax-wiki`(오류 화면 탭 제목 "{오류} - TAS Wiki" → "{오류} - 지방세Wiki", R-089) |

## 사용자 결정
- 9-5를 셋으로 나눈 결정(2026-11-26)의 두 번째다. 48은 JSP·SiteMesh·jQuery·태그 라이브러리를 지우고 오류 화면을 바꾼다.
- 이번 작업에서 옮기거나 지울 기능 중 사용자가 쓰던 기능은 없다. 지우는 것은 모두 화면이 없어져 부르는 곳이 없는 코드다. 따라서 따로 묻지 않고, 오류 화면은 아래 "B"처럼 서버가 만드는 간단한 화면으로 옮긴다.

## 조사 결과 (지금 동작)
- 남은 JSP: `common/include/*`(헤더·푸터·`tags.jspf`·`jsconstants.jspf`), `common/logout.jsp`(쓰는 곳 없음), `decorators/default.jsp`(SiteMesh 레이아웃), `error/ERROR.jsp`·`ERROR403.jsp`·`ERROR404.jsp`·`space.jsp`.
  - 컨트롤러가 돌려주는 JSP 화면은 없다. 오류 화면만 JSP다.
  - 오류 화면은 `ErrorPageRegistrar`(400·403·404·500·기타)와 예외 처리기(`GliderwikiHandlerExceptionResolver`의 GET 화면, `/space/**`는 `space.jsp`), 접근 거부 처리기(`GliderwikiAccessDeniedHandler`의 GET 포워드)가 쓴다.
- SiteMesh 2: `TasWikiWebConfig.siteMeshFilterRegistration`, `WEB-INF/decorators.xml`·`sitemesh.xml`, 의존성 `opensymphony:sitemesh`.
- 태그 라이브러리: `WEB-INF/tags/common/wikihomelist.tag`, `tld/gliderwiki-function.tld`(`GliderWikiFunctions`, 테스트 4건)·`javascript.tld`, 의존성 `jstl`·`spring-security-taglibs`·`tomcat-embed-jasper`.
- 뷰: `InternalResourceViewResolver`(JSP), `json_`·`ajax_` 뷰(`JsonView`·`AjaxView`, `json-lib`·`flexjson`). `mvc:default-servlet-handler`가 WAR의 정적 파일(`resource/**`)과 JSP를 내려 준다.
- `GlobalRequestAttributesInterceptor`가 JSP용 요청 속성(`loginUser`·업로드 경로)을 넣는다. `LoginUserWebArgumentResolver`(`@LoginUser`)가 이 `loginUser` 속성을 읽는다.
- 옛 JS·JSP 헤더만 부르던 주소(React는 쓰지 않음)
  - `/menu/{type}`·`/menu/sub/{type}`·`/menu/headerMenu`(`CommonInfoController`, `json-lib`).
  - `/common/userinfo`·`/user/viewProfile`(`CommonController`), `/api/authority/wiki`(`AuthorityCheckController`).
  - `POST /space/checkSearchSpaceInfo`, `POST /user/addfriend`.
  - `/tempupload`·`/registUpload`(`FileController`, 옛 업로드 창).
- 정적 파일
  - `resource/glider`(1.4MB, 옛 화면 JS·CSS·이미지)·`resource/libs`(jQuery·플러그인)는 보안 설정에서 `security="none"`이다.
  - `resource/data`는 원본의 예시 업로드 파일이다. 방문 수 파일은 이미 데이터 폴더(`TasWikiPaths`)에 있고 `VisitCounter.VISIT_CACHE_FILE_PATH`는 쓰지 않는다.
  - React가 기본 이미지 두 개를 `resource/glider`에서 가져온다(`default_img.jpg` 프로필, `default_big.jpg` 공간 로고).
- `CommonServiceImpl.getHtmlSourceByWikiIdx` 등 옛 화면용 메서드가 남아 있다(호출 여부는 지운 뒤 컴파일로 확인).
- `PasswordChangeRequiredInterceptor`가 JSP 헤더의 `/menu/**`를 허용한다.
- 도구
  - 브라우저 `csrf-check.js`: `legacyJs`(jQuery·`wiki.js` 주입)로 인맥 추가(`/user/addfriend`)·`GliderWiki.logout()`·`$.ajax`를 쓰는 단계가 있다.
  - 권한 행렬 `read.sh`(`/api/authority/wiki`·`checkSearchSpaceInfo`)·`lists.sh`(`/menu/headerMenu`).

## 범위
### A. 지우는 것
- JSP 전부(`WEB-INF/views`), SiteMesh(필터·설정 2개·의존성), `WEB-INF/tags`·`tld`, `GliderWikiFunctions`와 테스트.
- `InternalResourceViewResolver`, `json_`·`ajax_` 뷰와 클래스, `mvc:default-servlet-handler`(WAR 정적 파일이 남지 않는다. 없는 주소는 DispatcherServlet이 404).
- `GlobalRequestAttributesInterceptor`. `LoginUserWebArgumentResolver`는 인증 정보(`AuthenticationUtils`)에서 바로 읽는다.
- 옛 JSON 주소 9개와 그것만 쓰던 서비스·DAO·매퍼 쿼리.
- `resource/glider`·`resource/libs`·`resource/data`, 보안 설정의 `security="none"` 2개와 `/resource/data/**` 규칙.
- 의존성: `sitemesh`·`jstl`·`spring-security-taglibs`·`tomcat-embed-jasper`, 쓰는 곳이 없어지면 `json-lib`·`flexjson`(flexjson이 없어지면 `lib/repo`도 지운다).
- `PasswordChangeRequiredInterceptor`의 `/menu/**` 허용.

### B. 오류 화면
- 새 `ErrorPageController`(`/error`, 모든 요청 방식): 원래 주소가 `/api/**`이면 JSON 오류(`api-conventions.md`), 아니면 서버가 만든 HTML 한 장(상태별 문구, 안내 문구, "처음으로" 링크). 문구는 이스케이프한다. 예외 원인·스택은 내보내지 않는다(R-044 유지).
- `ErrorPageRegistrar`의 모든 상태 → `/error`.
- 예외 처리기: API가 아닌 요청은 요청 방식과 상관없이 안내 문구를 요청 속성에 넣고 `sendError(상태)`. 오류 화면 뷰 이름(`/space` 등)과 `GliderwikiHandlerExceptionView`를 지운다.
- 접근 거부 처리기: API가 아닌 요청은 `sendError(403)`(JSP 포워드 삭제).
- `PasswordChangeRequiredInterceptor`가 `/error`를 막지 않게 한다.

### C. 화면
- 기본 이미지 두 개를 `frontend/src/assets/`로 옮기고 import한다(Vite가 `/app/assets/`에 해시 이름으로 낸다).

### D. 도구·문서
- 브라우저 도구: `legacyJs`를 지우고, 인맥 추가는 React API(`/api/me/friends`)로, 로그아웃·토큰 확인은 화면(React) 기준으로 바꾼다.
- 권한 행렬: 지운 주소 줄은 404 확인으로 바꾼다. 새 48 절: 오류 화면(HTML·JSON·상태), 지운 정적 파일 404, 비로그인 404의 동작.
- 문서: `runtime-architecture.md`(Spring Boot 구성·오류 화면·출력 이스케이프·정적 파일), `api-conventions.md`(없는 API 주소의 JSON 404), 회귀(새 F33), `CLAUDE.md`(JSP·`wiki.js`·jQuery 규칙 정리), 대장·로드맵·기준선.
- 앞 작업 `이후 변경`: JSP 오류 화면·SiteMesh·`gf:js`·옛 JSON 주소를 만들거나 고친 작업.

## 완료 기준
- JSP·SiteMesh·jQuery·태그 라이브러리가 저장소와 의존성에 없다. 빌드 결과(WAR)에 `WEB-INF/views`·`resource/`가 없다.
- 오류는 HTML(화면 요청)·JSON(`/api/**`)으로 맞는 상태 코드와 함께 보인다.
- 검증 결과: B4 실패 0, 권한 행렬 `!!` 0, 브라우저 전 단계 FAIL 0, 변환기 빌드 통과.

## 회귀 범위
- B1·B2·B3·B4, S4.
- F11·F12·F15·F16(권한·CSRF·접근 거부), F13, F18·F19(위키), F20(빌드), F21~F31(React 화면 전부, 헤더·로그인·관리자), F32.
- 배포하지 않는다.

## 실행 체크리스트
- [x] A 지우기
- [x] B 오류 화면
- [x] C 화면
- [x] D 도구·문서
- [x] 검증
- [x] 기록·커밋·푸시

## 메모
- 지운 컨트롤러만 쓰던 서비스·DAO·쿼리(`CommonInfoService`·`UserConnectionService` 등)도 함께 지웠다. 그 전부터 쓰는 곳이 없던 옛 클래스는 이번 범위가 아니라 남겼다(지운 정적 파일을 가리키던 `getHtmlSourceByWikiIdx`만 지움).
- 다음 49(실행형 JAR)는 이 작업으로 JSP가 없어져 가능해졌다.
