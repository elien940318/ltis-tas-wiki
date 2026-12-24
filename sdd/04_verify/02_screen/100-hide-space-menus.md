# 100. 헤더 메뉴에서 공간생성하기·내가개설한공간 숨김 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-100 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/100-hide-space-menus.md` |
| 구현 | `03_build/02_screen/100-hide-space-menus.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven, MySQL 5.7.44). **배포하지 않음** |
| 날짜 | 2026-12-24 |

## 회귀 범위와 DB
- 계획대로 D2(기존 DB 재기동, 빈 DB 기동), 브라우저 `system`, 작업 목록 도구. 자바·화면 코드가 바뀌지 않아 B4는 하지 않았다.
- DB 순서: 개발 DB 백업(`backup-100.sql`, 저장소 밖, V16 상태) → 앱 재기동(V17 적용) → 브라우저 `system` → 백업 복원(V16 상태로 돌아감) → 빈 DB 기동 → 개발 앱 재기동(V17 다시 적용).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| D2 기존 DB | `docker compose restart app`(개발 DB `glider`) | ✅ `flyway_schema_history`에 `17 hide space menus` 성공 1. 메뉴 9(공간생성하기)·14(내가개설한공간)만 `N`, 다른 메뉴는 그대로. `/actuator/health` UP |
| 브라우저 `system` | 관리자·일반 회원 헤더 | ✅ `OK` 5·`FAIL` 0. 관리자: 맨 위 링크 `[]`, 펼침 `["공간정보","위키관리","내 정보"]`, 공간정보 하위 `["전체공간보기","키워드 목록조회"]`, 공간 목록 `공간 만들기` 단추 1·`개설한 공간` 탭 1. 일반 회원: 공간정보 하위 같음, `/api/admin/menus` 403. `합계 6, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` |
| 되돌리기 | `backup-100.sql` 복원 | ✅ 회원 15·사용 중 위키 290 |
| D2 빈 DB | 빈 DB `fresh_100`을 만들고 compose 기본 설정으로 기동(`docker compose --profile app run -d --no-deps -e DB_NAME=fresh_100 app`, 끝나고 컨테이너·DB 삭제) | ✅ `Successfully applied 18 migrations to schema \`fresh_100\`, now at version v17`, `Started TasWikiApplication in 26.662 seconds`. `M 공간생성하기 /app/spaces/new N`, `C 내가개설한공간 /app/spaces?scope=owned N`, 사용 중 메뉴 22 |
| 개발 DB 다시 적용 | 개발 앱 재기동 | ✅ `9 공간생성하기 N`, `14 내가개설한공간 N`, 이력 `17 1`, `/actuator/health` UP |
| 작업 목록 | `build_index.py` 세 자리 번호 | ✅ 고친 뒤 기존 목록 그대로(`작업 98개, 다음 번호 100, OK`), 100을 넣은 뒤 `작업 99개, 다음 번호 101`, `OK`(100이 99 다음 줄). `build_codemap.py --check`: `클래스 311, 매퍼 48, 화면 61, 문제 0`, `OK` |

## 메모
- 빈 DB 첫 시도는 DB를 만들지 않고 띄워 `Unknown database 'fresh_100'`으로 멈췄다(앱 문제 아님). DB를 만든 뒤 다시 띄웠다.
