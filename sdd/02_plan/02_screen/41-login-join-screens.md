# 41. 로그인·가입 화면 React 전환 (9단계 9-3, 3/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-041, R-034, R-036 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-3 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `40-my-info-screens`, `39-dashboard-screen`, `27-bcrypt-account`(아이디 규칙·승인 대기), `18-guest-read-block`(비로그인 허용 경로), `29-react-foundation`(`/app` 구성) |
| 작성일 | 2026-11-26 |
| 이후 변경 | `42-admin-content-screens`(관리자 로그인 화면을 일반 로그인으로 합치고 성공·로그아웃 이동 파라미터 삭제), `50-legacy-look-header`(로그인 화면을 옛 JSP 배치로, 링크 이름 "로그인이 안되나요?"·"계정이 없으신가요?"), `60-login-message-slot`(로그인 실패 안내를 늘 있는 고정 자리(두 줄)에) |
| 구현 기록 | `03_build/02_screen/41-login-join-screens.md` |
| 검증 기록 | `04_verify/02_screen/41-login-join-screens.md` |

## 사용자 결정 (2026-11-26, 41 시작 때)
- 로그인 전 첫 화면: **통계(방문·위키·태그 수)도 그대로** 둔다(비로그인 공개 API 하나). 로그인한 사람이 `/`를 열면 대시보드로
- 화면 파일 공개 범위: **화면 자산 전체 공개**(`/app/assets/**`, `/app/login`, `/app/join`). 화면 파일에는 데이터·비밀 값이 없고 API는 그대로 로그인이 필요하다. CLAUDE.md의 "`/app` 허용을 따로 넣지 않는다" 규칙을 이 범위로 고친다
- 가입: **새 API로 바꾸고 옛 주소를 지운다**(`/registUser`·`/checkUesrId`·`/checkUesrNick` 삭제, `/join`은 새 화면으로 이동)

## 조사 결과 (옛 동작)
- 첫 화면(`/`, `/index`, `index.jsp`, 비로그인 레이아웃 `guest.jsp`)은 로그인 폼(`POST /user/login`, 아이디 저장 쿠키·자동 로그인), "로그인이 안되나요?"(아이디 찾기 `jquery-search-user.js` → `POST /api/account/find-id`), 가입 링크, 통계(방문 `VisitCounter`·위키 수·태그 수). 로그인하면 같은 화면에 회원 요약·베스트/최신 위키(대시보드와 겹침)
- 로그인 실패는 `UserAuthenticationFailureHandler`가 폼의 `spring-security-fail-redirect`(없으면 Referer)로 보낸다. **이 값을 검사하지 않아 바깥 주소로 보낼 수 있다(열린 이동)**. 승인 대기(`DisabledException`) 안내는 JSP가 세션의 예외를 읽어 고른다
- 가입(`join.jsp`)은 아이디·닉네임 중복을 화면에서만 묻고(`/checkUesrId`·`/checkUesrNick`), 저장(`/registUser`)은 **이름·닉네임 길이와 닉네임 중복을 검사하지 않는다**
- 아이디 찾기 응답은 HTML 문장(`rtnMsg`)이고, 비밀번호가 틀린 경우와 닉네임이 없는 경우를 다른 문장으로 알려 준다(닉네임이 있는지 드러남)
- `Login.jsp`는 쓰는 곳이 없다. 관리자 로그인(`/admin/wikiadminlogin`)은 9-4에서 다룬다

## 범위
### A. API (`/api/account/**`, 비로그인)
- `GET /api/account/home` → `{totalVisits, todayVisits, wikiCount, tagCount}`(옛 첫 화면과 같은 값, 방문은 옛 `VisitCounter`로 센다)
- `POST /api/account/join` `{userId, name, nick, password}` → 201. 아이디(`PasswordService` 규칙, 소문자), 비밀번호(6자 이상), 이름·닉네임 1~30자, 아이디·닉네임이 겹치면 409. 저장은 옛 `LoginService.registUser`(승인 대기 `N`)
- `POST /api/account/find-id` 응답을 `{maskedId}`로(HTML 문장 대신). 닉네임이 없거나 비밀번호가 틀리면 같은 404 문장
### B. 서버
- `MainController`: `/`·`/index`는 로그인했으면 `/app/dashboard`, 아니면 `/app/login`으로 이동. 첫 화면만 쓰던 `MainService`·`MainDao`·`MainManage.xml` 메서드 삭제(위키·태그 수와 방문은 남김)
- `LoginController`: `/join` → `/app/join` 이동만 남기고 나머지 삭제
- 로그인 실패 처리기: 이동 주소는 이 앱 안의 경로(`/`로 시작, `//`·`\` 아님)만, 아니면 `/app/login?error=bad`. `/app/login`으로 돌아가면 이유(`error=disabled`·`bad`)를 붙인다
- `FrontendController`: 로그인한 사람이 `/app/login`·`/app/join`을 열면 대시보드로
- 보안 규칙(`/**`·`/api/**` 위): `GET /api/account/home`, `POST /api/account/join`, `GET /app/login`, `GET /app/join`, `GET /app/assets/**` 허용. `/login`(처리하는 곳 없음)·`/registUser`·`/checkUesrId`·`/checkUesrNick` 규칙 삭제
- 삭제: `index.jsp`, `user/login/join.jsp`·`Login.jsp`, `decorators/guest.jsp`·`guest_header.jsp`·`guest_footer.jsp`(SiteMesh `guest` 데코레이터), `jquery-search-user.js`
### C. React 화면
- 레이아웃 없는 비로그인 화면 `/app/login`(아이디 저장(브라우저 저장소)·자동 로그인, 실패·승인 대기 안내, 아이디 찾기 창, 통계, 가입 링크)과 `/app/join`(확인 칸, 409·400 안내, 끝나면 승인 대기 안내). 로그인은 서버 폼 처리(`POST /user/login`)에 화면이 만든 폼으로 보낸다(CSRF `_csrf` 필드, 자동 로그인·저장된 요청이 그대로 동작)
- 화면 테스트: 로그인 폼 값·오류 안내·아이디 찾기, 가입 확인 칸·409·성공
### D. 도구·문서
- `99_toolchain/browser`: 로그인 함수와 `join` 단계를 React 화면으로. `/index`(JSP)를 jQuery 화면으로 쓰던 단계는 다른 JSP 화면으로
- `99_toolchain/permission`: 가입·첫 화면 관련 행을 새 API로, 비로그인 허용 경로 확인(새 공개 API·화면, 다른 `/app`·`/api`는 401·로그인 이동)
- `01_planning`: `runtime-architecture.md`(비로그인 경로, 로그인 흐름), `api-conventions.md`, 회귀(F 항목), CLAUDE.md 보안 규칙, 대장·로드맵. 앞 작업 `이후 변경`(18, 29, 27 등)

## 완료 기준
- 비로그인으로 `/` → `/app/login`, 로그인 → 대시보드, 승인 대기·틀린 비밀번호 안내, 자동 로그인, 저장된 요청 이동, 비밀번호 강제 변경 이동이 동작
- 가입은 서버가 길이·중복을 검사한다(409·400). 옛 가입 주소는 없다(`/join`은 이동)
- 비로그인이 열 수 있는 것은 위 목록뿐(다른 `/app/**` 화면·`/api/**`는 로그인 필요). 실패 이동이 바깥 주소로 가지 않는다
- B4 실패 0(기준선 + 새 테스트), 권한 행렬 `!!` 0, 브라우저 전 단계 FAIL 0

## 회귀 범위
B1·B2·B3·B4, S1·S3·S4, F5(가입·승인), F11·F12·F16(권한·비로그인), F15·F17(로그인·계정 흐름), F18·F21~F26(React 화면, 로그인 함수가 바뀌므로 전 단계). 배포하지 않음

## 실행 체크리스트
- [x] A·B 서버
- [x] C 화면
- [x] D 도구
- [x] 리뷰·검증
- [x] 기록·커밋·푸시

## 메모
- 검증에서 방문 집계가 집계 파일이 없으면 세지 않던 옛 버그를 찾아 고쳤다(구현·검증 기록)
- 브라우저 도구는 옛 첫 화면(JSP) 대신 로그인한 React 화면에 옛 스크립트를 넣어 옛 화면 AJAX를 보낸다
- 관리자 로그인 화면(JSP)과 관리자 첫 화면의 방문 수는 9-4에서 다룬다
