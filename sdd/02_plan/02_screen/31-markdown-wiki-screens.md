# 31. React 위키 화면 (8단계 2/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016, R-019 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 8단계 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `30-markdown-engine`(렌더링·문서 API), `29-react-foundation`(React 기반) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/02_screen/31-markdown-wiki-screens.md` |
| 검증 기록 | `04_verify/02_screen/31-markdown-wiki-screens.md` |
| 이후 변경 | 32-markdown-wiki-extras(보기의 리비전 기록·인쇄 버튼을 React 리비전 화면·인쇄·PDF로, 하위 글 주소도 React 작성 화면으로, 작성·수정 요청에 첨부·부모), `35-space-view-screens`(보기·작성 화면의 공간 메인 링크·이동을 React 공간 메인으로), 38-space-board-screens(보기의 댓글 화면을 `components/CommentThread`·`api/comments.ts`로 빼서 게시판과 함께 씀), `43-author-wiki-delete`(삭제 버튼은 `canDelete`, 하위 글 안내), `47-legacy-wiki-removal`(옛 형식 문서도 React 보기·수정, 옛 위키 화면·저장 경로 삭제), `58-editor-view-modes`(미리보기 높이 고정·안에서 스크롤, 넓은 화면의 보기 방식(분할·편집만·미리보기만)), `59-diagram-zoom`(Mermaid 그림을 감싸고 크게 보기 버튼·창), `76-remove-wiki-lock`(잠금 버튼·잠김 표시·잠긴 문서 수정 검사·`locked`·`canManage` 삭제, R-077) |

## 사용자 결정 (2026-11-24~25)
- 편집기 CodeMirror 6(원문 편집) + Mantine 툴바 + 서버 렌더링 미리보기. 화면 편집기(WYSIWYG)는 두지 않음
- GFM과 Mermaid 다이어그램

## 범위
### A. 화면 (`frontend/src`)
| 주소 | 화면 |
|---|---|
| `/app/wikis/:wikiIdx` | **보기**: 제목·공간·작성자·수정일·리비전·조회수·공감 수, 태그(옛 태그 화면 링크), 목차(제목 목록, 본문 안 id로 이동), 본문(서버가 새니타이즈한 `html`만, Mantine `Typography`), **Mermaid**(본문의 `code.language-mermaid`를 지연 로딩한 mermaid로 그림, 보안 수준 `strict`, 오류는 그 블록에만 안내+원문), 동작: 수정·공감·즐겨찾기·신고·관심인맥·인쇄(브라우저 인쇄)·삭제·잠금(등급 3·8·9), 댓글(목록·쓰기·수정·삭제). 옛 형식(GLIDER) 문서면 JSP 보기로 보냄 |
| `/app/spaces/:spaceIdx/wikis/new` | **작성**: 제목, 태그(`TagsInput`), 편집기, 미리보기, 저장 → 보기 화면 |
| `/app/wikis/:wikiIdx/edit` | **수정**: 같은 편집 화면 + 수정 사유. 저장할 때 `baseRevision`. 409면 "다른 사용자가 먼저 저장" 안내와 최신 내용 보기·내 내용 유지 선택 |

- 편집기 `MarkdownEditor`: `@uiw/react-codemirror` + `@codemirror/lang-markdown`(GFM, 코드 블록 언어 강조는 `@codemirror/language-data`로 필요할 때 불러옴), 줄 바꿈 표시. 툴바(Mantine `ActionIcon`·`Menu`): 굵게·기울임·취소선·제목(1~3)·링크·인라인 코드·코드 블록·인용·목록·번호 목록·작업 목록·표·알림 블록(5종)·Mermaid 예시·가로줄. 선택 영역을 감싸거나 줄 앞에 넣는 순수 함수(`markdownCommands.ts`)로 만들어 단위 테스트
- 미리보기: 입력이 멈추고 0.5초 뒤 `POST /api/markdown/render`(TanStack Query, 이전 요청 무시), 같은 `MarkdownView`로 표시. 넓은 화면은 좌우 분할, 좁은 화면은 탭(편집/미리보기)
- 떠날 때 저장하지 않은 내용이 있으면 확인(`beforeunload`)
- **`dangerouslySetInnerHTML`은 `MarkdownView` 한 곳에서 서버의 `html`에만 쓴다**(CLAUDE.md 규칙의 예외 범위를 이 컴포넌트로 고정). 원문(`markdown`)은 HTML로 넣지 않는다. Mermaid SVG는 mermaid가 `strict`에서 DOMPurify로 거른 결과를 그 블록 자리에만 넣는다
- 패키지(정확한 버전, 2026-11-11 이전 공개, 간접 의존성도 `npm install --before=2026-11-11`): `@uiw/react-codemirror` 4.25.12, `@codemirror/lang-markdown` 6.5.2, `@codemirror/language-data` 6.5.2, `@codemirror/view` 6.43.15, `@codemirror/state` 6.7.6, `mermaid` 12.3.0(지연 로딩, 첫 화면 묶음에 넣지 않음)

### B. 서버
- `GET /api/wikis/{idx}` 응답에 `viewCount`·`agreeCount`·`protect`·`createdAt`·`authorIdx`·`canManage`(등급 3·8·9 + 공간 수정 = 삭제·잠금 버튼)·`canEditProtected` 추가
- `POST /api/wikis/{idx}/views`: 조회수 +1(보기 화면이 처음 열릴 때 한 번. 조회 API는 부작용 없이 둔다)
- `POST /api/wikis/{idx}/favorite`: 위키 즐겨찾기(조회 권한, 이미 있으면 `{added:false}`)
- 댓글 `GET/POST /api/wikis/{idx}/comments`, `PUT/DELETE /api/wikis/{idx}/comments/{commentIdx}`: 조회 권한으로 읽기·쓰기, 수정·삭제는 작성자·공간 관리자·등급 9(옛 `requireCommentAuthorOrManager`와 같음). 작성자 이름은 로그인 닉네임(옛 폼은 화면이 보낸 이름을 저장). 1,000자
- **잠금 문서 수정을 서버에서 막는다**: `PUT /api/wikis/{idx}`에서 보호 상태 `2`이면 등급 3 미만은 403(옛 화면은 화면 JS로만 막음)
- 옛 주소 이동(마크다운 문서만): `GET /wiki/{idx}` → `/app/wikis/{idx}`, `GET /wiki/edit/{idx}` → `/app/wikis/{idx}/edit`(30에서는 보기로 보냈음). **새 문서**: `GET /wiki/new/{spaceIdx}` → `/app/spaces/{spaceIdx}/wikis/new`(새 문서는 마크다운으로 쓴다. 하위 글 `/wiki/new/{공간}/{부모}`는 옛 편집기 그대로)

### C. 도구·문서
- `99_toolchain/browser`: 단계 `markdown`(새 문서 주소 → React 작성 화면, CodeMirror에 입력·툴바, 미리보기, 저장, 보기에서 표·알림·Mermaid SVG, 댓글, 수정, 옛 주소 이동, 다른 탭 저장 뒤 409 안내, 콘솔 오류 0)
- `runtime-architecture.md`(React 화면 표·마크다운 위키), `api-conventions.md`, CLAUDE.md(React 규칙의 `dangerouslySetInnerHTML` 예외), `regression_verification.md`(F19 화면), `04_verify/10_test/README.md`(B4 기준선), 대장·로드맵

## 제외 (32 또는 뒤)
- 첨부·이미지 업로드, HTML 저장·전체 화면, 하위 글 작성, 템플릿, 리비전 목록·비교(옛 JSP 링크로)
- 공간 메인·위키 목록 화면 전환(9단계)

## 완료 기준
- `mvn test`: 자바·화면 테스트 모두 실패 0(화면 테스트 추가: 툴바 명령, 보기 화면의 html·Mermaid 처리, 편집 저장·409)
- 브라우저 `markdown` 단계 통과(콘솔 오류 0, Mermaid가 SVG로 그려짐, 위험한 원문이 실행되지 않음)
- 옛 주소 이동, 잠금 문서 403, 댓글 권한(남의 댓글 403), 권한 행렬 그대로
- 첫 화면 묶음 크기: mermaid가 들어가지 않는다(빌드 결과에서 확인)
- 기존 회귀(브라우저 join·main·rest·account·react) 그대로, `build_index.py --check`

## 체크리스트
- [x] 1. 서버: 조회 응답 확장, 조회수·즐겨찾기·댓글 API, 잠금 검사, 옛 주소 이동, 단위 테스트
- [x] 2. 화면: 보기·작성·수정, 편집기·툴바, 미리보기, Mermaid, 화면 테스트
- [x] 3. 도구(브라우저 `markdown`, 권한 행렬 댓글)
- [x] 4. 검증
- [x] 5. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 화면 의존성 추가(묶음·빌드 시간), 새 API |
| B3 | 바꾼 컨트롤러 경로 |
| S1·S4 | JSP 화면에서 React로 넘어가는 링크 |
| F2 | 새 문서 주소가 React로 바뀜, 옛 문서는 그대로 |
| F3 | 공감·즐겨찾기 |
| F11·F12·F15 | 새 API 401·JSON·CSRF |
| F16 | 댓글·즐겨찾기 권한, 잠금 |
| F18 | React 공통 레이아웃·라우트 |
| F19 | 마크다운 화면 |

## 위험
- mermaid가 크다(압축 전 수 MB) → 지연 로딩으로 다이어그램이 있는 문서에서만 받는다. 빌드 시간·WAR 크기 증가
- CodeMirror를 jsdom에서 시험하기 어렵다 → 툴바 명령은 순수 함수로 분리해 시험하고, 실제 입력은 브라우저 도구로 본다
- 새 문서 주소를 React로 바꾸므로, 옛 편집기의 템플릿·첨부를 쓰던 사용자는 32 전까지 그 기능이 없다

## 진행 메모 (구현 중 정한 것)
- 조회 응답의 잠금 값은 `canEditProtected` 대신 `locked`로 두고, `canEdit`에 잠금 판정(잠겼으면 등급 3 이상)을 넣었다. 화면은 `canEdit`만 본다.
- 잠금 API(`updateWikiProdectStatus`)는 항상 보호 상태를 `2`로 만든다(푸는 기능은 옛 화면에도 없다). 그래서 보기 화면은 잠기지 않은 문서에서만 "잠금" 버튼을 보인다.
- 작성·수정 화면을 `React.lazy`로 나눴다. CodeMirror가 첫 화면 묶음에 들어가 456KB → 896KB가 되어서다. 나눈 뒤 첫 화면 524KB, 작성 화면 217KB, mermaid 관련은 다이어그램이 있을 때만.
- 자기 문서에서는 "관심인맥 추가"를 숨긴다(MCP 진단에서 발견).
- 새 문서 주소(`GET /wiki/new/{spaceIdx}`)의 옛 본문(템플릿 목록·옛 편집기 화면)은 지우고 이동만 남겼다. 옛 저장(`POST /wiki/new`)은 남는다(권한 행렬·브라우저 도구가 옛 형식 문서를 만들 때 쓴다. 8-1 뒤 정리).
- Mantine `Textarea`(autosize)가 jsdom에 없는 `document.fonts`를 써서 화면 테스트 준비 파일에 흉내 객체를 넣었다.
- 브라우저 도구 main 단계는 옛 작성 화면에서 첨부를 올렸다. 새 문서 주소가 React로 바뀌어 실패 → 옛 형식 문서를 옛 저장 주소로 만들고 옛 편집기의 수정 화면에서 첨부 업로드·저장을 확인하게 바꿨다. rest 단계의 리비전 비교 주소는 지금 리비전을 API로 읽는다(main이 한 번 더 고쳐서 리비전이 3).
- 패키지 간접 의존성도 기준일 이전 것으로 고르려고 `npm install --save-exact --before=2026-11-11`로 넣었다(기존 패키지 버전은 바뀌지 않음, `npm ls --depth=0`).
