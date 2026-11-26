# 53. 원본 이름(GLiDER)을 metanet으로 바꾸기 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-032 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/53-metanet-naming.md` |
| 구현 | `03_build/03_architecture/53-metanet-naming.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7, 운영 이미지 JRE 11). **배포하지 않음** |
| 날짜 | 2026-11-26 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B3·B4, S4, F11·F12·F15·F16, F13, F20, F36, 새 F38.
- 스키마 변경: V13(기본 문구 데이터만).
- 개발 환경 회귀는 `seed52.sql`에 V13을 적용한 `seed53.sql`에서 했다.
- 끝나고 사용자 DB를 시험 전 백업(`backup53pre.sql`, V12)으로 되돌린 뒤 앱을 다시 띄워 V13을 적용했다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 153, Failures: 0, Errors: 0, Skipped: 0`(`MetanetExceptionTest`·`MetanetHandlerExceptionResolverTest` 실행 포함), 화면 `Test Files  17 passed (17)`·`Tests  95 passed (95)`, `BUILD SUCCESS` |
| B3·F38 | 남은 원본 이름 | ✅ `git grep "Gliderwiki\|gliderwiki\|GliderAuthorityType\|GLider" -- src ':!src/main/resources/db/migration'` 결과 0줄. 그대로 두기로 한 값(`'GLIDER'`·`WE_GLIDER_BACKUP`·`GliderToMarkdown`·DB 이름 `glider`·`license.txt`)은 그대로 |
| F20 | `bash sdd/99_toolchain/converter/run.sh build` | ✅ `build exit=0` |
| S4·F38 | 개발 DB에서 `docker compose restart app` | ✅ `/actuator/health` 200, `Migrating schema \`glider\` to version "13 - metanet default texts"`. 기본 공간 설명 `metanet 위키 기본 공간입니다. metanet 위키의 전체적인 사용방법과 …`, 기본 그룹 설명 `metanet 위키 기본 그룹(삭제불가)` |
| F11·F12·F16 | `bash sdd/99_toolchain/permission/all.sh seed53.sql` | ✅ `OK` 290, `!!` 0(이름을 바꾼 보안 클래스: 로그인·접근 거부·CSRF·권한 식 포함) |
| F15·F21~F35 | 시드에서 브라우저 전 단계(52와 같은 순서) | ✅ 모두 FAIL 0, 17단계 모두 "403 또는 토큰 없음 0". `OK` 수는 52와 같다. 콘솔 404는 52와 같은 세 건 |
| F36 | `bash sdd/99_toolchain/prod/smoke.sh`(운영 이미지 다시 빌드) | ✅ `[prod] ltis-tas-wiki:0.1.0-SNAPSHOT-c90119f-dirty 449MB`, `OK 기대 13 1 prodadmin 실제 13 1 prodadmin  Flyway 최신(V13), 회원은 초기 관리자 하나(개발 계정 시드 없음)`, `합계 OK 21, !! 0` |
| F13 | 시험 뒤 개발 앱 로그 | ✅ `트랜잭션 누수` 0. ERROR 7건은 52와 같이 권한 행렬이 일부러 보낸 요청이다(로거 이름이 `MetanetHandlerExceptionResolver`로 바뀜) |
| 되돌리기 | `backup53pre.sql` 복원 → 앱 재기동 | ✅ `공간 3, 회원 3, V13`, 기본 공간 설명 `metanet 위키 기본 공간입니다.` |

### 고친 것
- 운영 확인 도구(`smoke.sh`)의 Flyway 기대 버전을 12에서 13으로 바꿨다.

## 남은 위험
- 사내 원본 DB에서 기본 공간·그룹 설명을 이미 고쳐 두었다면 V13이 바꾸지 않는다(의도한 동작).
- 로그 수집에서 로거 이름(`…GliderwikiHandlerExceptionResolver` 등)으로 거르던 설정이 있다면 새 이름으로 바꿔야 한다(지금은 운영 환경 없음).
- 배포하지 않았다.
