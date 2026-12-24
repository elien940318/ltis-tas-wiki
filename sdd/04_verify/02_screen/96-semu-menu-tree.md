# 96. 메인 화면 "메뉴별 위키" 트리 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-096 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/96-semu-menu-tree.md` |
| 구현 | `03_build/02_screen/96-semu-menu-tree.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7.44, Playwright Chromium). **배포하지 않음** |
| 날짜 | 2026-12-24 |

## 회귀 범위와 DB
- 계획대로 B4, B1·B2, API(브라우저 단계 안에서), 브라우저 `semutree`. 스키마 변경은 없다(D2 해당 없음, 개발 시드만 바뀌어 반복 마이그레이션이 다시 실행됨).
- DB 순서: 개발 DB 백업(`backup-96.sql`, 저장소 밖, 예시 메뉴를 넣기 전) → 앱 재기동(새 코드, 개발 시드가 예시 메뉴 11개를 넣음) → 브라우저 `semutree`(두 번째 실행 결과를 쓴다. 첫 실행은 시나리오의 찾기 조건 실수로 1단계 실패) → 백업 복원 → 앱 재기동(개발 시드가 예시 메뉴를 다시 넣음).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 195, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  24 passed (24)`·`Tests  171 passed (171)`, `BUILD SUCCESS`(`Total time:  03:33 min`). 195 = 190 + `SemuMenuBIZTest` 5, 171 = 167 + 대시보드 메뉴별 위키 4. `LayeringRuleTest`(10)·`MybatisConfigTest`(1)가 새 매퍼·폴더를 검사해 통과 |
| 화면 타입 검사 | PC의 Node로 `npx tsc --noEmit` | ✅ 종료 코드 0 |
| B1·B2 | `docker compose restart app`(컨테이너 안 빌드, 화면 포함) | ✅ `Migrating schema \`glider\` with repeatable migration "dev seed"`, `Successfully applied 1 migration`, `Started TasWikiApplication in 22.383 seconds`, `/actuator/health` UP, 예시 메뉴 11행 |
| 브라우저 `semutree` | 개발 DB(백업 뒤), `bash sdd/99_toolchain/browser/run.sh semutree` | ✅ 7단계 `OK`·`FAIL` 0: 준비(회원 위키 W, 관리자 비공개 공간의 위키 Z) / 최근 생성된 공간 아래 상자·2단계까지 펼침·숨긴 메뉴 없음·노드 펼치기 / 선택 → 위키번호 저장(PUT 200, CSRF 헤더) → `(위키 W)` / 더블클릭 → `/app/wikis/W` 화면 / 상자 접기 → 새로고침해도 접힘 → 펼치기 / `회원 저장 403, 관리자 저장 200, 회원 목록 null, 관리자 목록 1488` / `없는 메뉴 404, 없는 위키 404, 글자 400, 지우기 200(뒤 null), 비로그인 401`. `합계 13, 403 또는 토큰 없음 1`(권한 시험에서 일부러 낸 403), `콘솔·페이지 오류 0`(일부러 낸 403·404·400은 단계 끝에서 뺀다) |
| 되돌리기 | `backup-96.sql` 복원 → 앱 재기동 | ✅ `repeatable migration "dev seed"`, `Started TasWikiApplication in 17.404 seconds`, UP, 회원 15·공간 11·위키 290, 예시 메뉴 11·연결 0, 오류 로그 0건 |
| 작업 목록·코드 목록 | `build_index.py --check`, `build_codemap.py --check` | ✅ 커밋 전 통과(클래스 311, 매퍼 48, 화면 61, 문제 0) |
