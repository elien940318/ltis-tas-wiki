# 43. 일반 회원의 본인 위키 삭제와 삭제 플래그 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-051, R-043 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `42-admin-content-screens`, `31-markdown-wiki-screens`, `32-markdown-wiki-extras`, `35-space-view-screens` |
| 계획 | `02_plan/01_feature/43-author-wiki-delete.md` |
| 검증 | `04_verify/01_feature/43-author-wiki-delete.md` |
| 날짜 | 2026-11-26 |
| 이후 변경 | `44-wiki-delete-columns`(삭제 플래그 `WE_DEL_YN`을 V8로 지우고 원래의 사용 여부 + 보호 코드 9로, 지운 회원·시각은 그대로), `76-remove-wiki-lock`(잠금 버튼용 `canManage` 삭제, R-077) |

## 결과 요약
일반 회원이 수정 권한이 있는 공간에서 **처음 쓴 문서**를 지울 수 있다(남이 고친 리비전이 있어도). 하위 글이 있으면 보기 화면의 확인 창이 하위 글 수를 알리고, 확인해야 지운다(하위 글은 남아 위 단계로 올라간다). 삭제는 행을 지우지 않고 **삭제 플래그**(V7 `WE_DEL_YN`)와 지운 회원·시각을 남기며, 관리자 삭제와 같은 처리다. 지운 문서는 모든 조회에서 빠지고, 관리자는 위키 관리의 "삭제된 위키"에서 이력을 본다.

## A. 스키마
- `db/migration/V7__wiki_delete_flag.sql`(새): `WE_WIKI`에 `WE_DEL_YN CHAR(1) NOT NULL DEFAULT 'N'`, `WE_DEL_USER`, `WE_DEL_DATE`. 이미 지운 문서(사용 안 함 + 보호 코드 9)는 플래그 `Y`와 그때의 수정자·수정일. 공간 삭제로 숨은 위키는 그대로. 자체 ORM 엔티티(`WeWiki`)에는 넣지 않음

## B. 서버
| 파일 | 내용 |
|---|---|
| `sql/AdminManage.xml` `updateWeWikiByAdmin` | 삭제(관리자 선택 삭제·보기 화면 삭제 모두 이 UPDATE)에 `WE_DEL_YN='Y'`·`WE_DEL_USER`·`WE_DEL_DATE` 추가. 이미 지운 문서는 처음 기록을 그대로 둠(`AND WE_DEL_YN='N'`). `WE_USE_YN='N'`도 그대로 바꿔 지금의 모든 조회(`WE_USE_YN='Y'`)에서 빠진다 |
| `web/wiki/delete/WikiDeleteService`·`WikiDeleteDao`(새), `sql/WikiDelete.xml`(새), `mybatis-config.xml` | 삭제 권한 `canDelete`(공간 수정 권한 + (등급 3·8·9 또는 처음 쓴 사람 `WE_INS_USER`)), 하위 글 수(같은 글타래에서 이 문서 뒤의 더 깊은 문서), `delete`(수정 권한 403 → 없거나 지운 문서 404 → 지울 수 없는 회원 403 → 옛 `entityDeleteWiki`) |
| `api/WikiApiController` | `DELETE /api/wikis/{위키}`의 등급 검사를 `WikiDeleteService`로 바꿈(작성자는 위키 번호로 서버가 찾음) |
| `api/MarkdownWikiApiController` | 보기 응답에 `canDelete`·`childCount`. `canManage`는 잠금 버튼만 |
| `admin/content`·`sql/AdminContent.xml`·`api/admin/AdminContentApiController` | 위키 목록 `deleted=true`: 삭제 플래그 `Y`인 문서, 지운 회원 닉네임·시각, 최근에 지운 것부터(기간 제한 없음). 보통 목록은 `WE_USE_YN='Y' AND WE_DEL_YN='N'` |

## C. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/wiki.ts`, `src/pages/WikiViewPage.tsx` | 삭제 버튼은 `canDelete`일 때(잠금은 `canManage`). 확인 창에 하위 글이 있으면 "하위 글이 N개 있습니다"(하위 글은 지워지지 않고 한 단계 위로) |
| `src/api/admin.ts`, `src/pages/AdminPages.tsx` | 위키 관리 찾기에 "삭제된 위키" 체크: 지운 사람·시각 표(상태 바꾸기·선택 삭제 없음) |
| 화면 테스트 | `WikiPages.test.tsx` +1(버튼 표시 조건, 하위 글 안내, 확인 뒤 DELETE), `AdminPages.test.tsx` 위키 테스트에 삭제 이력 표 |

## D. 단위 테스트 (`src/test`)
- `web/wiki/delete/WikiDeleteServiceTest`(3): 처음 쓴 사람(수정 권한 필요, 남의 글·비로그인 불가, DB 숫자 형식), 등급 3·8·9, 하위 글 수(깊이·글타래 밖)
- `AdminContentServiceTest`: 삭제 이력은 기간 제한 없음

## E. 도구·문서
- `99_toolchain/permission/write.sh` 43 절(볼 권한만·남의 글 403, 편집자가 만든 글·하위 글, `canDelete`·`childCount`, 작성자 200·다시 404, 지운 글 보기 404·하위 글 200, 목록·트리·검색에서 빠짐, 관리자 삭제 이력, DB 플래그·태그). 한글 제목은 Windows 명령줄에서 깨져 영문 제목으로
- `99_toolchain/browser/csrf-check.js`: 새 단계 `wikidelete`, 404 응답 주소 출력(콘솔 메시지는 주소를 알려 주지 않음). README
- 시드 DB: V7 뒤 상태 `seed43.sql`(앱이 기동할 때 V7을 적용한 뒤 덤프)
- `01_planning`: `schema-management.md`(V7), `runtime-architecture.md`(마크다운 위키 "삭제"), `api-conventions.md`, `regression_verification.md`(F29), 대장(R-051 완료), 로드맵(9-4 번호 44·45), CLAUDE.md(플래그 컬럼을 엔티티에 넣지 않음, 기준선), `04_verify/10_test/README.md` 기준선
- 앞 작업 `이후 변경`: 15(삭제 API 권한), 31(보기 화면 삭제 버튼), 42(관리자 삭제가 플래그를 남김, 삭제 이력)

## 메모
- 옛 형식(GLIDER) 문서의 JSP 보기 화면 삭제 버튼은 등급 3·8·9에게만 보인다(9-5에서 JSP 삭제). API 기준은 같다
- 지운 문서를 되살리는 기능은 없다(사용자 결정 범위 밖). 이력은 남아 있어 나중에 만들 수 있다
