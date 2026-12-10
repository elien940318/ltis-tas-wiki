# 32. 마크다운 위키 첨부·템플릿·내보내기·하위 글·리비전 (8단계 3/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016, R-019 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `31-markdown-wiki-screens`, `30-markdown-engine` |
| 계획 | `02_plan/02_screen/32-markdown-wiki-extras.md` |
| 검증 | `04_verify/02_screen/32-markdown-wiki-extras.md` |
| 날짜 | 2026-11-25 |
| 이후 변경 | `34-wiki-list-screens`(옛 템플릿 목록·보기·작성 화면을 React `/app/templates`로 바꾸고 JSP 삭제, 템플릿 목록 API에 `createdAt`, `markdown/api.sh`의 옛 템플릿 목록 확인을 이동 확인으로), `47-legacy-wiki-removal`(옛 리비전·내보내기·템플릿 경로 삭제, 옛 주소는 React로 이동), `58-editor-view-modes`(전체 화면 편집에도 보기 방식, 미리보기 높이를 편집기와 같게), `59-diagram-zoom`(HTML 저장에서 화면 전용 크게 보기 버튼·말풍선을 뺌), `81-template-edit`(템플릿 고치기 API `PUT`, 목록·보기 응답에 `canEdit`) |

## 결과 요약
마크다운 문서에 첨부·이미지 올리기(툴바·끌어 놓기·붙여 넣기), 마크다운 템플릿, HTML 저장(Mermaid SVG·이미지 포함)·인쇄 PDF·전체 화면, 하위 글, 리비전 기록(원문 줄 비교·보기·되돌리기)을 넣었다. 본문의 첨부 주소는 저장 이름 하나(`/api/files/{saveName}`)라 서버가 원문을 고치지 않는다. 옛 하위 글·리비전 주소는 마크다운 문서면 React 화면으로 간다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `db/migration/V4__template_format.sql`(새) | `WE_TEMPLATE.WE_TEMPLATE_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER'` |
| `sql/WikiManage.xml` | 옛 템플릿 목록 두 쿼리(`getWeTemplateIdx`·`getWeTemplateList`)에 `WE_TEMPLATE_FORMAT = 'GLIDER'` |
| `sql/MarkdownWiki.xml`, `MarkdownWikiDao` | `insertWiki`가 부모·순서·깊이를 받음(맨 위 글은 0 + 자기 부모), 하위 글 위치(`getThreadPosition`·`lockThread`(FOR UPDATE)·`nextSiblingOrder`·`lastOrder`·`shiftOrders`), 첨부(`getTempFile`·`getWikiFileBySaveName`·`getWikiFile`·`getWikiFiles`·`insertWikiFile`·`deleteTempFile`·`disableWikiFile`), 템플릿(`getTemplates`·`getTemplate`·`insertTemplate`·`disableTemplate`, 형식 `MARKDOWN`만), 리비전(`getRevisions`: 지금 본 + 리비전마다 마지막 백업, `getRevision`). HashMap 결과는 모두 별칭 |
| `web/wiki/markdown/MarkdownFileService`(새) | 업로드(`FileUploader.uploadTempFile` + `WE_FILE`, 원래 이름은 50자에 맞춤. Content-Type이 `image/*`인데 읽을 수 없으면 업로더를 부르기 전에 400 — 옛 업로더의 썸네일 만들기가 500을 내서, 검증에서 찾음), 저장할 때 붙이기(`attach`: 본인 임시 파일만, 실제 폴더로 복사, `WE_WIKI_FILE` 그 리비전, 임시 행 삭제. 이미 이 위키에 붙은 이름은 건너뜀), 주소의 파일 찾기(`find`: 위키 첨부 → wikiIdx, 임시 → 올린 사람만), 목록·지우기. 저장 이름 형식(`날짜8자리 + nanoTime(음수 가능) + . + 소문자 확장자`), 이미지 판정(png·jpg·jpeg·gif·bmp), 데이터 폴더 밖 경로 거부, 한 번 저장에 50개 |
| `web/wiki/markdown/MarkdownTemplateService`(새) | 목록·하나·저장(이름 100자, 본문 200,000자)·지우기(작성자·등급 9, 사용 N) |
| `web/wiki/markdown/MarkdownWikiService` | `create(…, parentIdx, draft, uploads, ip)`: 하위 글 자리(`placeChild`: 부모가 같은 공간의 사용 중인 위키인지, 글타래 잠근 뒤 다시 읽고, 다음 형제 자리 또는 끝, 깊이 + 1), 첨부 붙이기. `update(…, uploads, …)`: 지금 첨부를 새 리비전으로 옮긴 뒤 새 첨부. `getRevisions`·`getRevision`·`restore`(마크다운 리비전만, 지금 태그 유지, 사유 "리비전 N(으)로 되돌림", 검사는 `update`와 같음) |
| `api/WikiFileApiController`(새) | `POST /api/uploads`, `GET /api/files/{saveName}`(위키 첨부는 조회 권한, 이미지만 `inline`·나머지 `application/octet-stream` + `attachment`, `filename*=UTF-8''`, `nosniff`, `Content-Security-Policy: sandbox; default-src 'none'; …`, `Cache-Control: private, no-cache`), `GET /api/wikis/{idx}/files`, `DELETE /api/wikis/{idx}/files/{fileIdx}`(다른 위키의 첨부 404) |
| `api/MarkdownTemplateApiController`(새) | `GET·POST /api/markdown/templates`, `GET·DELETE /api/markdown/templates/{idx}`(목록에 `canDelete`) |
| `api/MarkdownWikiApiController` | 작성·수정 요청에 `parentIdx`·`uploads`(저장 이름 검사 `cleanSaveNames`), `GET /api/wikis/{idx}/revisions`, `GET …/revisions/{rev}`(마크다운이면 원문 + 서버 렌더링 html), `POST …/revisions/{rev}/restore`(수정 권한) |
| `web/wiki/parser/controller/WikiController` | `GET /wiki/new/{spaceIdx}/{parentIdx}`: 부모·수정 권한 확인 뒤 `/app/spaces/{spaceIdx}/wikis/new?parent={parentIdx}`(옛 하위 글 편집기 화면 본문 삭제) |
| `web/wiki/engine/controller/EngineController` | 마크다운 문서면 `GET /wiki/engine/{idx}` → `/app/wikis/{idx}/revisions`, `/wiki/diff/{idx}/{rev}/{bak}` → `…/revisions?from={bak}&to={rev}`, `POST /wiki/replace/…`는 바꾸지 않고 리비전 화면으로 |

## B. 화면 (`frontend/src`)
| 파일 | 내용 |
|---|---|
| `api/client.ts` | `FormData` 본문이면 `Content-Type`을 넣지 않고(브라우저가 multipart 경계) 그대로 보냄, `api.upload`. CSRF 헤더는 같음 |
| `api/wiki.ts` | 타입 `Uploaded`·`WikiFile`·`TemplateSummary`·`Revision`·`RevisionDetail`, `WikiInput.parentIdx`·`uploads`, `uploadFile`, `useWikiFiles`·`deleteWikiFile`, `useTemplates`·`getTemplate`·`createTemplate`·`deleteTemplate`, `useRevisions`·`useRevision`·`restoreRevision` |
| `markdown/markdownCommands.ts` | `attachmentMarkdown`(이미지 `![이름](주소)`, 그 밖 `[이름](주소)`, 이름의 `[ ] \` 이스케이프, 공백·괄호가 있는 주소는 `<…>`), `insertText` |
| `markdown/MarkdownEditor.tsx` | `onFiles`가 있으면 툴바 "첨부"(숨긴 파일 입력), `EditorView.domEventHandlers`로 끌어 놓기(놓은 자리)·붙여 넣기(커서 자리) |
| `markdown/lineDiff.ts`(새) | 줄 단위 LCS 비교(앞뒤 같은 줄 먼저 떼기, 표 400만 칸 넘으면 가운데를 삭제 + 추가), CRLF = LF |
| `markdown/exportHtml.ts`(새) | `buildHtmlDocument`(제목·정보 이스케이프, 내보내기용 CSS, 스크립트 없음), `inlineImages`(같은 출처 `image/*`만 data URI), `exportFileName`, `downloadWikiHtml`(본문 복제 → Blob 내려받기) |
| `markdown/markdown.css` | 보기 "전체 화면"(`:fullscreen`), 리비전 비교 표(추가·삭제 줄 색) |
| `pages/WikiEditPage.tsx` | 첨부(이번 화면에서 올린 저장 이름 중 본문에 남은 것만 `uploads`로), 하위 글(`?parent=` → 부모 제목·같은 공간 확인, 저장에 `parentIdx`, 취소는 부모로), 템플릿 창(목록·넣기(쓴 내용이 있으면 확인)·자기 것 지우기·지금 본문을 템플릿으로 저장), 전체 화면 편집(화면 전체 덮기, 저장·닫기 버튼, Esc) |
| `pages/WikiViewPage.tsx` | 동작에 하위 글 쓰기(수정 권한)·리비전 기록(React)·인쇄·PDF·HTML 저장·전체 화면, 첨부 목록(이미지는 새 창, 나머지 `download`, 수정 권한이면 지우기 확인) |
| `pages/WikiRevisionsPage.tsx`(새) | 목록(앞·뒤 라디오, 지금·옛 형식 표시), 원문 비교(추가·삭제 줄 수, 제목 바뀜), 리비전 보기(서버 html을 `MarkdownView`로), 되돌리기(확인 → 보기). 주소의 `from`·`to`로 처음 비교 고름. 옛 형식 문서는 JSP로 |
| `App.tsx` | `wikis/:wikiIdx/revisions`(`React.lazy`) |

빌드 결과(2026-11-25): 첫 화면 `index-*.js` 532KB(31: 524KB), 작성·수정 `WikiEditPage-*.js` 223KB, 리비전 `WikiRevisionsPage-*.js` 19KB.

## C. 도구
| 파일 | 내용 |
|---|---|
| `99_toolchain/markdown/api.sh` | 첨부(올린 사람만 → 저장 뒤 조회 권한, 남의 임시 첨부 400, 원문 주소 그대로, `WE_WIKI_FILE`·임시 행, 이미지 헤더·HTML 첨부 내려받기, 목록에 저장 경로 없음, 지우기), 템플릿(형식, 옛 템플릿 화면에 없음, 관리자 지우기), 하위 글(옛 주소 302, 글타래·순서·깊이 3건, 없는 부모 400), 리비전(목록·원문·html, 409, 되돌리기 md5, 옛 주소 302, 옛 되돌리기 무시) |
| `99_toolchain/permission/write.sh` | "첨부·하위 글·리비전·템플릿 API" 22줄 + DB 확인 3줄 |
| `99_toolchain/browser/csrf-check.js` | `markdown` 단계에 첨부(파일 입력 → 본문 문법 → 저장 → 이미지 표시·첨부 목록), HTML 저장(내려받은 파일에 SVG·data URI, script 없음), 템플릿 저장·넣기·지우기, 하위 글, 옛 리비전 주소 → 비교·되돌리기 |

## 단위 테스트
| 대상 | 건수 | 내용 |
|---|---|---|
| `web/wiki/markdown/MarkdownFileServiceTest`(새) | 7 | 저장 이름 형식, 이미지만 바로 보임(HTML·SWF·SVG는 내려받기), 원래 이름 맞추기, 저장할 때의 첨부 목록(중복·틀린 이름·개수), 데이터 폴더 밖 경로, 하위 글 자리, 템플릿 이름·지우기 권한 |
| `markdown/markdownCommands.test.ts` | +1 | 첨부 문법 |
| `markdown/lineDiff.test.ts`(새) | 5 | 바뀐 줄, 줄 번호, CRLF·빈 원문, 끼우기·지우기, 큰 비교 |
| `markdown/exportHtml.test.ts`(새) | 3 | 이스케이프·스크립트 없음, 파일 이름, 이미지 data URI(같은 출처·이미지 형식만) |
| `pages/WikiPages.test.tsx` | +5 | 첨부(본문에 넣기, 저장에 `uploads`), 하위 글(`parentIdx`), 템플릿 넣기, 보기의 하위 글·리비전 링크·첨부 목록, 리비전 비교·되돌리기 |

자바 72 → 79, 화면 25 → 39.

## 문서 (현재 기준)
`runtime-architecture.md`(React 화면 표, "마크다운 위키"의 첨부·템플릿·리비전·내보내기·옛 경로), `api-conventions.md`(API 13줄), `schema-management.md`(V4), CLAUDE.md, `regression_verification.md`(F19), `04_verify/10_test/README.md`(B4·F19), 대장·로드맵. 앞 작업 31의 02_plan·03_build 헤더에 `이후 변경`.
