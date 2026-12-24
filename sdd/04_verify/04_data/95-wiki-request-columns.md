# 95. `WE_WIKI`에 사내 DB의 추가 컬럼 9개 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-095 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/04_data/95-wiki-request-columns.md` |
| 구현 | `03_build/04_data/95-wiki-request-columns.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7.44). **배포하지 않음** |
| 날짜 | 2026-12-24 |

## 회귀 범위와 DB
- 계획대로 D2(기존 DB 재기동, 빈 DB 기동), F49 응답 비교, 위키 쓰기 경로(브라우저 `markdown`·`wikidelete`·`wikimove`). 앱 코드가 바뀌지 않아 B4는 하지 않았다.
- DB 순서: V15 상태에서 응답 저장 → 앱 재기동(V16 적용) → 응답 저장·비교 → 개발 DB 백업(`backup-95.sql`, 저장소 밖, V16 적용 뒤) → 브라우저 3단계 → 백업 복원 → 빈 DB 기동 → 개발 앱 재기동.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| SQL 문법 | 임시 DB `tmp_v16`에 `CREATE TABLE … LIKE glider.we_wiki` 뒤 V16 실행(끝나고 DB 삭제) | ✅ 29~37번째 컬럼 `svc_dmnd_id char(20) YES NULL` … `TEST_PIC_NM char(20) YES NULL`, `STORY_POINT int(3) NO 0` |
| D2 기존 DB | `docker compose restart app`(개발 DB `glider`) | ✅ `Migrating schema \`glider\` to version "16 - wiki request columns"`, `Successfully applied 1 migration to schema \`glider\`, now at version v16`, `Started TasWikiApplication in 17.083 seconds`, `/actuator/health` UP |
| D2 빈 DB | 빈 DB `fresh_95`에 compose 기본 설정으로 기동(`docker compose --profile app run -d --rm --no-deps -e DB_NAME=fresh_95 app`, 끝나고 컨테이너·DB 삭제) | ✅ `Successfully applied 17 migrations to schema \`fresh_95\`, now at version v16`, `Started TasWikiApplication in 25.023 seconds`. 실패 이력 0, `we_wiki` 컬럼 37개 |
| F49 | `snapshot.sh`(84건): V15 → V16 | ⚠️ 83건 같음. `user__api_tags` 1건만 다름: 대소문자만 다른 태그 `XSS`(1건)·`xss`(1건)가 한 묶음인데 대표 표기가 `XSS` → `xss`로 바뀜(개수는 같음). 쿼리 `WikiListDQM.tags`가 `GROUP BY t.WE_TAG`(대소문자를 가리지 않는 정렬 규칙)로 묶고 표기는 MySQL이 먼저 읽은 행을 쓴다. `ALTER TABLE`이 `we_wiki`를 다시 쓰며 읽는 순서가 바뀐 것으로, V16의 컬럼과는 관계없는 원래 동작이다. 고치지 않았다(범위 밖) |
| 브라우저 `markdown` | 개발 DB(백업 뒤) | ✅ `OK` 15·`FAIL` 0, `합계 33, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| 브라우저 `wikidelete` | 개발 DB | ✅ `OK` 5·`FAIL` 0, `합계 8, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0` |
| 브라우저 `wikimove` | 개발 DB | ✅ `OK` 8·`FAIL` 0, `합계 29, 403 또는 토큰 없음 4`(일부러 낸 403), `콘솔·페이지 오류 0` |
| 새 컬럼 값 | 브라우저 단계 뒤 `we_wiki` 전체 | ✅ 302행 모두 `STORY_POINT=0`, 나머지 8개 컬럼 NULL(시험이 만든 위키 12개 포함) |
| 되돌리기 | `backup-95.sql` 복원 → 개발 앱 재기동 | ✅ 회원 15·공간 11·위키 290, Flyway v16 |
| 작업 목록 | `build_index.py --check` | ✅ 커밋 전 통과 |
