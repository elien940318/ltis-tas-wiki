# 75. 로그인 화면의 개발용 시험 계정 목록 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-076 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-09) |
| 상태 | 완료 (2026-12-09) |
| 선행 작업 | `41-login-join-screens`(로그인 화면·`/api/account/home`), `73-recent-test-data`·`74-test-accounts`(시험 계정) |
| 작성일 | 2026-12-09 |
| 구현 기록 | `03_build/02_screen/75-dev-login-accounts.md` |
| 검증 기록 | `04_verify/02_screen/75-dev-login-accounts.md` |

## 사용자 요구 (2026-12-09)
- "메인화면에서 "함께 쓰고 나누는 사내 위키입니다. …" 라는 텍스트 아래에 기존 존재하던 계정과 신규로 생성한 계정정보 및 패스워드정보를 올려줘. 어차피 테스트용 계정이여서 상관없으니.."

## 결정(관례 기본값)
- 로그인 화면은 운영 이미지에도 들어간다. 비밀번호를 화면 소스에 넣지 않고, **개발 설정이 있을 때만 서버가 목록을 내려 준다.** 설정 `taswiki.dev-login-accounts`(환경 변수 `TASWIKI_DEV_LOGIN_ACCOUNTS`)가 JSON 파일을 가리키면 `GET /api/account/home`이 `devAccounts`를 더한다. 개발 compose만 지정하고(개발 계정 시드 `docker/flyway-dev`처럼), `prod` 프로필은 빈 값으로 덮어 환경 변수가 있어도 끈다.
- 목록 파일은 `docker/app/dev-login-accounts.json`(저장소, 이미 공개된 개발 비밀번호 `taswiki1234`만). 요청마다 읽어 계정을 늘려도 재시작이 필요 없다.
- 계정: 개발 시드 `admin`·`user`, 시험 데이터 `tester1`(73), `t01`~`t10`(74). 직접 가입한 계정은 넣지 않는다. t09는 임시 비밀번호라 비워 두고 다시 초기화해 받는다고 적는다(R-018: 임시 비밀번호를 저장소에 남기지 않는다).
- 행의 아이디를 누르면 로그인 칸에 아이디·비밀번호를 채운다. 값은 JSX 글자로만 넣는다(R-025).
- 새 비로그인 경로는 없다(기존 `GET /api/account/home` 응답에 필드만 더함, R-036 그대로).

## 회귀 범위 (`10_test/regression_verification.md`)
- B4(자바·화면 단위 테스트): `AccountService` 변경, 로그인 화면 변경.
- 직접 확인: 비로그인 `GET /api/account/home`의 `devAccounts`, 로그인 화면 표시·채우기(눈으로, 진단용).
- 제외: F 시나리오(로그인 처리·보안 설정은 바꾸지 않음).

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-076-AC1 | 개발 환경 로그인 화면 안내 문구 아래에 계정·비밀번호·권한 표가 보이고, 누르면 로그인 칸에 채운다 | 화면 테스트, 눈으로 |
| R-076-AC2 | 설정이 없으면(운영 `prod` 포함) 응답에 `devAccounts`가 없고 화면에 아무것도 없다 | 단위 테스트, 설정 |
| R-076-AC3 | 잘못된 파일·항목은 빈 목록·건너뜀(로그인 화면은 그대로) | `DevLoginAccountsTest` |
| R-076-AC4 | B4 실패 0, 기획 문서(설정·API·아키텍처·알려진 제약)·코드 목록 갱신 | B4, `--check` |

## 실행 체크리스트
- [x] 대장 등록
- [x] `DevLoginAccounts`·`AccountService`·설정(compose, `application.yml`)
- [x] 화면 `DevAccountsPanel`·CSS·테스트
- [x] B4·API·화면 확인
- [x] 기획 문서·기록·커밋·푸시
