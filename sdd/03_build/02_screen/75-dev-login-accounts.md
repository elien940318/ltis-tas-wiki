# 75. 로그인 화면의 개발용 시험 계정 목록 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-076 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/75-dev-login-accounts.md` |
| 검증 기록 | `04_verify/02_screen/75-dev-login-accounts.md` |
| 작성일 | 2026-12-09 |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `src/main/java/.../web/login/account/DevLoginAccounts.java`(새) | 설정 `taswiki.dev-login-accounts`의 JSON 파일을 요청마다 읽어 `{userId, password, role}` 목록(최대 50). 설정이 없으면 꺼짐, 읽지 못하면 빈 목록과 WARN. 켜져 있으면 기동 때 WARN 한 줄 |
| `AccountService.homeStats` | 켜져 있을 때만 `devAccounts`를 더한다 |
| `application.yml` | 기본 `dev-login-accounts: ${TASWIKI_DEV_LOGIN_ACCOUNTS:}`, `prod` 프로필은 `""`로 덮음 |
| `docker-compose.yml` | 앱에 `TASWIKI_DEV_LOGIN_ACCOUNTS`(기본 `/src/docker/app/dev-login-accounts.json`, 빈 값으로 끔) |
| `docker/app/dev-login-accounts.json`(새) | 계정 13개: admin·user·tester1·t01~t10(t09 비밀번호는 비움). 이미지 빌드에 쓰이지 않는다(Dockerfile은 COPY하지 않음, 소스 마운트로 읽음) |
| `frontend/src/api/account.ts` | `HomeStats.devAccounts?`, `DevAccount` |
| `frontend/src/pages/GuestPages.tsx` | `DevAccountsPanel`: 안내 문구 아래 표(아이디 버튼·비밀번호·권한), 누르면 로그인 칸 채움. 목록이 없으면 그리지 않음 |
| `frontend/src/layout/legacy.css` | `.tw-dev-accounts`(점선 주황 상자, 아이디 한 줄) |
| 테스트 | `DevLoginAccountsTest`(새, 3건), `GuestPages.test.tsx` 2건 추가(없으면 안 그림, 글자로만 넣고 채우기) |
| 기획 문서 | 대장, `runtime-architecture.md`(비로그인 API), `api-conventions.md`, `configuration.md`, `local-dev-environment.md`, `known-issues.md`, `code-map.md` |

## 계획과 달라진 점
- 처음 화면에서 아이디가 중간에 줄바꿈되어 아이디 버튼을 한 줄(`nowrap`)로 바꿨다(권한 칸만 줄바꿈).

## 이후 변경 표시
- 앞 작업의 결과를 바꾸지 않는다(41의 통계 응답에 선택 필드만 더함).
