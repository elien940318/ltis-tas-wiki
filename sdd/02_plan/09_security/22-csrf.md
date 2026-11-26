# 22. CSRF 보호 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-026 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 4단계 마지막 작업(R-042 → R-015 → **R-026**). 다음은 5단계(Spring Boot 2.7.18) |
| 상태 | 완료 (2026-11-23) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/09_security/22-csrf.md` |
| 검증 기록 | `04_verify/09_security/22-csrf.md` |
| 이후 변경 | `24-spring-boot`(R-044 화면 오류 응답: POST 전용 주소의 GET이 404 대신 405·400), `34-wiki-list-screens`(`sysinfo.jsp` 삭제, 브라우저 도구 `main` 단계의 옛 템플릿 화면 시나리오를 지우고 `lists` 단계 추가), `45-admin-member-screens`(`/admin/group/adduser`·`/admin/user/approve`·`resetPassword` 삭제, React 화면의 API로), `47-legacy-wiki-removal`(옛 위키 저장·첨부·댓글 경로 삭제), `48-jsp-sitemesh-removal`(`wiki.js`의 CSRF 처리·`/user/addfriend` 삭제, 화면은 React 클라이언트) |

## 배경
Security 5.7은 CSRF 보호를 기본으로 켠다. R-015(4단계 플랫폼 교체)에서는 원인을 좁히려고 `<csrf disabled="true" />`로 꺼 두었다. 지금은 로그인한 사용자가 다른 사이트를 열기만 해도 그 사이트가 이 위키로 POST를 보내 글 저장·삭제·관리자 작업을 대신 실행할 수 있다.

## 조사 결과 (2026-11-23)
- **AJAX**: `$.ajax` 30곳, `$.post` 21곳, `$.get` 1곳(파일 28개), jquery.form `ajaxForm`·`ajaxSubmit` 11곳(주석 2곳 포함). 모든 레이아웃(default·guest 데코레이터, 관리자 헤더, 관리자 로그인)이 `resource/glider/common/wiki.js`를 불러오고, 여기의 `$.ajaxSetup`이 기본 방식을 POST로 둔다. 따라서 공통 처리 한 곳으로 모든 AJAX에 토큰을 넣을 수 있다. 호출마다 `beforeSend`를 따로 쓰는 곳(`wikiService.js` 4곳)이 있어 `ajaxSetup`의 `beforeSend`는 덮어써진다 → `$.ajaxPrefilter`를 쓴다.
- **폼**: `<form>`·`<form:form>` 태그 31개(`<form action="/">` 같은 껍데기와 GET 검색 폼 포함). Spring `form:form` 10곳은 Security가 등록하는 `RequestDataValueProcessor`가 숨은 토큰 필드를 자동으로 넣는다. 일반 `<form>`과 JS가 만드는 폼(`$.form.post`, 이미지 업로드 창)에는 토큰이 없다. 제출 방식이 `frm.submit()`(네이티브), `$(form).submit()`(jQuery), 버튼 클릭으로 섞여 있다.
- **업로드(multipart)**: 업로드는 모두 jquery.form(2.94)을 거친다. 파일 입력이 있고 브라우저가 `FormData`를 지원하면 XHR로 보내므로(`fileUploadXhr`) AJAX 공통 처리로 헤더가 붙는다. CSRF 필터는 서블릿의 multipart 해석보다 앞에 있어서 **multipart 본문의 `_csrf` 필드를 읽지 못한다** → 헤더로만 보낸다. 네이티브로 제출하는 multipart 폼은 없다(관리자 엑셀 업로드의 `frm.submit()`도 미리 건 `ajaxForm`이 가로챈다). `sysinfo.jsp`의 `patchDownloadForm`·`#frm`은 존재하지 않는 폼과 외부 주소를 가리키는 죽은 코드다.
- **로그아웃**: CSRF를 켜면 Security의 로그아웃 필터는 **POST `/logout`만** 처리한다. 지금은 링크(GET) 4곳(사용자 헤더, 첫 화면, 관리자 헤더, 탈퇴 후 자동 이동)이다. `LoginController`에 GET `/logout`(세션만 무효화)이 따로 있어서, 그대로 두면 GET 로그아웃이 remember-me 쿠키를 지우지 않은 채 계속 동작한다.
- **GET으로 상태를 바꾸는 주소**: CSRF 필터는 GET을 검사하지 않는다. 다음 5곳은 GET(또는 모든 방식)으로 데이터를 바꾼다. 이미지 태그 하나로 실행될 수 있다.

| 주소 | 하는 일 | 호출하는 곳 |
|---|---|---|
| `GET /admin/group/adduser` | 그룹에 회원 추가 | `admin/group/groupMgr.jsp` (`$.ajax` type GET) |
| `GET /user/addfriend` | 인맥 추가 | `decorators/default.jsp`, `user/myinfo/userConnection.jsp` |
| `GET /wiki/removeFile` | 첨부 파일 삭제 | `wiki/form.jsp` |
| `GET /template/delete/{idx}` | 템플릿 삭제 | `wiki/template/list.jsp` |
| `/wiki/replace/{idx}/{rev}/{bakRev}` (방식 제한 없음) | 예전 리비전으로 되돌리기(새 리비전 생성) | `revision/diffContent.jsp` (`$.form.get`) |

- **실패 응답**: CSRF 검사 실패는 `<access-denied-handler>`(`GliderwikiAccessDeniedHandler`)가 처리한다. `/api/**`는 403 JSON(`FORBIDDEN`), 그 밖의 POST는 레이아웃 없는 403 오류 페이지.

## 결정
- **토큰 저장소는 쿠키(`CookieCsrfTokenRepository`, JS에서 읽을 수 있게 `HttpOnly` 끔)**: 쿠키 `XSRF-TOKEN`, 헤더 `X-XSRF-TOKEN`, 파라미터 `_csrf`.
  - React 전환(7단계) 뒤에도 그대로 쓴다(axios 등이 기본으로 이 쿠키·헤더 이름을 쓴다). 로드맵의 "React 전환 후에는 쿠키 기반 토큰"을 지금 적용해서 7단계에서 서버 설정을 다시 바꾸지 않는다.
  - JS가 요청을 보내는 순간 쿠키를 읽으므로, 로그인 등으로 토큰이 바뀐 뒤에도 열려 있던 화면의 AJAX가 계속 동작한다.
  - 서버 세션에 묶이지 않아서 로그인 화면을 오래 열어 두어 세션이 만료돼도 로그인이 403이 되지 않는다.
  - XSS가 있으면 토큰을 읽을 수 있다는 점은 세션 저장소에 meta 태그를 쓰는 방식과 같다(XSS는 R-025에서 따로 막는다).
- **AJAX**: `wiki.js`에 `$.ajaxPrefilter`를 둔다. 같은 출처로 가는 GET·HEAD·OPTIONS·TRACE 외의 요청에 `X-XSRF-TOKEN` 헤더를 붙인다. jquery.form의 XHR 업로드도 여기를 거친다.
- **폼**: `wiki.js`가 POST 폼을 제출할 때 숨은 `_csrf` 필드를 넣는다(있으면 값을 바꾼다). 사용자가 제출하는 경우는 `submit` 이벤트(캡처 단계)에서, 스크립트가 `form.submit()`을 부르는 경우는 `HTMLFormElement.prototype.submit`을 감싸서 처리한다(jQuery의 `$(form).submit()`도 마지막에 이것을 부른다). 폼마다 토큰 필드를 넣지 않아도 되고, JS가 만드는 폼과 앞으로 추가할 폼도 그대로 동작한다. `form:form`은 서버도 필드를 넣으므로 이중 보호가 된다.
- **multipart 폼은 URL에 토큰을 붙이지 않는다**(로그·Referer로 새는 것을 피함). 업로드는 XHR 헤더로만 보낸다. 네이티브로 제출하는 multipart 폼을 만들지 않는다는 규칙을 문서에 적는다.
- **로그아웃은 POST**: `GliderWiki.logout(redirect)`가 POST 폼을 만들어 보낸다. 링크 4곳을 바꾸고, `LoginController`의 GET `/logout`은 지운다(GET `/logout`은 405).
- **GET으로 상태를 바꾸는 5곳은 POST로 바꾼다**(컨트롤러 매핑과 호출 JS를 함께).
- **API의 CSRF 실패는 오류 코드를 구분한다**: `/api/**`에서 CSRF 검사가 실패하면 403 `CSRF_INVALID`. 화면(React)이 토큰을 다시 받아 재시도할지 판단할 수 있게 한다.
- CSRF 필터의 기본 검사 대상(GET·HEAD·TRACE·OPTIONS 외 모든 방식)과 대상 경로(전체)는 바꾸지 않는다. 예외 경로를 두지 않는다(로그인·가입·아이디 찾기도 토큰 필요. 로그인 위조 방지).

## 범위
**포함**: `applicationContext-web-security.xml`(CSRF 켬, 쿠키 저장소), `GliderwikiAccessDeniedHandler`(API의 `CSRF_INVALID`), `wiki.js`(AJAX·폼 토큰, `GliderWiki.logout`), 로그아웃 링크 4곳과 `LoginController` GET `/logout`, GET 상태 변경 5곳(컨트롤러·JSP), 문서(아키텍처, API 규칙, `CLAUDE.md`, 회귀 기준·시나리오). (구현 중 추가) `profile.jsp` 미리보기 주소(R-015 회귀), 브라우저 확인 스크립트 `99_toolchain/browser/`

**제외**
- 첨부 삭제(`/wiki/removeFile`)·템플릿 삭제에 작성자 확인이 없는 문제 → 권한 문제라 별도 요구사항으로 등록만 한다(남은 위험)
- `sysinfo.jsp`가 환경 변수를 그대로 출력하는 문제(관리자 전용) → R-028(시크릿 분리)에서 다룬다(남은 위험)
- `sysinfo.jsp`의 죽은 폼 → 이 작업과 관계없어서 그대로 둔다
- SameSite 쿠키 속성, CORS → 같은 출처만 쓰므로 필요 없음. 5단계(Boot)에서 세션 쿠키 설정과 함께 다시 본다

## 완료 기준
- [x] CSRF가 켜져 있음: 토큰 없는 POST(로그인 폼, 일반 화면, `/api/**`)가 403(API는 `CSRF_INVALID` JSON), 잘못된 토큰도 403
- [x] 토큰을 붙인 같은 요청은 성공: 로그인, 위키 저장, API POST
- [x] 브라우저(headless Chromium)에서 폼 제출·AJAX·업로드가 토큰을 붙여 성공: 로그인, 위키 작성·수정·첨부 업로드·첨부 삭제, 댓글, 게시글, 공간 만들기, 인맥 추가, 프로필 수정, 관리자 회원 승인·그룹 회원 추가·접근 제어, 로그아웃
- [x] GET 상태 변경 5곳이 GET으로 실행되지 않음(화면 경로라 405 대신 기존 오류 처리의 404), POST로는 동작
- [x] 로그아웃은 POST만: 로그아웃 뒤 remember-me 쿠키도 지워짐, GET `/logout`은 404(매핑 없음)
- [x] B1·B2·B4(기준선 24건·실패 0 이상), 금지 참조(B3: `csrf disabled`, `type:"GET"`으로 부르는 5개 주소, `href="/logout"`)
- [x] 줄바꿈이 바뀐 파일 없음, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B3·B4 | 보안 설정·Java·JSP·JS 변경, 컨트롤러 메서드 삭제 |
| ✅ | S1·S2·S4 | 공통 JS(`wiki.js`)와 헤더(로그아웃 링크) |
| ✅ | F1 | 로그인·자동 로그인·로그아웃 방식 변경 |
| ✅ | F2 | 위키 작성·수정·첨부·되돌리기·템플릿 |
| ✅ | F3·F4 | 인맥 추가(POST로 변경), 공감·즐겨찾기·공간 가입(AJAX) |
| ✅ | F5 | 프로필 수정(업로드), 탈퇴 후 로그아웃 |
| ✅ | F6 | 업로드(jquery.form XHR) |
| ✅ | F7·F9 | 관리자 POST 화면, 회원 승인, 그룹 회원 추가 |
| ✅ | F11·F12 | API 오류 응답, 기본 거부 규칙과의 상호작용(비로그인 POST) |
| ⛔ | F8·F10·F13·F14·D | 초기 관리자·로그·트랜잭션·출력 이스케이프·스키마는 바뀌지 않음(F13의 실패 요청은 토큰을 붙여 B 단계에서 함께 확인) |

## 실행 체크리스트
- [x] 1. 조사(AJAX·폼·업로드·로그아웃·GET 상태 변경), 계획, 대장(R-026 진행)
- [x] 2. 서버: CSRF 켬(쿠키 저장소), `CSRF_INVALID`, GET 상태 변경 5곳 POST, GET `/logout` 삭제
- [x] 3. 화면: `wiki.js` 공통 처리, 로그아웃 링크, 5곳 호출 JS
- [x] 4. 검증: curl(토큰 없음·있음), headless Chrome 시나리오, 회귀
- [x] 5. sdd 기록, 대시보드, 커밋·푸시

## 현재 메모
- 2026-11-23: 토큰 저장소를 쿠키로 정했다(결정 참고). 7단계 React에서도 그대로 쓴다.
- 2026-11-23: POST만 받게 바꾼 화면 경로를 GET으로 부르면 405가 아니라 404다. 예외 처리기(`GliderwikiHandlerExceptionResolver`)가 405를 JSON으로 바꾸는 것은 `/api/**`뿐이고, `/wiki/removeFile`은 `/wiki/{번호}` GET 매핑과 겹쳐 숫자 변환 오류로 404가 된다. 어느 쪽이든 컨트롤러는 실행되지 않는다.
- 2026-11-23: 브라우저 검증 중 R-015 회귀를 발견해 함께 고쳤다. 프로필 사진을 올리면 미리보기 주소가 `/resource/temp//1/...`(경로 값이 `/`로 시작하는데 `/`를 한 번 더 붙임)라 Security 5의 `StrictHttpFirewall`이 500으로 거부했다(`profile.jsp`). 다른 화면은 `/`를 붙이지 않아 문제없다.
- 2026-11-23: 화면 JS 확인을 다시 할 수 있게 Playwright 스크립트를 `99_toolchain/browser/`에 두었다(범위 추가). 기존 curl 시나리오(`04_verify/10_test/README.md`)의 POST에 토큰을 붙이는 `pc`를 추가했다.

## 검증 방법
`04_verify/09_security/22-csrf.md`에 기록한다. 검증 명령은 `04_verify/10_test/README.md`.
