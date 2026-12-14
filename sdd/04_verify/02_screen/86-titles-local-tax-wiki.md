# 86. 탭·로그인 상자·오류 화면 제목도 운영 서비스에 맞춤 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-089 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/86-titles-local-tax-wiki.md` |
| 구현 | `03_build/02_screen/86-titles-local-tax-wiki.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7, 시드가 아닌 쓰던 개발 DB). **배포하지 않음** |
| 날짜 | 2026-12-14 |

## 회귀 범위
- B4(자바·화면 전체), B2(화면 포함 다시 빌드·기동), F21 `wikilist/api.sh`, 오류 화면 curl.
- 제외: API·DB(바꾸지 않음).

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (Git Bash는 `MSYS_NO_PATHCONV=1`) | `Tests run: 179, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  165 passed (165)`, `BUILD SUCCESS` |
| B2 | `docker compose restart app` | `Started TasWikiApplication`, `/actuator/health` `{"status":"UP"}`, `curl /app/login` → `<title>Wiki - LTIS</title>` |
| 오류 화면 | 관리자로 로그인(검증 README의 `pc`) 뒤 `curl -H 'Accept: text/html' /no/such` | `404`, `<title>페이지를 찾을 수 없습니다 - 지방세Wiki</title>` |
| F21 | `bash sdd/99_toolchain/wikilist/api.sh` (1회째) | 탭 제목 두 줄 `!!`: 옛 주소 `/dashboard`·`/`의 응답이 48 뒤 이동(302)뿐이라 본문이 비어 있음. 기대값이 전의 "TAS Wiki"였어도 실패했을 줄. React 주소(`/app/dashboard`, `/app/login`)를 직접 받도록 고침 |
| F21 | 같은 명령 (고친 뒤) | `OK 대시보드 탭 제목(86: 운영 서비스와 같게)`, `OK 로그인 화면 탭 제목`. 전체 `OK` 70, `!!` 4(아래) |

- F21의 남은 `!!` 4건은 모두 태그다. "태그와 문서 수", "공백 있는 태그", "옛 리비전의 태그는 세지 않음" 3건은 쓰던 개발 DB에 태그가 많아 시험 태그(r034…)가 목록에 들지 못한 것이다(시드 DB 전제). "대시보드 태그 구름" 1건은 위와 같은 비어 있는 옛 주소 본문을 보는 줄로 이번 변경 전부터 실패한다. 이번 작업과 관계없어 고치지 않았다.
- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-089-AC1 | 통과 | F21 고친 뒤 탭 제목 2줄 `OK`, curl |
| R-089-AC2 | 통과 | `GuestPages.test.tsx` 로그인 사례(안내 제목) |
| R-089-AC3 | 통과 | `ErrorPageControllerTest` 404 HTML 사례, curl |
| R-089-AC4 | 통과 | B4, `--check` |

## 잔여 위험
- F21의 "대시보드 태그 구름" 줄은 48 뒤로 늘 실패한다(옛 주소 본문을 봄). 태그 구름은 React 대시보드가 그리므로 화면 테스트(`DashboardPage.test.tsx`)와 브라우저 `dashboard`가 대신 본다. 줄을 고치거나 지우는 일은 따로 정한다.
