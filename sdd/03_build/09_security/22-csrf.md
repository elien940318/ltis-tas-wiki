# 22. CSRF 보호 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-026 |
| 계획 | `02_plan/09_security/22-csrf.md` |
| 검증 | `04_verify/09_security/22-csrf.md` |
| 이후 변경 | `24-spring-boot`(R-044 화면 오류 응답: POST 전용 주소의 GET이 404 대신 405·400), `34-wiki-list-screens`(`sysinfo.jsp` 삭제, 브라우저 도구 `main` 단계의 옛 템플릿 화면 시나리오를 지우고 `lists` 단계 추가), `45-admin-member-screens`(`/admin/group/adduser`·`/admin/user/approve`·`resetPassword` 삭제, React 화면의 API로), `47-legacy-wiki-removal`(옛 위키 저장·첨부·댓글 경로 삭제), `48-jsp-sitemesh-removal`(`wiki.js`의 CSRF 처리·`/user/addfriend` 삭제, 화면은 React 클라이언트) |
| 구현일 | 2026-11-23 |

## 보안 설정
| 파일 | 내용 |
|---|---|
| `WEB-INF/spring/security/applicationContext-web-security.xml` | `<csrf disabled="true"/>` → `<csrf token-repository-ref="csrfTokenRepository"/>`. 빈 `csrfTokenRepository` = `CookieCsrfTokenRepository.withHttpOnlyFalse()`(쿠키 `XSRF-TOKEN`, 헤더 `X-XSRF-TOKEN`, 파라미터 `_csrf`). 검사 대상·예외 경로는 기본값 그대로(GET·HEAD·OPTIONS·TRACE 외 전부, 예외 없음) |
| `GliderwikiAccessDeniedHandler` | `/api/**`에서 `CsrfException`이면 403 `CSRF_INVALID`(그 밖의 권한 거부는 `FORBIDDEN`). 화면 경로의 처리는 그대로(GET이 아니면 레이아웃 없는 403) |

CSRF를 켜면서 Security가 함께 바꾸는 동작:
- 로그아웃 필터가 POST `/logout`만 처리한다.
- 로그인하면 토큰을 새로 만든다(`CsrfAuthenticationStrategy`). 쿠키 저장소라 새 쿠키가 응답에 실린다.
- Spring `form:form`(POST)에 숨은 `_csrf` 필드가 자동으로 들어간다(`CsrfRequestDataValueProcessor`).

## 화면 공통 처리 (`resource/glider/common/wiki.js`)
모든 레이아웃(default·guest 데코레이터, 관리자 헤더, 관리자 로그인)이 불러온다.
- `GliderWiki.Csrf`: `token()`은 요청을 보낼 때마다 쿠키를 읽는다. `addToForm(form)`은 POST 폼에 숨은 `_csrf` 필드를 넣거나 값을 바꾼다.
- `$.ajaxPrefilter`: 같은 출처로 가는 GET·HEAD·OPTIONS·TRACE 외의 jQuery AJAX에 `X-XSRF-TOKEN` 헤더. 호출마다 `beforeSend`를 쓰는 곳이 있어 `ajaxSetup` 대신 prefilter다. `TasApi`(`tas-api.js`)와 jquery.form(XHR 업로드)도 `$.ajax`를 거친다.
- 폼: `document`의 `submit` 이벤트(캡처 단계)와 `HTMLFormElement.prototype.submit` 감싸기. 사용자가 버튼으로 제출하는 폼, 스크립트의 `form.submit()`, jQuery `$(form).submit()`, JS로 만든 폼(`$.form.post`, 접근 제어 삭제 폼)이 모두 지나간다.
- `GliderWiki.logout(redirect)`: `$.form.post("/logout", {"spring-security-redirect": redirect})`.

## 로그아웃
| 파일 | 전 | 후 |
|---|---|---|
| `admin/include/adminHeader.jsp` | `<a href="/logout?spring-security-redirect=/admin/wikiadminlogin">` | `GliderWiki.logout('/admin/wikiadminlogin')` |
| `index.jsp` | `location.href='/logout'` | `GliderWiki.logout()` |
| `user/profile/profile.jsp` | 탈퇴 3초 뒤 `/logout`으로 이동 | `GliderWiki.logout()` |
| `common/include/TitleHeader.jsp` | `<a href="/logout">` (어디서도 쓰지 않는 조각) | `GliderWiki.logout()` |
| `LoginController` | GET `/logout`(세션만 무효화, remember-me 쿠키는 남김) | 삭제. 로그아웃은 Security 필터만 처리 |

## GET으로 상태를 바꾸던 곳 → POST
| 주소 | 컨트롤러 | 호출 |
|---|---|---|
| `/admin/group/adduser` | `GroupController.adduser` | `admin/group/groupMgr.jsp` `type:"POST"` |
| `/user/addfriend` | `MyInfoController.addFiend` | `decorators/default.jsp`, `user/myinfo/userConnection.jsp` |
| `/wiki/removeFile` | `WikiController.removeFile` | `wiki/form.jsp` |
| `/template/delete/{idx}` | `TemplateController.deleteTemplate` | `wiki/template/list.jsp` |
| `/wiki/replace/{idx}/{rev}/{bakRev}` | `EngineController.replace`(방식 제한 없음 → POST) | `revision/diffContent.jsp` `$.form.get` → `$.form.post` |

## R-015 회귀 수정 (검증 중 발견)
- `user/profile/profile.jsp`: 사진 업로드 뒤 미리보기 주소 `"/resource/temp/" + thumbPath + thumbName` → `"/resource/temp" + …`. `thumbPath`가 `/`로 시작해서 `//`가 생겼고, Security 5의 `StrictHttpFirewall`이 거부해 500(미리보기 깨짐)이었다. 같은 방식으로 주소를 만드는 다른 곳(공간 로고, 위키 이미지, 프로필 창)은 `/`를 붙이지 않아 문제없다.

## 문서·도구
- `01_planning/03_architecture/runtime-architecture.md`: "CSRF" 절 추가, Spring 5 메모의 방화벽 항목, 기존 AJAX 경로 설명
- `01_planning/05_api/api-conventions.md`: GET 외 요청의 토큰 헤더, 403 `CSRF_INVALID`
- `CLAUDE.md`: 꼭 지킬 것에 CSRF 규칙
- `02_plan/10_test/regression_verification.md`: F1(로그아웃 POST), F3(인맥 추가 POST), F15(CSRF) 추가, 자동화 수준
- `04_verify/10_test/README.md`: `tok`·`pc`(쿠키의 토큰을 헤더로 보내는 curl), 모든 POST 시나리오를 `pc`로, F15 시나리오, 브라우저 확인 절. 인스톨러 경로의 판정을 R-036 이후 동작(관리자 404, 비로그인 302)에 맞춤
- `99_toolchain/browser/`(새로 추가): `csrf-check.js`(Playwright 시나리오 join·main·rest), `run.sh`(Playwright 공식 이미지를 compose 네트워크에 붙여 실행), `README.md`

## 바꾸지 않은 것
- multipart 폼의 주소에 토큰을 붙이지 않는다. 업로드는 모두 XHR(jquery.form)이라 헤더로 간다.
- `sysinfo.jsp`의 죽은 폼(`patchDownloadForm`, 없는 `#frm`), 쓰지 않는 `admin/group/excelupload.jsp`(어느 컨트롤러도 반환하지 않음).
- 첨부 삭제·템플릿 삭제·리비전 되돌리기의 권한 검사 → R-043으로 등록.
