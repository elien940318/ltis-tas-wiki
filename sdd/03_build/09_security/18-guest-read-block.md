# 18. 비로그인 조회 차단 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-041 |
| 이후 변경 | `20-remove-remote-patch`(`/service/*` 삭제), `41-login-join-screens`(비로그인 허용 경로: 첫 화면·가입을 React `/app/login`·`/app/join`과 `/api/account/*`로, `/registUser`·`/checkUesrId`·`/checkUesrNick`·`/login` 규칙 삭제) |
| 계획 | `02_plan/09_security/18-guest-read-block.md` |
| 검증 | `04_verify/09_security/18-guest-read-block.md` |
| 구현일 | 2026-11-23 |

## 보안 설정 (`applicationContext-web-security.xml`)
| 구분 | 지금 규칙 |
|---|---|
| 보안 필터 밖 | `/resource/glider/**`, `/resource/libs/**`만 (전에는 `/resource/**` 전체와 `/wiki/htmlDownload`, `/wiki/getHtmlFile`) |
| 등급 9 | `/resource/data/**`(새 규칙), `/api/admin/**`, `/admin/**`, `/sysinfo`, `/list`, `/service/**`(업체용 4개 제외) |
| 비로그인 허용 | `POST /api/account/find-id`, `GET /admin/wikiadminlogin`, `/service/*` 4개, `/`, `GET /index`, `/login`, `GET /join`, `POST /registUser`, `POST /checkUesrId`, `POST /checkUesrNick`, `/favicon.ico` |
| 등급 3 | `GET /space/form`, `GET /space/createSpaceCheck`, `GET /space/*/form` |
| 나머지 | `/**` 로그인 필요. 메인·검색·문법 도움말·공간·게시판·위키·레이아웃 조각(`/menu/**`, `/user/viewProfile`, `/api/authority/wiki`)·업로드 파일·HTML 내보내기가 여기에 속한다 |

지운 규칙: 비로그인 읽기 허용 25개(메인·검색 5, 레이아웃 조각 3, 공간·게시판 7, 위키 10), 로그인만 요구하던 개별 규칙 9개(`/**`와 같음).

## 로그인 후 이동
- `applicationContext-common-security.xml`: 성공 처리기(`UserAuthenticationSuccessHandler`, `SavedRequestAwareAuthenticationSuccessHandler` 상속)에 `defaultTargetUrl=/dashboard`.
- `index.jsp`, `user/login/Login.jsp`(쓰이지 않는 화면): 숨은 값 `spring-security-redirect=/dashboard` 삭제. 이 값이 있으면 저장된 요청이 무시된다. 로그인 실패 이동(`spring-security-fail-redirect`)은 그대로.
- 관리자 로그인 화면(`adminLogin.jsp`)은 `spring-security-redirect=/admin/index`를 그대로 둔다.

## 첫 화면
- `MainController.home`: 비로그인(`loginUser.isGuest()`)이면 베스트·최신 위키 목록을 조회하지 않는다(`null`).
- `index.jsp`: 비로그인이면 두 목록 자리에 "로그인하면 볼 수 있습니다.", 본문의 "둘러보기" 버튼은 로그인한 사용자에게만.
- `guest_header.jsp`: 헤더의 "둘러보기" 링크도 로그인한 사용자에게만.

## HTML 내보내기 파일 이름
- `WikiController.getHtmlFile`: `file_name`이 `[0-9]+\.html`(`htmlDownload`가 만드는 이름)이 아니면 `FilePermitMsgException`(오류 화면). 전에는 값을 그대로 경로에 붙였다.

## 문서
`runtime-architecture.md`(접근 제어 절), `CLAUDE.md`(꼭 지킬 것: 비로그인 허용 범위, 업로드 파일을 필터 밖으로 열지 않음), 회귀 기준 F12, 검증 시나리오 F12
