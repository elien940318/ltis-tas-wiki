# 93. 남은 빈 이름 주입을 `@Autowired`로 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-093 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/93-autowired-cleanup.md` |
| 구현 | `03_build/03_architecture/93-autowired-cleanup.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-24 |

## 회귀 범위와 DB
- 계획대로 B4, B1·B2, B3, F49 응답 비교, 앱 로그. 주입되는 빈이 같아 쓰기 경로(권한 행렬·브라우저)는 돌리지 않았다.
- 스키마·데이터 변경은 없다. 개발 DB(회원 15·공간 11·위키 290)를 그대로 썼다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 190, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  24 passed (24)`·`Tests  167 passed (167)`, `BUILD SUCCESS`(`Total time:  03:17 min`) |
| B1·B2 | `docker compose restart app`(컨테이너 안 빌드, 화면 포함) | ✅ `Schema \`glider\` is up to date. No migration necessary.`, `Started TasWikiApplication in 16.849 seconds`, `/actuator/health` `{"status":"UP"}` |
| B3 | `git grep '@Resource(name' -- src/main src/test converter/src` | ✅ 0줄 |
| F49 | `snapshot.sh`(84건): 92 코드(바꾸기 전) → 93 코드 | ✅ `저장 84건`, `diff -rq` 차이 없음(`SAME`) |
| 앱 로그 | 93 코드로 띄운 뒤 | ✅ `BeanCreation`·`NoSuchBeanDefinition`·`NoUniqueBeanDefinition`·`UnsatisfiedDependency`·`트랜잭션 누수`·` ERROR ` 0건 |
| 작업 목록·코드 목록 | `build_index.py --check`, `build_codemap.py --check` | ✅ 커밋 전 통과 |
