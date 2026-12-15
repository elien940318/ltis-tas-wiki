# 91. 서비스·데이터 계층 표준 구조: 남은 정리와 완료 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/91-layering-cleanup.md` |
| 구현 | `03_build/03_architecture/91-layering-cleanup.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-15 ~ 16 |

## 회귀 범위와 DB
- 회귀 범위는 계획대로다: B4, B1·B2, B3, F49 응답 비교, 앱 로그. 바뀐 것이 쓰지 않던 클래스·별칭 삭제와 주석이라 쓰기 경로의 동작은 바뀌지 않는다. 그래서 권한 행렬(F16)과 브라우저 단계는 돌리지 않았다. SQL 주석을 고친 두 문장(`insertSelectedWikiBak`·`delWeWikiTag`)은 `MybatisConfigTest`가 해석을 확인한다.
- 스키마 변경은 없다. DB는 90 끝에 백업(`backup-90.sql`)으로 되돌린 개발 DB 그대로이고, 쓰기 시험을 하지 않아 되돌릴 것이 없다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 189, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  24 passed (24)`·`Tests  167 passed (167)`, `BUILD SUCCESS`(`Total time:  03:13 min`). 189 = 90의 188 + `MybatisConfigTest` 1(`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 … in com.ltis.taswiki.MybatisConfigTest`) |
| `MybatisConfigTest` 효과 | `WeGroupUser` 별칭을 일부러 뺀 상태에서 `-Dtest=MybatisConfigTest` | ✅ `Tests run: 1, Failures: 0, Errors: 1` — `Could not resolve type alias 'weGroupUser'` (`WeWikiTagDEM.xml`). 앱 기동 실패와 같은 오류를 B4가 잡는다. 확인 뒤 별칭을 되살렸다 |
| B1·B2 | `docker compose restart app`(컨테이너 안 빌드, 화면 포함) | ✅ `Schema \`glider\` is up to date. No migration necessary.`, `Started TasWikiApplication in 18.312 seconds`, `/actuator/health` `{"status":"UP"}` |
| B3 | 지운 이름 참조(`src/main`·`src/test`·`frontend/src`·`converter/src`): 클래스 6개, 별칭 9개(대소문자 구분 없이 XML·자바) | ✅ 0줄(`WeGroupUser`는 엔티티 클래스 이름으로만 남음) |
| F49 | `snapshot.sh`(84건): 90 끝 스냅숏(백업 되돌린 DB) ↔ 91 코드 | ✅ `저장 84건`, `diff -ri` `SAME` |
| 앱 로그 | 91 코드로 띄운 뒤(기동 이후 F49까지) | ✅ `트랜잭션 누수`·`UnexpectedRollback`·`BeanCreation`·`NoSuchBeanDefinition`·`BindingException`·`Invalid bound`·`TypeException`·` ERROR ` 0건 |
| 작업 목록·코드 목록 | `build_index.py --check`, `build_codemap.py --check` | ✅ 커밋 전 통과(클래스 303, 설명 없음 0) |

## 겪은 문제
- **첫 B4**: 자바 188 통과, 화면 2건(`WikiPages.test.tsx` 수정, `AdminSystemPages.test.tsx` 메뉴 관리)이 시간 초과(`Test timed out in 5000ms`, `Unable to find role="heading"`)로 실패했다. 화면 코드는 바꾸지 않았다. 다른 작업 없이 다시 돌려 `Tests  167 passed (167)`, `BUILD SUCCESS`.
- **첫 기동(B2)**: 컨테이너가 멈췄다. `BeanCreationException … sqlSessionFactory` ← `Could not resolve type alias 'weGroupUser'`(`WeWikiTagDEM.xml`). 별칭은 대소문자를 가리지 않는데 쓰는 곳을 대소문자를 구분해 찾아 `WeGroupUser`를 지웠다 → 되살리고 `MybatisConfigTest`를 더했다(구현 기록). 이 실패 때 B4는 통과해 있었다(설정을 읽는 시험이 없었음).

## 배포
배포하지 않음(배포 환경 없음).
