# 44. 위키 삭제 표시를 기존 사용 여부로 되돌리고 지운 회원·시각만 남김 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-051 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `43-author-wiki-delete` |
| 계획 | `02_plan/04_data/44-wiki-delete-columns.md` |
| 검증 | `04_verify/04_data/44-wiki-delete-columns.md` |
| 날짜 | 2026-11-26 |

## 결과 요약
43에서 따로 만든 삭제 플래그 `WE_DEL_YN`을 Flyway V8로 지웠다(사용자 결정). 삭제는 원래대로 행을 남기고 사용 여부 `WE_USE_YN='N'`과 보호 코드 9로 나타내며, 원래 없던 지운 회원(`WE_DEL_USER`)·시각(`WE_DEL_DATE`)만 추가로 남는다. 43의 삭제 권한(처음 쓴 사람·공간 수정 권한·하위 글 안내)은 그대로다.

## 바꾼 것
| 파일 | 내용 |
|---|---|
| `db/migration/V8__drop_wiki_del_yn.sql`(새) | `ALTER TABLE WE_WIKI DROP COLUMN WE_DEL_YN`. V7은 고치지 않았다 |
| `sql/AdminManage.xml` `updateWeWikiByAdmin` | 플래그 대입 삭제. 이미 사용 안 함인 문서는 처음 기록을 그대로(`AND we_use_yn = 'Y'`) |
| `sql/AdminContent.xml` 위키 목록 | 삭제 이력은 `WE_USE_YN='N' AND WE_WIKI_PROTECT='9'`(공간 삭제로 숨은 위키는 보호 코드가 그대로라 빠짐), 보통 목록은 `WE_USE_YN='Y'` |
| `WikiDeleteService`·`AdminContentService` | 주석 |
| `99_toolchain/permission/write.sh` 43 절 | DB 확인을 지운 회원·사용 여부·보호 코드로 |
| 시드 DB | V8 뒤 상태 `seed44.sql` |
| 문서 | `schema-management.md`(V8), `runtime-architecture.md`(마크다운 위키 "삭제"), 회귀 F29, CLAUDE.md, 대장(R-051 결정 변경), 로드맵·`sdd/README.md`(9-4 남은 작업 45·46). 43 기록 헤더에 `이후 변경` |
