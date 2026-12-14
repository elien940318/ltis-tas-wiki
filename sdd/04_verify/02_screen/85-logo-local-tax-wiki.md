# 85. 왼쪽 위 로고 글자를 "지방세Wiki"로 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-088 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/85-logo-local-tax-wiki.md` |
| 구현 | `03_build/02_screen/85-logo-local-tax-wiki.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7, 시드가 아닌 쓰던 개발 DB). **배포하지 않음** |
| 날짜 | 2026-12-14 |

## 회귀 범위
- B4(화면 테스트 전체, 자바는 기준선대로 함께), B2(화면 포함 다시 빌드·기동), 브라우저 `dashboard`·`join`.
- 제외: 서버·API·DB(바꾸지 않음).

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (Git Bash는 `MSYS_NO_PATHCONV=1`) | 최종: `Tests run: 179, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  165 passed (165)`, `BUILD SUCCESS`. 아래 잔여 위험 참고 |
| B2 | `docker compose --profile app up -d` | `Started TasWikiApplication`, `/actuator/health` `{"status":"UP"}`. 앱이 내려 주는 화면 묶음(`/app/assets/index-*.js`)에 "지방세Wiki" 2곳 |
| 브라우저 `dashboard` | `bash sdd/99_toolchain/browser/run.sh dashboard` (1회째, 스크립트 수정 전) | `OK   회원: 공지 글 → React 게시판 보기, 헤더 로고 → 대시보드`, `합계 16, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. 다른 단계 OK 5, `FAIL 회원: 최근 위키 더 보기(GET page=2) → 접기 :: … strict mode violation: … getByRole('button', { name: '접기' }) resolved to 2 elements` |
| 브라우저 `dashboard` | 같은 명령 (2회째, `exact: true` 수정 뒤) | `OK   회원: 최근 위키 더 보기(GET page=2) → 접기`. 같은 DB에서 두 번째로 돌려 이름이 겹친 데이터 때문에 `FAIL … 비공개 공간을 만들지 못함`, `FAIL … 'r039 공지' resolved to 2 elements` 2건(로고 단계 포함). `합계 15, 403 또는 토큰 없음 0` |
| 브라우저 `join` | `bash sdd/99_toolchain/browser/run.sh join` | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 1`(`404 POST /api/account/find-id`). 시나리오가 시드 DB의 닉네임 "사용자"로 아이디를 찾는데 쓰던 개발 DB에서는 `user@taswiki.local`의 닉네임이 "튼튼이"라 없음(로고와 무관). 이 시나리오는 로고를 보지 않음 |

- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-088-AC1 | 통과 | `AdminSystemPages.test.tsx` 헤더 사례(링크 "지방세Wiki" → `/dashboard`), 브라우저 `dashboard` 1회째 로고 단계 `OK` |
| R-088-AC2 | 통과 | `GuestPages.test.tsx` 로그인 사례(링크 "지방세Wiki" → `/`), 화면 묶음 |
| R-088-AC3 | 통과 | B4 최종, `--check` |

## 잔여 위험
- B4를 세 번 돌렸다. 1회째 통과, 2회째(로그인 화면 테스트 한 줄을 넣은 뒤, 앱 컨테이너가 떠 있고 브라우저 시나리오를 돌린 직후)는 이번 작업이 건드리지 않은 화면 테스트 2건 실패(`AdminSystemPages.test.tsx` 메뉴 관리, `SpaceManagePages.test.tsx` 만들기), 코드를 바꾸지 않은 3회째는 전부 통과했다. 부하에 따른 일시 실패로 보이지만 실패 메시지를 남기지 못해 원인은 확인하지 못했다. 다시 나오면 메시지를 남겨 따로 본다.
- 브라우저 `dashboard`·`join`은 시드 DB를 전제로 한다. 쓰던 개발 DB나 같은 DB에서 다시 돌리면 이름이 겹친 데이터로 로고와 무관한 단계가 실패한다.
