# 52. 쓰지 않는 테이블 삭제 (11단계 일부) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-029 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/04_data/52-drop-unused-tables.md` |
| 구현 | `03_build/04_data/52-drop-unused-tables.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7, 운영 이미지 JRE 11). **배포하지 않음** |
| 날짜 | 2026-11-26 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B3·B4, S4, F18·F19, F20(빌드), F11·F12, F13, F36, 새 F37.
- 스키마 변경: V12(테이블 13개 삭제).
- 개발 환경 회귀는 `seed50.sql`에 V12를 적용한 `seed52.sql`에서 했다.
- 끝나고 사용자 DB를 시험 전 백업(`backup52pre.sql`, V11)으로 되돌린 뒤 앱을 다시 띄워 V12를 적용했다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 153, Failures: 0, Errors: 0, Skipped: 0`, 화면 `Test Files  17 passed (17)`·`Tests  95 passed (95)`, `BUILD SUCCESS` |
| B3 | 지운 코드 참조 | ✅ 컴파일 성공. `src/main`·`src/test`·`converter/src`에 `WeInstallUser`·`WeBbsAttachment`·`WeWikiViewer`·`WeWikiGraph`·`delWeWikiGraph`·`getWeWikiGraph`·`we_wiki_graph` 참조 0건 |
| F20(빌드) | `bash sdd/99_toolchain/converter/run.sh build` | ✅ `build exit=0` |
| S4·F37 | 개발 DB에서 `docker compose restart app` | ✅ `/actuator/health` 200, `Migrating schema \`glider\` to version "12 - drop unused tables"`. 테이블 44 → `31`. 지운 13개 조회 결과 `NULL`(없음). 남긴 것 `we_alarm_info,we_glider_backup,we_meta_info,we_user_alarm`, `we_meta_info` 8행 |
| F11·F12·F19 | `bash sdd/99_toolchain/permission/all.sh seed52.sql` | ✅ `OK` 290, `!!` 0. 마크다운 위키 수정·되돌리기 포함(`OK editor 기대 200 실제 200  리비전 되돌리기 API {"data":{"wikiIdx":24,"revision":4}}`) |
| F18·F21~F35 | 시드에서 브라우저 전 단계(51과 같은 순서) | ✅ 모두 FAIL 0, 17단계 모두 "403 또는 토큰 없음 0". `OK` 수는 51과 같다(markdown 15 포함). 콘솔 404는 51과 같은 세 건 |
| F36·F37(빈 DB) | `bash sdd/99_toolchain/prod/smoke.sh`(운영 이미지 다시 빌드) | ✅ `[prod] ltis-tas-wiki:0.1.0-SNAPSHOT-798f7c1-dirty 449MB`, `OK 기대 12 1 prodadmin 실제 12 1 prodadmin  Flyway 최신(V12), 회원은 초기 관리자 하나(개발 계정 시드 없음)`, `합계 OK 21, !! 0` |
| F13 | 시험 뒤 개발 앱 로그 | ✅ `트랜잭션 누수` 0. ERROR 7건은 51과 같이 권한 행렬이 일부러 보낸 요청이다 |
| 되돌리기 | `backup52pre.sql` 복원 → 앱 재기동 | ✅ `공간 3, 회원 3, V12, 테이블 31` |

### 고친 것
- 운영 확인 도구(`smoke.sh`)의 Flyway 기대 버전을 11에서 12로 바꿨다.

## 남은 위험
- 사내 원본 DB에 지운 테이블의 데이터(사이트 로그·메일 발송 내역 등)가 있으면 첫 기동 때 함께 사라진다(사용자 결정: 백업하지 않음).
- 알림 테이블 3개와 `WE_NOTI_CHECKED`, `WE_USER_AUTH` 컬럼은 남아 있다. MySQL 8 전환은 나중에 정한다(R-029 진행).
- 배포하지 않았다.
