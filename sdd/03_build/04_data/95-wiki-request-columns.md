# 95. `WE_WIKI`에 사내 DB의 추가 컬럼 9개 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-095 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `94`(V15) |
| 계획 | `02_plan/04_data/95-wiki-request-columns.md` |
| 검증 | `04_verify/04_data/95-wiki-request-columns.md` |
| 날짜 | 2026-12-24 |

## 결과 요약
- Flyway `V16__wiki_request_columns.sql`이 `WE_WIKI` 맨 뒤에 컬럼 9개를 더한다(29~37번째). 이름·형·NULL·기본값은 사내 DB `desc we_wiki` 그대로다.
- 기존 행과 앱이 새로 만드는 행은 `STORY_POINT`가 0이고 나머지 8개는 NULL이다. 앱 코드는 바뀌지 않는다.

## 바꾼 것
| 대상 | 내용 |
|---|---|
| `V16__wiki_request_columns.sql` | `ALTER TABLE WE_WIKI ADD COLUMN` 9개: `svc_dmnd_id CHAR(20)`, `CRLTN_YMD CHAR(8)`, `DMND_CL_NM CHAR(200)`, `STS_NM CHAR(200)`, `DEV_PIC_NM CHAR(20)`, `ANL_TICKET CHAR(30)`, `DEV_TICKET CHAR(30)`, `TEST_PIC_NM CHAR(20)`(모두 NULL, 기본 NULL), `STORY_POINT INT(3) NOT NULL DEFAULT 0` |
| 문서 | `schema-management.md` 스크립트 표에 V16, `data-dictionary.md` "4-1. `WE_WIKI`의 주의점"에 추가 컬럼 |

## 바꾸지 않은 것
- 자체 ORM 엔티티 `WeWiki`와 매퍼(`WeWikiDEM` 등). 엔티티는 자기 필드를 모두 INSERT·UPDATE하므로, 새 컬럼을 넣으면 옛 경로가 값을 덮어쓴다(V7 `WE_DEL_USER`·`WE_DEL_DATE`와 같은 이유).
- `WE_WIKI_BAK`(리비전 백업). 사용자 요구가 `WE_WIKI`만이다. 백업으로 옮기는 코드는 컬럼을 이름으로 적어 영향이 없다.
