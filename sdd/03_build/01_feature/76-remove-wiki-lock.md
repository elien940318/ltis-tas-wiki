# 76. 위키 잠금 기능 삭제 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-077 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/76-remove-wiki-lock.md` |
| 검증 기록 | `04_verify/01_feature/76-remove-wiki-lock.md` |
| 작성일 | 2026-12-09 |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `api/WikiApiController` | `PUT /api/wikis/{idx}/protect`와 `WIKI_MANAGER_GRADES` 삭제 |
| `web/wiki/parser/service/WikiFunctionService`·`Impl` | `updateWikiProdectStatus` 삭제(인터페이스는 CRLF 그대로 바이트 단위로 고침), 설명에서 잠금을 뺌 |
| `api/MarkdownWikiApiController` | 보기 응답의 `locked`·`canManage` 삭제, `canEdit`은 공간 수정 권한 그대로 |
| `web/wiki/markdown/MarkdownWikiService` | 수정(되돌리기도 이 경로)의 잠금 403, `isProtected`·`canEditProtected` 삭제 |
| `sql/MarkdownWiki.xml` | 보기·수정 전 조회에서 `protect` 열을 뺌. `lockWiki`(FOR UPDATE)는 행 잠금이라 남기고 주석으로 구분 |
| `admin/content/AdminContentService`, `frontend/src/api/admin.ts` | 상태(보호 코드)에서 `2` 보호 삭제(서버는 400) |
| `frontend/src/api/wiki.ts` | `Wiki.locked`·`canManage`, `lockWiki` 삭제 |
| `frontend/src/pages/WikiViewPage.tsx`·`WikiEditPage.tsx` | 잠금 버튼·잠김 표시, 편집 화면의 잠긴 문서 안내 삭제 |
| `db/migration/V14__remove_wiki_lock.sql`(새) | 사용 중인 위키의 보호 코드 `2` → `0` |
| 테스트 | `WikiCommentServiceTest`의 잠금 판정 1건 삭제, `AdminContentServiceTest`(코드 2는 400, 상태 바꾸기는 3으로), `AdminPages.test.tsx`(보호 선택지 없음, 7로), `WikiPages.test.tsx`(응답 모양) |
| `99_toolchain/permission/write.sh`·README | 잠금 2행 → 잠금 API 404, 등급 1 수정은 리비전 검사(409) |
| `99_toolchain/testdata/accounts.js` | 안내 문구의 "잠긴 문서 수정" 삭제(이미 만든 개발 DB의 안내 문서는 그대로) |
| 기획 문서 | 대장, `runtime-architecture.md`, `api-conventions.md`, `permission-matrix.md`, `data-dictionary.md`, `schema-management.md`(V14), `glossary.md`, `admin-guide.md`, `code-map.md` |
| 앞 작업 헤더 | 15·23·31·43의 02_plan·03_build `이후 변경`에 76 |

## 계획과 달라진 점
- 마이그레이션 번호를 처음 V10으로 만들었다가 이미 V10~V13이 있어 V14로 바꿨다(커밋 전, 적용 전).
- `sed -i`가 CRLF였던 `WikiFunctionService.java` 전체 줄바꿈을 바꿔서, HEAD 원본에 같은 수정을 바이트 단위로 다시 적용했다(diff 10줄).
