# 90. 서비스·데이터 계층 표준 구조: 서비스 계층(SVC·SVCImpl·BIZ) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-091 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/90-layering-service-svc-biz.md` |
| 구현 | `03_build/03_architecture/90-layering-service-svc-biz.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-15 |

## 회귀 범위와 DB
- 회귀 범위는 계획대로다: B1·B2·B3·B4, F49 응답 비교, F16 권한 행렬, 브라우저 전 단계, 앱 로그.
- 스키마 변경은 없다(Flyway 파일 그대로).
- 응답 비교(F49)는 지금 개발 DB에서 했다. 옛 코드가 떠 있을 때 두 번 저장해 서로 같은지 먼저 확인했다.
- 쓰기 시험의 DB 순서
  1. 시험 전에 개발 DB를 백업했다(`backup-90.sql`, 저장소 밖, 회원 15·공간 11·위키 290).
  2. 89에서 만든 시드 덤프(`seed-89.sql`, 회원 2·공간 1)로 권한 행렬과 브라우저 단계를 돌렸다. 스키마가 89와 같아 그대로 쓴다.
  3. 백업으로 되돌린 뒤 `wikimove`를 돌렸다(회원이 고칠 수 있는 다른 공간이 필요하다, 89와 같음).
  4. 다시 백업으로 되돌렸다.
- 리뷰: `sdd-reviewer`가 커밋 전 diff를 규칙별로 대조했다. 위반 0건이었다. 지적한 주의 사항 중 현재 구조를 가리키는 화면 주석 6곳(`frontend/src/api/*.ts`의 "서버 `XxxService`와 같다")과 B4 README의 테스트 목록을 고쳤다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함, `-v /src/frontend/node_modules`) | ✅ `Tests run: 188, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  24 passed (24)`·`Tests  167 passed (167)`, `BUILD SUCCESS`(`Total time:  03:34 min`). 188 = 89의 186 + `LayeringRuleTest` 2. 판정에 쓴 것은 네 번째 실행이다(아래 "겪은 문제") |
| B1·B2 | `docker compose restart app`(컨테이너 안 빌드, 화면 포함) | ✅ `Schema \`glider\` is up to date. No migration necessary.`, `Started TasWikiApplication in 26.949 seconds`, `/actuator/health` `{"status":"UP"}`. 빈 만들기·주입 오류 없음 |
| B3 | 옛 이름 참조(`src/main`·`src/test`·`frontend/src`·`converter/src`): 옛 서비스 28개 이름(`Impl` 포함), 옛 빈 이름(`"loginService"` 등), `getTransaction(` | ✅ 코드 참조 0줄, 빈 이름 0줄, `getTransaction(` 호출 0(남은 1줄은 `TransactionUtil` 설명 주석). 주석 33줄은 모두 이력("R-091 90에서 옛 `XxxService`의 이름을 바꿨다", "DWR … 대체" 등) |
| F49 | `snapshot.sh`(84건): 옛 코드 두 번 → 새 코드 | ✅ 옛 코드끼리 `diff -ri` `SAME`, 옛 코드 ↔ 새 코드 `SAME`. 맨 끝에 백업을 되돌린 DB ↔ 처음 저장도 `SAME` |
| F16 | 시드에서 `bash sdd/99_toolchain/permission/all.sh seed-89.sql` | ✅ `OK` 292, `!!` 0, 끝에 `DB를 백업으로 되돌림: 회원 2명, 공간 1개` |
| 브라우저 | 앞 6단계는 한 시드에서 잇달아, 나머지는 단계마다 새 시드에서(아래 표) | ✅ 18단계 모두 `FAIL` 0(`OK` 132) |
| 앱 로그 | 90 코드로 띄운 뒤 시험 전체(1,222줄) | ✅ `트랜잭션 누수`·`UnexpectedRollbackException`·`NoTransactionException`·`BeanCreationException`·`NoSuchBeanDefinition`·`UnsatisfiedDependency`·`BindingException`·`Invalid bound statement`·`MyBatisSystemException`·`BadSqlGrammar`·`read-only` 모두 0줄 |
| 되돌리기 | `backup-90.sql` 복원 → 앱 재기동 | ✅ 회원 15·공간 11·위키 290(시험 전과 같음), `Started TasWikiApplication`, 응답 비교 `SAME` |

### 브라우저 단계
| 단계 | 실행 | `OK`·`FAIL` | 요약 줄 |
|---|---|---|---|
| join | 시드에서 잇달아 | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| main | 위에 이어서 | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| rest | 위에 이어서(`WIKI=1 NEWUSER=3`) | 6·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| account | 위에 이어서(`NEWUSER=3`) | 5·0 | `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| react | 위에 이어서 | 7·0 | `합계 5, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| markdown | 위에 이어서 | 15·0 | `합계 33, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| lists | 새 시드 | 8·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| spaces | 새 시드 | 10·0 | `합계 19, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| spacemanage | 새 시드 | 7·0 | `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| board | 새 시드 | 8·0 | `합계 13, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| dashboard | 새 시드 | 7·0 | `합계 16, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| admin | 새 시드 | 8·0 | `합계 11, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| wikidelete | 새 시드 | 5·0 | `합계 8, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| members | 새 시드 | 6·0 | `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| system | 새 시드 | 5·0 | `합계 6, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| myinfo | 새 시드 | 6·0 | `합계 11, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| groupaccess | 새 시드 | 5·0 | `합계 13, 403 또는 토큰 없음 2`(일부러 낸 403), `콘솔·페이지 오류 0` |
| wikimove | 개발 DB(백업 복원 뒤) | 8·0 | `합계 29, 403 또는 토큰 없음 4`(일부러 낸 403), `콘솔·페이지 오류 0` |

- 이 작업이 바꾼 쓰기 경로가 위 단계에 들어 있다: 가입(`join`, `registUser` 선언 방식), 탈퇴(`myinfo`, `updateAwayUser`), 위키 삭제(`wikidelete`, `entityDeleteWiki`), 로그인(모든 단계, `LoginSVC`).
- 확인하지 않은 것: `entityDeleteWiki`가 DB 오류로 실패할 때 롤백하는 경로(`setRollbackOnly`)는 오류를 일부러 낼 방법이 없어 시험하지 않았다(옛 프로그램 방식 롤백도 시험이 없었다).

## 겪은 문제
- **B4 첫 실행**: `AdminMemberBIZTest` 5건이 `IllegalArgumentException: … LoginBIZ is not an interface`로 실패했다. 가짜를 `Proxy`로 만들었는데 `LoginBIZ`가 클래스가 되었다 → 익명 하위 클래스로 바꿨다(구현 기록).
- **B4 둘째·셋째 실행**: 자바는 통과했다. 화면 테스트 `WikiPages.test.tsx`의 "이동(65)"·"임시 저장(64)"이 `Test timed out in 5000ms`로 실패했다(둘째 2건, 셋째 1건, 5,101~5,554ms). 89에서는 같은 테스트가 2.3~2.5초였다. 이 작업은 화면 코드를 바꾸지 않았다(주석 6줄만). 둘째 실행은 리뷰 에이전트와 동시에 돌았고 전체 시간도 길어(80.69s) PC 부하로 본다. 넷째 실행(위 표)에서 167건 모두 통과했다(`Duration  68.91s`, 89는 57.55s).
- **첫 `wikimove`**: `OK` 0·`FAIL` 8, `합계 0`. 백업 되돌리기 스크립트가 앱을 재기동한 뒤 4분 반만 기다려, 컨테이너 안 빌드가 끝나기 전에 시험이 돌았다 → `/actuator/health` UP을 확인한 뒤 다시 돌려 통과했다(위 표).

## 배포
배포하지 않음(배포 환경 없음).
