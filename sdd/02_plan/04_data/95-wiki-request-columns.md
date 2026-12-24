# 95. `WE_WIKI`에 사내 DB의 추가 컬럼 9개 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-095 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-24) |
| 상태 | 완료 (2026-12-24) |
| 선행 작업 | `94`(V15), `43`·`44`(V7·V8 `WE_WIKI` 컬럼 추가·삭제) |
| 작성일 | 2026-12-24 |
| 구현 기록 | `03_build/04_data/95-wiki-request-columns.md` |
| 검증 기록 | `04_verify/04_data/95-wiki-request-columns.md` |

## 목표
사내 DB의 `WE_WIKI`에 더해 쓰던 컬럼 9개를 이 위키 DB에도 더한다. 사용자가 사내 DB의 `desc we_wiki` 결과(26~34번 행을 표시)를 찍은 그림을 줬다. 컬럼만 더하고, 읽고 쓰는 앱 기능은 범위 밖이다.

| 컬럼 | 형 | NULL | 기본값 |
|---|---|---|---|
| `svc_dmnd_id` | `CHAR(20)` | 허용 | NULL |
| `CRLTN_YMD` | `CHAR(8)` | 허용 | NULL |
| `DMND_CL_NM` | `CHAR(200)` | 허용 | NULL |
| `STS_NM` | `CHAR(200)` | 허용 | NULL |
| `DEV_PIC_NM` | `CHAR(20)` | 허용 | NULL |
| `ANL_TICKET` | `CHAR(30)` | 허용 | NULL |
| `DEV_TICKET` | `CHAR(30)` | 허용 | NULL |
| `TEST_PIC_NM` | `CHAR(20)` | 허용 | NULL |
| `STORY_POINT` | `INT(3)` | 불가 | 0 |

## 조사 결과
- 그림의 25번 행 `WE_EDIT_YN`은 이 DB에도 이미 있다(V1). 새 컬럼은 26~34번 9개다.
- 그림이 비스듬히 찍혀 행과 형·기본값 칸이 어긋나 보인다. 13번 행부터 형·NULL·기본값 칸의 값을 차례로 세어 행에 맞췄다(기본값 `0`은 `WE_WIKI_AGREE`·`WE_WIKI_VIEW_CNT`·`WE_WIKI_PROTECT`와 `STORY_POINT`).
- `WE_WIKI`를 `SELECT *`나 `INSERT … SELECT`로 복사하는 코드는 없다(`src/main`·`converter/src`). 그래서 컬럼 수가 늘어도 깨지는 쿼리가 없다.
- 자체 ORM 엔티티(`WeWiki`)는 자기 필드만 INSERT·UPDATE한다. 새 컬럼은 엔티티에 넣지 않으므로 기존 행의 값이 유지되고, 새 행은 기본값(NULL·0)을 받는다. V7(`WE_DEL_USER`·`WE_DEL_DATE`)과 같은 방식이다.

## 범위
1. Flyway 새 파일 `V16__wiki_request_columns.sql`: `ALTER TABLE WE_WIKI ADD COLUMN …` 9개, 맨 뒤.
2. 엔티티·매퍼·API·화면은 바꾸지 않는다. `WE_WIKI_BAK`은 바꾸지 않는다(사용자 요구가 `WE_WIKI`만).
3. `schema-management.md`·`data-dictionary.md` 갱신.

## 회귀 범위 (`10_test/regression_verification.md`)
- D2: 기존 개발 DB 재기동에서 V16 적용, 빈 DB 기동에서 V1~V16 적용.
- F49 조회 응답 비교(`snapshot.sh`, 84건): V15 ↔ V16. `WE_WIKI`를 읽는 조회가 그대로인지 본다.
- 위키 쓰기 경로: 브라우저 `markdown`(작성·수정·보기), `wikidelete`(삭제, ORM UPDATE), `wikimove`(이동). 개발 DB를 백업하고 끝나면 되돌린다.
- 앱 코드가 바뀌지 않아 B4는 하지 않는다.

## 완료 기준
두 DB에서 V16이 적용되고 앱이 뜬다. 조회 응답이 같고 위키 작성·수정·삭제·이동이 통과한다.
