# 31. React 위키 화면 (8단계 2/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016, R-019 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `30-markdown-engine`, `29-react-foundation` |
| 계획 | `02_plan/02_screen/31-markdown-wiki-screens.md` |
| 검증 | `04_verify/02_screen/31-markdown-wiki-screens.md` |
| 이후 변경 | 32-markdown-wiki-extras(보기의 리비전 기록·인쇄 버튼을 React 리비전 화면·인쇄·PDF로, 하위 글 주소도 React 작성 화면으로, 작성·수정 요청에 첨부·부모), `35-space-view-screens`(보기·작성 화면의 공간 메인 링크·이동을 React 공간 메인으로), 38-space-board-screens(보기의 댓글 화면을 `components/CommentThread`·`api/comments.ts`로 빼서 게시판과 함께 씀), `43-author-wiki-delete`(삭제 버튼은 `canDelete`, 하위 글 안내), `47-legacy-wiki-removal`(옛 형식 문서도 React 보기·수정, 옛 위키 화면·저장 경로 삭제), `58-editor-view-modes`(미리보기 높이 고정·안에서 스크롤, 넓은 화면의 보기 방식(분할·편집만·미리보기만)), `59-diagram-zoom`(Mermaid 그림을 감싸고 크게 보기 버튼·창), `76-remove-wiki-lock`(잠금 버튼·잠김 표시·잠긴 문서 수정 검사·`locked`·`canManage` 삭제, R-077) |
| 날짜 | 2026-11-25 |

## 결과 요약
마크다운 문서의 보기·작성·수정을 React 화면으로 만들었다. 편집기는 CodeMirror 6(원문 편집) + Mantine 툴바 + 서버 렌더링 미리보기, 본문의 Mermaid 블록은 화면에서 그림으로 그린다(지연 로딩). 보기 화면에 댓글·즐겨찾기·조회수 API를 붙였고, 잠긴 문서의 수정을 서버에서 막는다. 새 문서 주소와 마크다운 문서의 옛 보기·편집 주소는 React 화면으로 이동한다.

## A. 화면 (`frontend/src`)
| 파일 | 내용 |
|---|---|
| `App.tsx` | 라우트 `wikis/:wikiIdx`(보기), `wikis/:wikiIdx/edit`·`spaces/:spaceIdx/wikis/new`(작성·수정, `React.lazy` + `Suspense`) |
| `api/wiki.ts`(새) | 타입 `Wiki`·`Rendered`·`Comment`, `useWiki`, `useRenderPreview`(이전 결과 유지), 작성·수정·조회수·공감·즐겨찾기·신고·관심인맥·잠금·삭제 호출, 댓글 조회·쓰기·수정·삭제(성공하면 목록 다시 읽기) |
| `pages/WikiViewPage.tsx`(새) | 옛 형식이면 `/wiki/{idx}`로. 처음 한 번 조회수 기록. 공간 링크·잠김 표시·제목·작성자·수정일·리비전·조회·공감·태그(옛 태그 화면 링크), 동작(수정·공감·즐겨찾기·관심인맥(자기 문서 제외)·신고(확인)·인쇄·리비전 기록(JSP `/wiki/engine/{idx}`)·잠금(잠기지 않았을 때)·삭제(확인 → `/space/main/{공간}`)), 목차(제목 2개 이상, 본문 안에서 id로 찾아 이동), 본문, 댓글(목록·쓰기·자기 댓글 수정·삭제 확인). 인쇄 때 동작·목차·댓글은 숨김(`no-print`) |
| `pages/WikiEditPage.tsx`(새) | `WikiNewPage`·`WikiEditPage` → 공통 `WikiForm`: 제목(200자), 태그(`TagsInput`, 20개), 편집기와 미리보기(넓은 화면 좌우, 좁은 화면 탭), 수정 사유(100자), 저장(작성 `POST`, 수정 `PUT` + `baseRevision`) → 보기. 409면 모달("최신 문서 열기" 새 창, "계속 편집"), 쓴 내용은 남김. 저장하지 않은 내용이 있으면 `beforeunload` 확인. 옛 형식이면 `/wiki/edit/{idx}`, 수정 권한이 없으면 안내 |
| `markdown/MarkdownEditor.tsx`(새) | `@uiw/react-codemirror` + `markdown({ base: markdownLanguage, codeLanguages: languages })`, 줄 바꿈, 입력 영역 이름 "본문(마크다운)". 툴바: 굵게·기울임·취소선·제목 1~3(메뉴)·링크·인라인 코드·코드 블록·인용·목록·번호 목록·작업 목록·표·알림 5종(메뉴)·Mermaid 예시·가로줄. 명령 결과를 `view.dispatch`(바꿀 범위·선택)로 넣는다 |
| `markdown/markdownCommands.ts`(새) | 순수 함수 `wrap`·`link`·`prefixLines`(줄마다, 번호 함수, 앞 패턴 바꾸기)·`heading`·`insertBlock`(앞뒤 빈 줄)·`codeBlock`·`alertBlock`, 표·Mermaid 틀 |
| `markdown/MarkdownView.tsx`(새) | Mantine `Typography` 안에 서버 `html`(**이 프로젝트에서 `dangerouslySetInnerHTML`을 쓰는 유일한 곳**). `pre > code.language-mermaid`가 있을 때만 `mermaid.ts`를 불러온다. `scrollToHeading`(본문 안에서 id 찾기) |
| `markdown/mermaid.ts`(새) | `import('mermaid')` 한 번, `initialize({ startOnLoad: false, securityLevel: 'strict', suppressErrorRendering: true })`. 블록마다 `render` → `div.mermaid-diagram`(`role=img`, "다이어그램")로 바꾼다. 실패하면 블록은 그대로 두고 앞에 `div.mermaid-error`(`role=note`) "다이어그램을 그리지 못했습니다: 첫 줄" |
| `markdown/markdown.css`(새) | 표 테두리·가로 스크롤, 작업 목록, 알림 5종 색(Mantine 색 변수), Mermaid 가운데·너비, 오류 글자, 각주, 인쇄 때 `.no-print` 숨김 |
| `test/setup.ts` | `document.fonts` 흉내(Mantine Textarea autosize) |
| `package.json`, `package-lock.json` | `@uiw/react-codemirror` 4.25.12, `@codemirror/lang-markdown` 6.5.2, `@codemirror/language-data` 6.5.2, `@codemirror/view` 6.43.15, `@codemirror/state` 6.7.6, `mermaid` 12.3.0(정확한 버전, `--before=2026-11-11`) |

빌드 결과(2026-11-25): 첫 화면 `index-*.js` 524KB(7단계 456KB), 작성·수정 `WikiEditPage-*.js` 217KB, mermaid와 그 의존성은 별도 묶음(가장 큰 것 `elk` 1.4MB, 다이어그램이 있는 문서에서만). WAR 약 54.6MB.

## B. 서버
| 파일 | 내용 |
|---|---|
| `api/MarkdownWikiApiController.java` | 조회 응답에 `authorIdx`·`createdAt`·`viewCount`·`agreeCount`·`locked`, `canEdit`(잠겼으면 등급 3 이상), `canManage`(등급 3·8·9 + 공간 수정) |
| `api/WikiPageApiController.java`(새) | `POST /api/wikis/{idx}/views`(조회 권한, 조회수 +1), `POST …/favorite`(조회 권한, 옛 `wikiService.addFavorite`, `{added}`), `GET·POST …/comments`(조회 권한, 목록의 `canEdit` = 작성자 또는 공간 관리), `PUT·DELETE …/comments/{commentIdx}`(조회 권한 + 작성자·공간 개설자·등급 9, 다른 위키의 댓글은 404) |
| `web/wiki/markdown/WikiCommentService.java`(새) | `@Transactional`. 목록(쿼리), 댓글 하나(이 위키의 사용 중인 것), 쓰기(이름은 로그인 닉네임, IP), 수정, 삭제(사용 N). 값: 앞뒤 공백 제거, 빈 값·1,000자 초과 400 |
| `web/wiki/markdown/MarkdownWikiService.java` | 수정 전 잠금 검사(`isProtected` 보호 상태 2, `canEditProtected` 등급 3 이상 → 아니면 403), `increaseViewCount` |
| `web/wiki/markdown/MarkdownWikiDao.java`, `sql/MarkdownWiki.xml` | 조회에 보호·조회수·공감 수·작성일, 잠금 조회에 보호, `increaseViewCount`, `getComments`(닉네임, 쓴 순서) |
| `web/wiki/parser/controller/WikiController.java` | `GET /wiki/{idx}`: 마크다운 문서면 `/app/wikis/{idx}`(PDF용 `/wiki/pdf/{idx}`·`pdfView=ok`는 그대로). `GET /wiki/edit/{idx}`: 마크다운 문서면 `/app/wikis/{idx}/edit`(30에서는 보기로). `GET /wiki/new/{spaceIdx}`: 수정 권한 확인 뒤 `/app/spaces/{spaceIdx}/wikis/new`(옛 작성 화면 본문 삭제) |

## C. 도구
| 파일 | 내용 |
|---|---|
| `99_toolchain/browser/csrf-check.js`, `README.md` | 단계 `markdown`(10단계, 일부러 낸 409는 콘솔 오류에서 뺌). main: 옛 형식 문서를 옛 저장 주소 AJAX로 만들고 옛 편집기 수정 화면에서 첨부·저장. rest: 리비전 비교 주소에 지금 리비전(API로 읽음) |
| `99_toolchain/permission/write.sh`, `README.md` | "위키 보기 화면 API" 13줄, 댓글·보호 상태 DB 확인. 변경 행렬 49 → 62 |
| `99_toolchain/markdown/api.sh` | 옛 주소 3개 302·PDF용 보기 200, 조회수·댓글·즐겨찾기 줄. 53 → 68줄 |

## 단위 테스트
| 대상 | 건수 | 내용 |
|---|---|---|
| `web/wiki/markdown/WikiCommentServiceTest`(새) | 3 | 댓글 앞뒤 공백만 제거, 빈·긴 댓글 400, 잠금·등급 판정 |
| `markdown/markdownCommands.test.ts`(새) | 6 | 감싸기·자리 글자 선택, 링크 주소 선택, 제목 수준 바꾸기, 여러 줄 목록·번호·작업 목록(다른 줄 그대로, 줄바꿈 뒤에서 끝나는 선택), 블록 앞뒤 빈 줄, 알림·코드 블록 |
| `markdown/MarkdownView.test.tsx`(새) | 2 | 서버 html 표시·다이어그램 없으면 mermaid 안 부름, Mermaid 그림·틀린 블록 오류 안내(mermaid는 흉내) |
| `pages/WikiPages.test.tsx`(새) | 5 | 보기(제목·태그·댓글은 글자, 본문 html, 목차, 수정 링크, 삭제 버튼 없음, `<script>` 없음, 조회수 기록), 옛 형식 이동, 수정 저장 본문(`baseRevision`), 409 안내와 내용 유지, 작성(편집기는 글상자로 바꿔 시험) |

자바 69 → 72, 화면 12 → 25.

## 문서 (현재 기준)
`runtime-architecture.md`(React 화면 표 3줄, `dangerouslySetInnerHTML` 예외, 지연 로딩, "마크다운 위키"의 옛 경로·잠금·화면), `api-conventions.md`(조회 응답 값, 조회수·즐겨찾기·댓글 API), CLAUDE.md(React 규칙의 예외, B4 기준선), `.claude/agents/sdd-reviewer.md`(13번 `MarkdownView` 밖), `regression_verification.md`(F2, F19), `04_verify/10_test/README.md`(B4, F19), 도구 README, 대장, 로드맵. 앞 작업 30의 02_plan·03_build 헤더에 `이후 변경`.
