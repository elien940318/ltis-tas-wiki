# 58. 위키 편집기 보기 방식과 미리보기 높이 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-056 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/58-editor-view-modes.md` |
| 검증 기록 | `04_verify/02_screen/58-editor-view-modes.md` |
| 작성일 | 2026-11-27 |
| 이후 변경 | `63-editor-preview-follow`(분할 보기에서 미리보기가 편집기 커서를 따라 스크롤) |

## 결과 요약
- 위키 작성·수정 화면의 미리보기는 높이가 고정이고 안에서 스크롤된다. 다이어그램이 많은 문서에서도 화면이 길어지지 않는다.
- 넓은 화면에는 "보기 방식"(분할 보기·편집만·미리보기만)이 있다. 고른 방식은 브라우저에 기억한다.
- 새 템플릿 화면의 미리보기도 높이를 고정했다.

## `frontend/src/pages/WikiEditPage.tsx`
- `EditorView = 'split' | 'edit' | 'preview'`, `useEditorView()`.
  - `localStorage` `taswiki.editorView`에 둔다. 읽기·쓰기는 try/catch로 감싼다. 저장 값이 아니면 분할 보기다.
- 넓은 화면(`(min-width: 62em)`)
  - `SegmentedControl`(접근성 이름 "보기 방식")을 템플릿·전체 화면 버튼 앞에 둔다. 전체 화면에서는 머리줄의 저장 버튼 앞에 둔다.
  - 두 칸은 `data-pane="editor"`·`data-pane="preview"` 상자에 넣는다. 숨길 때는 `display: none`이다.
    - 편집기를 지우지 않아 미리보기만 보다 돌아와도 되돌리기 기록·커서가 남는다.
  - 분할 보기
    - `SimpleGrid` 2칸이다.
    - 미리보기 칸은 세로 flex이고 `Paper`는 `flex: 1 1 0; min-height: 0; overflow: auto`다. 편집기 칸(도구 모음 + 글 상자)의 높이를 따라가고, 내용은 안에서 스크롤된다.
  - 혼자 보일 때: 1칸이고, 미리보기 높이는 편집기 글 상자와 같은 `60vh`(전체 화면 `calc(100vh - 140px)`)다.
  - 편집만: `useRenderPreview(debounced, false)`로 미리보기 요청을 멈춘다. 돌아오면 지금 본문으로 다시 요청한다.
- 좁은 화면: 편집·미리보기 탭 그대로이고, 미리보기 높이는 `60vh` 고정이다.
- 전체 화면 미리보기 높이는 편집기와 같은 `calc(100vh - 140px)`이고, 분할이면 편집기 칸에 맞춘다. 전에는 `calc(100vh - 100px)`로 달랐다.

## 그 밖
- `frontend/src/api/wiki.ts`: `useRenderPreview(markdown, enabled = true)`. 템플릿 화면은 그대로 부른다.
- `frontend/src/pages/TemplateNewPage.tsx`: 미리보기를 `mih="60vh"`에서 `h="60vh"`로 바꿨다.

## 테스트·도구·문서
- 화면 테스트 `WikiPages.test.tsx`: 넓은 화면 1건(`matchMedia`를 넓은 화면으로 바꿈).
  - 분할 보기가 처음 값이고 미리보기는 flex로 맞춘다.
  - 편집만이면 미리보기가 숨고 입력해도 render 요청이 없다.
  - 미리보기만이면 편집기가 숨고 미리보기는 `60vh`이며, 숨긴 편집기에 쓴 내용이 남는다.
  - 다시 열어도 미리보기만이다.
  - 화면 테스트는 109건이다.
- 브라우저 도구 `run.sh editorview`
  - 시험 데이터의 "Mermaid 7: 다이어그램 30개(성능)" 위키 수정 화면을 연다(저장하지 않음).
  - 분할 보기에서 두 칸의 아래 끝·높이가 같고, 미리보기가 안에서 스크롤되며, 문서 높이가 창의 3배 이하다.
  - 편집만·미리보기만에서 한 칸이 넓어지고, 다시 열어도 유지된다.
  - 전체 화면에서 분할 보기로 두 칸의 아래 끝이 같다.
- 문서
  - `runtime-architecture.md`(마크다운 위키 화면).
  - 회귀 F40, 브라우저 README.
  - B4 기준선(`04_verify/10_test/README.md`·`CLAUDE.md`).
  - 대장 R-056.
  - 앞 작업 31·32·34의 `이후 변경`.
