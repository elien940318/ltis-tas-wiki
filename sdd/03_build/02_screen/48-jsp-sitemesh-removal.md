# 48. JSP·SiteMesh·jQuery·태그 라이브러리 제거와 오류 화면 교체 (9단계 9-5, 2/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-044, R-025, R-036 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `47-legacy-wiki-removal`, `46-admin-system-screens`, `41-login-join-screens` |
| 계획 | `02_plan/02_screen/48-jsp-sitemesh-removal.md` |
| 검증 | `04_verify/02_screen/48-jsp-sitemesh-removal.md` |
| 날짜 | 2026-11-26 |
| 이후 변경 | `86-titles-local-tax-wiki`(오류 화면 탭 제목 "{오류} - TAS Wiki" → "{오류} - 지방세Wiki", R-089) |

## 결과 요약
남은 JSP(공통 레이아웃·헤더·오류 화면), SiteMesh, 옛 화면 정적 파일(jQuery·`resource/glider`·`resource/data`), JSP 태그 라이브러리, JSP용 뷰 리졸버·인터셉터, 옛 JS만 부르던 JSON 주소 9개를 지웠다. 이제 화면은 React뿐이고, 저장소와 WAR에 JSP가 없다.

오류 화면은 서버가 만드는 `/error` 하나다. 화면 요청은 HTML, 원래 주소가 `/api/**`이면 JSON으로 답한다. 없는 API 주소도 이제 JSON 404다(전에는 HTML 404 화면).

## A. 지운 것
| 대상 | 내용 |
|---|---|
| JSP·SiteMesh | `WEB-INF/views` 전부(공통 헤더·푸터·`tags.jspf`·`jsconstants.jspf`, `logout.jsp`, `decorators/default.jsp`, `error/*.jsp` 4개), `WEB-INF/decorators.xml`·`sitemesh.xml`, `TasWikiWebConfig.siteMeshFilterRegistration` |
| 태그 라이브러리 | `WEB-INF/tags`, `WEB-INF/tld`(2개), `framework/util/GliderWikiFunctions`(`gf:js` 등)와 테스트(4), `web/system/tags`(JS 태그 2개) |
| 뷰·인터셉터 | `InternalResourceViewResolver`, `json_`·`ajax_` 뷰(`framework/util/ajax` 4개), `mvc:default-servlet-handler`, `GlobalRequestAttributesInterceptor`(JSP용 요청 속성). `LoginUserWebArgumentResolver`는 인증 정보(`AuthenticationUtils.getGliderwikiUser`)에서 바로 읽는다 |
| 옛 JSON 주소 | `CommonInfoController`(`/menu/{type}`·`/menu/sub/{type}`·`/menu/headerMenu`), `FileController`(`/tempupload`·`/registUpload`), `CommonController`(`/common/userinfo`·`/user/viewProfile`), `AuthorityCheckController`(`/api/authority/wiki`), `SpaceController.checkSearchSpaceInfo`, `MyInfoController.addFiend`(`/user/addfriend`) |
| 그것만 쓰던 코드 | `CommonInfoService(Impl)`·`CommonInfoDao(Impl)`(쿼리 `CommonManage.getSubMenuByAuth`·`getTitleMenuByAuth`), `UserConnectionService(Impl)`·`UserConnectionDao(Impl)`(쿼리 `MemberManage.getConnectionToMe`), `AddFriendVo`(별칭), `WebConstant`, `CommonService.getUserInfo`·`getUserProfileInfo`, `getHtmlSourceByWikiIdx`(전부터 쓰는 곳 없음, 지운 CSS를 가리킴), `VisitCounter.VISIT_CACHE_FILE_PATH`(전부터 쓰지 않음) |
| 정적 파일 | `resource/glider`(1.4MB), `resource/libs`(jQuery·플러그인), `resource/data`(원본 예시 파일) |
| 보안 설정 | `security="none"` 2개(`/resource/glider/**`·`/resource/libs/**`), `/resource/data/**` 규칙. 보안 필터 밖 경로가 없어졌다 |
| 의존성 | `sitemesh`, `jstl`, `spring-security-taglibs`, `tomcat-embed-jasper`, `json-lib`·`ezmorph`, `flexjson`과 저장소 안의 `lib/repo`(이제 모든 의존성을 Maven Central에서 받는다) |
| `PasswordChangeRequiredInterceptor` | JSP 헤더 조각 `/menu/**` 허용을 지우고 `/error`를 허용했다 |

## B. 오류 화면
| 파일 | 내용 |
|---|---|
| `web/error/ErrorPageController`(새) | `/error`, 모든 요청 방식. 상태는 `javax.servlet.error.status_code`(직접 열면 404). 원래 주소(`javax.servlet.error.request_uri`)가 `/api/**`이면 `ApiResponses.writeError`로 JSON. 그 밖에는 HTML 한 장: 상태 번호, 상태별 제목, 안내 문구(예외 처리기가 넣은 요청 속성 `message` 또는 상태별 기본 문구, `HtmlUtils.htmlEscape`), "처음으로" 링크. 외부 자원·화면 빌드를 쓰지 않는다. `Cache-Control: no-store` |
| `TasWikiWebConfig.errorPageRegistrar` | 상태별 JSP 4개 + 기본 → 모든 상태를 `/error` 하나로 |
| `GliderwikiHandlerExceptionResolver` | API가 아닌 요청은 요청 방식과 상관없이 안내 문구를 요청 속성(`ERROR_MESSAGE_ATTRIBUTE`)에 넣고 `sendError(상태)`. GET용 뷰 이름 처리(`generateView`·`parseViewName`·`viewList`)와 `GliderwikiHandlerExceptionView`를 지웠다. 상태 판정·API JSON은 그대로 |
| `GliderwikiException`·`SpaceAccessDeniedException` | 오류 뷰 이름(`viewName`, `DEFAULT_VIEW_NAME`, `/ERROR403`)을 지웠다 |
| `GliderwikiAccessDeniedHandler` | 화면 요청은 요청 방식과 상관없이 `sendError(403)`(GET이면 JSP로 포워드하던 처리와 `errorPage` 속성 삭제). API 403 JSON·CSRF 코드는 그대로 |

## C. 화면 (`frontend/`)
- 기본 그림 `default_img.jpg`(프로필)·`default_big.jpg`(공간 로고)를 `src/assets/`로 옮기고 `api/me.ts`·`api/spaces.ts`에서 import한다. 둘 다 4KB 아래라 Vite가 JS 안에 data URI로 넣는다.
- `SpacePages.test.tsx`의 기본 그림 주소 기대값을 상수(`DEFAULT_SPACE_LOGO`)로 바꿨다.

## D. 테스트·도구·문서
- 단위 테스트
  - `web/error/ErrorPageControllerTest`(새, 4): HTML 404 기본 문구, 안내 문구 이스케이프, API JSON 404, 500 문구·직접 열면 404.
  - `GliderwikiHandlerExceptionResolverTest`: 5 → 4. 뷰 이름 시험을 sendError·안내 문구 시험으로 바꿨다.
  - `PasswordChangeRequiredInterceptorTest`: `/menu/headerMenu`는 막히고 `POST /error`는 열린다.
- 권한 행렬
  - `write.sh` 새 48 절(26줄): 오류 화면(HTML 404·400·403, API JSON 404·403, 비로그인 302·404), 옛 정적 파일 404, 옛 JSON 주소 404(405).
  - `read.sh`: 옛 확인 주소 2줄을 "지움 404·405"로.
  - `lists.sh`: `/menu/headerMenu` 대신 `/api/menus`에서 비공개 이름이 새지 않는지 본다.
- 브라우저 도구(`csrf-check.js`)
  - jQuery·`wiki.js`를 넣던 `legacyJs`를 지우고, React 클라이언트와 같은 `appFetch`(쿠키 `XSRF-TOKEN` → 헤더)로 바꿨다.
  - main: 인맥 추가를 `POST /api/friends`로. react: 공간 즐겨찾기 추가를 fetch로.
  - rest: 로그아웃을 React 헤더 버튼으로, 토큰이 바뀐 뒤의 요청은 React 화면에서 보낸다.
  - README를 고쳤다.
- `01_planning` 갱신
  - `runtime-architecture.md`(실행·프레임워크·빌드·화면 표, 비로그인 허용, 오류 화면, 화면 예외 처리, 출력 이스케이프, CSRF, 화면과 서버의 통신).
  - `api-conventions.md`(없는 API 주소도 JSON 404, `TasApi` 삭제), 회귀 F33.
  - `CLAUDE.md`(스택, 기본 거부, CSRF, 이스케이프, 오류 화면 규칙), 대장·로드맵, B4 기준선.
- 앞 작업 `이후 변경`: 07, 16, 19, 22, 23, 24, 40.

## 메모
- 남은 옛 주소 이동(`/wiki/**`·`/space/**`·`/user/**`·`/admin/**`·`/search`·`/template/**`)은 메뉴·북마크·문서 안 링크 때문에 남긴다.
- 실행형 JAR 전환(49)에서는 WAR 전용 부분(`src/main/webapp/META-INF`, `SpringBootServletInitializer`, `WEB-INF/databases`의 옛 ERD 파일, React 빌드 위치 `/app/`)을 정리한다.
