# 75. 로그인 화면의 개발용 시험 계정 목록 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-076 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/75-dev-login-accounts.md` |
| 구현 | `03_build/02_screen/75-dev-login-accounts.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위
- B4(자바·화면 단위 테스트), 비로그인 API, 로그인 화면(눈으로). F 시나리오는 로그인 처리·보안 설정을 바꾸지 않아 제외.

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | `Tests run: 173, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  159 passed (159)`, `BUILD SUCCESS` |
| 기동 | `docker compose --profile app up -d app` | healthy, 로그 `로그인 화면에 개발용 시험 계정 목록을 보여 줍니다(taswiki.dev-login-accounts)…`, `Started TasWikiApplication` |
| API | 비로그인 `curl -s http://localhost:8080/api/account/home` | `devAccounts` 13건(t09만 비밀번호 빈 값), 통계 값 그대로 |
| 화면 | Playwright MCP로 `/app/login` 확인(진단용, 증거 아님) | 안내 문구 아래 점선 상자에 표, `t04.dev@taswiki.local`을 누르면 로그인 칸 채움 |
| 끔 | 단위 테스트(설정 없음·없는 파일·형식 오류), `application.yml` `prod`의 `dev-login-accounts: ""` | 응답·화면에 목록 없음(화면 테스트 "서버가 보내지 않으면 그리지 않는다") |

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-076-AC1 | 통과 | 화면 테스트(채우기), API 13건 |
| R-076-AC2 | 통과 | `DevLoginAccountsTest`·화면 테스트, `prod` 덮어쓰기 |
| R-076-AC3 | 통과 | `DevLoginAccountsTest` |
| R-076-AC4 | 통과 | B4, `build_index.py --check`·`build_codemap.py --check` 커밋 직전 `OK` |

## 남은 위험
- `prod` 프로필에서 꺼지는지는 설정 파일로만 확인했다(운영 이미지를 띄워 보지는 않음).
- 목록 파일은 손으로 맞춘다. 계정 비밀번호를 바꾸거나 계정을 늘리면 `docker/app/dev-login-accounts.json`도 고친다.
- 개발 환경에 접속할 수 있는 사람은 누구나 시험 계정 비밀번호를 본다(사용자 결정: 시험용 계정이라 괜찮음).

## 배포
- 배포 환경이 없어 배포하지 않음.
