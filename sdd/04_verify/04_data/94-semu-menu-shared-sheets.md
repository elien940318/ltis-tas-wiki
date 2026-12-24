# 94. SEMU 메뉴·메뉴-위키 연결·엑셀 공유 테이블 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-094 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/04_data/94-semu-menu-shared-sheets.md` |
| 구현 | `03_build/04_data/94-semu-menu-shared-sheets.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7.44). **배포하지 않음** |
| 날짜 | 2026-12-24 |

## 회귀 범위와 DB
- 계획대로 D2(기존 DB 재기동, 빈 DB 기동), 세 테이블 구조, 기동(B2). 앱 코드가 바뀌지 않아 B4·응답 비교는 하지 않았다.
- 개발 DB는 적용 전에 백업했다(`backup-94.sql`, 저장소 밖). V15는 새 테이블만 만들어 되돌리지 않았다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| SQL 문법 | 임시 DB `tmp_v15`에 V15를 직접 실행하고 `SHOW CREATE TABLE`(끝나고 DB 삭제) | ✅ 세 테이블 생성. `we_semu_menu` `PRIMARY KEY (\`MENU_ID\`)`·`DEFAULT CHARSET=utf8mb4`, `we_semu_menu_wiki` 키 없음·utf8mb4, `shared_sheets` `PRIMARY KEY (\`sheet_id\`)`·`DEFAULT CHARSET=utf8 COMMENT='엑셀공유'`, 한글 컬럼 주석 정상 |
| D2 기존 DB | `docker compose restart app`(개발 DB `glider`) | ✅ `Migrating schema \`glider\` to version "15 - semu menu shared sheets"`, `Successfully applied 1 migration to schema \`glider\`, now at version v15`, `Started TasWikiApplication in 16.78 seconds`, `/actuator/health` `{"status":"UP"}`. 이력 `15 semu menu shared sheets 1`, 테이블 정렬 `shared_sheets utf8_general_ci`·`we_semu_menu utf8mb4_general_ci`·`we_semu_menu_wiki utf8mb4_general_ci` |
| D2 빈 DB | 빈 DB `fresh_94`에 compose 기본 설정으로 기동(`docker compose --profile app run -d --rm --no-deps -e DB_NAME=fresh_94 app`, 끝나고 컨테이너·DB 삭제) | ✅ `Migrating schema \`fresh_94\` to version "15 - semu menu shared sheets"`, `Successfully applied 16 migrations to schema \`fresh_94\`, now at version v15`, `Started TasWikiApplication in 21.933 seconds`. 실패 이력 0, 세 테이블 있음 |
| 작업 목록 | `build_index.py --check` | ✅ 커밋 전 통과 |
