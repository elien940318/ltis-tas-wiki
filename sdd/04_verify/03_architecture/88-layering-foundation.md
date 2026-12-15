# 88. 서비스·데이터 계층 표준 구조: 규칙·기반·대시보드 시범 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/88-layering-foundation.md` |
| 구현 | `03_build/03_architecture/88-layering-foundation.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-15 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다: B1·B2·B3·B4, F25(브라우저 `dashboard`), 새 F49(응답 비교).
- 스키마 변경 없음(Flyway 파일 그대로).
- 응답 비교는 지금 개발 DB(정리된 시험 데이터)에서 했다. 옛 코드가 떠 있을 때 두 번 저장해 같은지 먼저 봤다.
- 브라우저 단계는 시험 전 백업(`backup-88.sql`, 저장소 밖) → DB를 비우고 앱 재기동(Flyway가 시드 DB를 만듦: 회원 2·공간 1·위키 0) → 실행 → 백업으로 되돌림 순서로 했다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 185, Failures: 0, Errors: 0, Skipped: 0`(`LayeringRuleTest` 6, `DashboardBIZTest` 5 포함), 화면 `Test Files  24 passed (24)`·`Tests  167 passed (167)`, `BUILD SUCCESS` (3분 38초) |
| B1 | 컨테이너 `mvn -q -DskipTests package` | ✅ `mvn exit=0`(`-v /src/frontend/node_modules`, 화면 빌드 포함) |
| B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 23.48 seconds`, 기동 중 `ERROR` 없음(매퍼 스캔 포함), `/actuator/health` `{"status":"UP"}`, `/` 302(비로그인 → 로그인 화면, R-041 뒤 정상) |
| B3 | 옛 이름 참조(`src/main`·`src/test`·`frontend/src`·`converter`) | ✅ `DashboardService\|DashboardDao\|dashboardService\|dashboardDao\|"Dashboard\.\|sql/Dashboard\.xml` 결과 0줄 |
| F49 | `snapshot.sh`: 옛 코드 두 번 → 새 코드 | ✅ 옛 코드끼리 `SAME`(응답이 안정적), 옛 코드 ↔ 새 코드 `SAME`(대시보드 조회 16건: 관리자·회원의 수·랭킹·목록 5구간·쪽 넘김·모르는 구간 400) |
| F25 | 시드 DB에서 `bash sdd/99_toolchain/browser/run.sh dashboard` | ✅ `OK` 7, `FAIL` 0, `합계 16, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| 되돌리기 | `backup-88.sql` 복원 → 앱 재기동 | ✅ `Schema \`glider\` is up to date`, 회원 15·공간 11·위키 290(시험 전과 같음), 되돌린 DB의 `snapshot.sh` ↔ 처음 저장 `SAME` |

### 참고: 시드가 아닌 DB의 브라우저 결과
지금 개발 DB(정리된 시험 데이터)에서 먼저 돌린 `dashboard` 단계는 `OK` 4·`FAIL` 3이었다. 실패는 모두 이전 시험이 남긴 같은 이름의 데이터 때문이다.
- 비공개 공간 만들기 `409 POST /api/spaces`(같은 이름이 이미 있음)
- `r039 공지` 링크가 둘이라 Playwright strict mode 위반

대시보드 조회를 확인하는 단계(비공개 공간 숨김·더 보기·즐겨찾기·인맥 추가)는 그때도 OK였다. README대로 시드 DB에서 다시 돌린 결과를 판정으로 쓴다. 그 실행이 만든 데이터는 백업 복원으로 지웠다.

## 판정
통과. 대시보드가 표준 계층(SVC·SVCImpl → BIZ → DQM → XML)으로 돌고, 응답·화면 동작은 바꾸기 전과 같다. 배포하지 않음.
