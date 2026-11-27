# 41. 로그인·가입 화면 React 전환 (9단계 9-3, 3/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-041, R-034, R-036 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `40-my-info-screens`, `39-dashboard-screen`, `27-bcrypt-account`, `18-guest-read-block`, `29-react-foundation` |
| 계획 | `02_plan/02_screen/41-login-join-screens.md` |
| 검증 | `04_verify/02_screen/41-login-join-screens.md` |
| 날짜 | 2026-11-26 |
| 이후 변경 | `42-admin-content-screens`(관리자 로그인 화면을 일반 로그인으로 합치고 성공·로그아웃 이동 파라미터 삭제), `50-legacy-look-header`(로그인 화면을 옛 JSP 배치로, 링크 이름 "로그인이 안되나요?"·"계정이 없으신가요?"), `60-login-message-slot`(로그인 실패 안내를 늘 있는 고정 자리(두 줄)에) |

## 결과 요약
로그인 전 첫 화면과 가입을 React(`/app/login`, `/app/join`)로 옮겼다. `/`·`/index`는 로그인했으면 대시보드, 아니면 로그인 화면으로 이동하고, `/join`은 새 가입 화면으로 이동한다. 로그인은 서버 폼 처리(`POST /user/login`)를 그대로 써서 자동 로그인·저장된 요청·비밀번호 강제 변경 이동이 바뀌지 않는다. 사용자 결정대로 통계(방문·위키·태그 수)는 공개 API로 남기고, 화면 파일(`/app/assets/**`)은 모두 공개했다. 옮기면서 **로그인 실패 이동이 바깥 주소로 갈 수 있던 문제**와 **방문 수를 세지 않던 문제**를 고쳤다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `api/AccountApiController` | `GET /api/account/home`(통계), `POST /api/account/join`(가입), `POST /api/account/find-id`(응답을 `{maskedId}`로) |
| `web/login/account/AccountService`·`AccountDao`(새), `sql/Account.xml`(새), `mybatis-config.xml` | 가입: 아이디 규칙(`PasswordService`, 소문자), 이름·닉네임 1~30자, 비밀번호 6자, 아이디·닉네임 중복 409(탈퇴 회원의 아이디도 중복). 저장은 옛 `LoginService.registUser`(승인 전 `N`, BCrypt). 통계: 옛 `MainService`의 위키·태그 수와 방문(`VisitCounter`). 아이디 찾기: 맞지 않으면 같은 404 |
| `web/login/service/LoginService`·`LoginServiceImpl` | `findUserId`가 HTML 문장(`BaseObjectBean`) 대신 가린 아이디(없으면 null)를 돌려준다. 닉네임이 없을 때와 비밀번호가 틀릴 때를 구분하지 않는다 |
| `web/main/controller/MainController` | `/`·`/index` → `/app/login` 또는 `/app/dashboard`. 첫 화면 통계·목록 계산 삭제 |
| `web/main/service/MainService`·`dao/MainDao`·`sql/MainManage.xml` | 옛 첫 화면만 쓰던 `getHomeWikiList`·`getMyWikiCount`·`getMyPeopleCount`·`getToMePeopleCount`와 쿼리 삭제 |
| `web/login/controller/LoginController` | `/join` → `/app/join` 이동만. `/registUser`·`/checkUesrId`·`/checkUesrNick` 삭제 |
| `web/system/security/UserAuthenticationFailureHandler` | 실패 이동 주소(`spring-security-fail-redirect`·`forwardUrl`)는 이 앱 안의 경로(`/`로 시작, `//`·역슬래시·줄바꿈 없음)만. 아니면, 또는 `/app/login`이면 `/app/login?error=bad`(승인 대기 `DisabledException`이면 `error=disabled`). 전에는 값과 Referer를 검사하지 않았다 |
| `web/frontend/FrontendController` | `GET /app/login`·`/app/join`: 로그인했으면 `/app/dashboard`로 |
| `web/domain/VisitCounter` | 집계 파일이 없으면 오늘 0부터 세고 파일을 만든다(그 파일을 만들던 설치기를 R-023에서 지운 뒤로 방문을 세지 않았다) |
| `applicationContext-web-security.xml` | 허용 추가: `GET /api/account/home`, `POST /api/account/join`, `GET /app/login`, `GET /app/join`, `GET /app/assets/**`. 삭제: `/login`(처리하는 곳 없음), `/registUser`, `/checkUesrId`, `/checkUesrNick` |
| `decorators.xml` | 비로그인 레이아웃(`guest`) 데코레이터 삭제 |
| 삭제 | `views/index.jsp`, `user/login/join.jsp`·`Login.jsp`(쓰는 곳 없음), `decorators/guest.jsp`, `common/include/guest_header.jsp`·`guest_footer.jsp`, `resource/libs/plugin/jquery-search-user.js` |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/account.ts`(새) | 통계 조회, 가입, 아이디 찾기, 아이디 저장(브라우저 저장소, 못 쓰면 무시), 로그인 폼 보내기(`_csrf` 필드를 쿠키에서 채워 `form.submit()`) |
| `src/pages/GuestPages.tsx`(새) | 공통 레이아웃(`/api/me`) 없는 화면. 로그인: 아이디·비밀번호, 아이디 저장·자동 로그인(`_spring_security_remember_me`), 빈 칸 안내, `error=bad`·`disabled` 안내, 아이디 찾기 창, 가입 링크, 통계. 가입: 아이디·이름·닉네임·비밀번호·확인(불일치·6자 미만은 막음), 서버 오류 안내, 끝나면 승인 대기 안내 |
| `src/App.tsx` | 라우트 `login`·`join`을 공통 레이아웃 밖에 |
| `src/pages/GuestPages.test.tsx`(새) | 화면 테스트 5개: 로그인 폼 값(서버 폼 처리, `/api/me` 안 부름)·아이디 저장, 토큰 채우기, 저장한 아이디·실패 안내, 아이디 찾기, 가입(불일치·409·성공, CSRF 헤더) |

## C. 단위 테스트 (`src/test`)
- `web/login/account/AccountServiceTest`(6): 가입 저장 값(소문자·승인 전·BCrypt·앞뒤 공백), 값 검사 400, 아이디·닉네임 중복 409, 아이디 찾기 400·404·가린 아이디, 로그인 실패 이동(바깥 주소·`//`·역슬래시·줄바꿈·관리자 로그인 JSP의 `forwardUrl`), 첫 화면·옛 가입 주소 이동

## D. 도구·문서
- `99_toolchain/browser/csrf-check.js`: 로그인 함수를 React 로그인 화면으로(`fillLogin`·`loginButton`), 로그아웃 뒤 이동은 `/app/login`. `join` 단계를 새로(비로그인 첫 화면·통계·다른 화면 막힘, React 가입·409, 승인 대기·틀린 비밀번호 안내, 실패 이동에 바깥 주소, 아이디 찾기, 로그인한 채 `/app/login`). 옛 첫 화면(`/index`)을 jQuery 화면으로 쓰던 단계는 로그인한 React 화면에 `jquery-1.7.2.js`·`wiki.js`를 넣어서(`legacyJs`), JSP 하단 홍보 문구 확인은 main의 옛 편집기 화면으로, rest의 첫 화면 로그아웃 버튼은 `GliderWiki.logout()`으로. README
- `99_toolchain/permission/write.sh` 41 절(비로그인 경로 11개, 가입 API 200·409·400, 아이디 찾기 200·404, 실패 이동, 로그인한 채 `/app/login`, DB 확인), `lists.sh`(`/index` → 통계 API)
- `04_verify/10_test/README.md`: F9·F10·F17 curl을 새 가입 API로, B4 기준선. 40에서 놓친 이동 주소 2곳(`/user/profile`·`/user/password`)도 새 주소로
- `01_planning`: `runtime-architecture.md`(가입, 아이디 찾기, 비로그인 허용, 로그인 흐름, React 보안·화면 표, 강제 변경 이동 주소), `api-conventions.md`(새 API 2개, find-id 응답, 공개 API 목록), `regression_verification.md`(F27), 대장·로드맵, CLAUDE.md(보안 기본 거부의 비로그인 목록, React `/app` 허용 규칙, 기준선), `sdd/README.md`
- 앞 작업 `이후 변경`: 15(find-id 응답), 18(비로그인 허용 경로), 27(가입 API), 29(`/app` 비로그인 허용)

## 메모
- 관리자 로그인 화면(`/admin/wikiadminlogin`, JSP)과 관리자 첫 화면의 방문 수는 9-4에서 다룬다. 성공 이동 파라미터(`spring-security-redirect`, 관리자 로그인 JSP가 씀)는 Spring Security 처리 그대로다
- 방문 집계는 옛 방식(세션마다 한 번, 데이터 폴더의 파일)이고 동시 요청을 막지 않는다
