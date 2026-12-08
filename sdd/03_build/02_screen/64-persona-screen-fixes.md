# 64. 페르소나 검토의 화면 개선(임시 저장·접기 버튼·태그 자동완성·이미지 크게 보기) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-062, R-063, R-064, R-065 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/64-persona-screen-fixes.md` |
| 검증 기록 | `04_verify/02_screen/64-persona-screen-fixes.md` |
| 작성일 | 2026-12-08 |

## 결과 요약
- R-062: 위키 작성·수정·하위 글 화면에서 바뀐 내용을 이 브라우저에 임시 저장한다. 다시 열면 불러오기·버리기를 묻는다.
- R-063: 편집기 툴바에 "접기"(`<details>` 블록) 버튼이 생겼다.
- R-064: 태그 칸이 기존 태그를 문서 수와 함께 제안한다. 대소문자만 다른 태그는 기존 표기로 넣는다.
- R-065: 본문 이미지를 누르면 창에서 크게 본다.
- 서버(자바·렌더러·새니타이저·API)와 DB는 바꾸지 않았다.

## `frontend/src/markdown/wikiDraft.ts` (새 파일, R-062)
- `draftKey(회원 번호, 대상)`: `taswiki.draft.<회원>.wiki-<위키>` 또는 `taswiki.draft.<회원>.new-<공간>-<부모 또는 0>`
- `readDraft`: 형식이 깨졌거나 14일(`DRAFT_MAX_AGE_MS`)이 지났으면 지우고 `null`을 돌려준다.
- `writeDraft`, `removeDraft`: 저장소 예외는 삼킨다.
- `clearAllDrafts`: `taswiki.draft.`로 시작하는 키만 지운다(보기 방식 같은 다른 설정은 남김).
- 값: 제목·본문·태그·`uploads`(이번 편집에서 올리고 본문에 남은 임시 첨부 이름)·`baseRevision`·`savedAt`.
  - `uploads`를 함께 두는 이유: 임시 첨부는 저장 요청의 `uploads`에 넣어야 위키에 붙는다(32).
  - 서버의 임시 첨부 행은 올린 회원 것만 붙이고 만료가 없어, 같은 회원이 나중에 불러와 저장해도 붙는다(`MarkdownFileService.attach`).

## `frontend/src/pages/WikiEditPage.tsx` (`WikiForm`)
- 임시 저장(R-062)
  - 키는 `useMe()`의 회원 번호로 만든다. 회원 번호를 받기 전에는 임시 저장하지 않는다.
  - 처음 열 때 한 번 읽는다.
    - 처음 내용과 같으면 지운다.
    - 다르면 `pendingDraft`로 두고 안내를 띄운다(`Alert` 제목 "저장하지 않은 임시 저장본이 있습니다", 저장 시각, 불러오기·버리기).
    - 수정 화면에서 `baseRevision`이 다르면 덮어쓰기 경고 문구를 더한다.
  - 안내가 떠 있는 동안에는 임시 저장을 멈춘다. 열자마자 처음 내용이 옛 임시 저장본을 덮지 않게 하려는 것이다.
  - 제목·본문·태그가 바뀌면 1초(`DRAFT_DELAY_MS`) 뒤 저장한다. 처음 내용과 같아지면 지운다. 저장하면 버튼 줄 왼쪽에 "이 브라우저에 임시 저장함 HH:MM"을 보인다.
  - 화면을 떠날 때(언마운트)와 `pagehide`에서도 마지막 입력을 저장한다. 1초가 지나기 전에 메뉴로 떠나도 남게 하려는 것이다.
  - 저장에 성공하거나 "취소"를 누르면 지우고 `finished`를 세워, 떠날 때 다시 쓰지 않는다.
  - 저장이 409로 실패하면 임시 저장본을 그대로 둔다.
  - 불러오기는 제목·본문·태그와 `uploads.current`를 되살린다.
- 태그(R-064)
  - `useTags()`(`/api/tags`)를 문서 수 내림차순(같으면 이름순)으로 `TagsInput`의 `data`에 넣는다.
  - `limit` 10, `renderOption`으로 "N건"을 보인다. 안내 문구는 "입력 뒤 Enter (기존 태그를 제안합니다)"다.
  - `changeTags`: 대소문자를 무시하고 기존 표기로 바꾸며, 그렇게 겹친 태그는 하나만 남긴다.
- `dirty` 계산은 `sameContent`로 바꿨다(동작은 같음).

## `frontend/src/layout/AppLayout.tsx`
- 헤더 "로그아웃"이 `logout()` 전에 `clearAllDrafts()`를 부른다.
- 세션 만료로 로그인 화면에 가는 경우에는 지우지 않는다. 키에 회원 번호가 있어 다른 계정에는 보이지 않고, 14일 뒤 지워진다.

## `frontend/src/markdown/markdownCommands.ts`·`MarkdownEditor.tsx` (R-063)
- `detailsBlock`: `<details><summary>제목</summary>` + 빈 줄 + 선택한 글(없으면 "내용") + 빈 줄 + `</details>` + 빈 줄을 `insertBlock`으로 넣고 "제목"을 선택한다.
  - `</details>` 뒤의 빈 줄은 검증에서 발견해 더했다. HTML 블록은 빈 줄까지 이어지므로, 바로 다음 줄에 쓴 마크다운(첨부 이미지 등)이 그려지지 않고 글자로 남았다.
- 툴바 "접기"(title·aria-label "접기 블록")는 "다이어그램"과 "가로줄" 사이에 둔다.

## `frontend/src/markdown/DiagramZoom.tsx`·`MarkdownView.tsx`·`markdown.css` (R-065)
- `ImageZoom`
  - 전체 화면 `Modal` "이미지 크게 보기"에 `<img src alt>`를 JSX로 만든다(서버 HTML을 다시 넣지 않음).
  - 너비는 원본 너비 × 배율 px다. 처음 배율은 `fitScale(원본 너비, 창 너비 − 48)`이고 1을 넘지 않는다. 높이는 맞추지 않는다.
  - 버튼: 축소·맞춤·원본·확대. 25% 단위로 움직이고 범위는 10~400%다. 배율은 "원본의 N%"로 보인다(`data-testid="image-zoom-scale"`).
- `MarkdownView.onClick`
  - 누른 대상이 `img`이고 링크(`a`)나 다이어그램 블록 안이 아니면 창을 연다.
  - 원본 너비는 `naturalWidth`다. 아직 받지 못했으면 보이는 너비를 쓴다.
  - 보기 화면과 편집 화면 미리보기 모두 이 컴포넌트를 쓴다.
- `markdown.css`: `.markdown-body img:not(a img) { cursor: zoom-in; }`

## 테스트
- 단위
  - `wikiDraft.test.ts`(새 파일, 4건): 키, 저장·읽기·지우기·다른 회원, 만료·깨진 형식, 전체 지우기
  - `markdownCommands.test.ts`: 접기 1건
- `MarkdownView.test.tsx` 2건
  - 이미지 누르기 → 창(49% = 976px), 확대 50%, 원본 2000px, 축소 75%, 맞춤, Esc. 링크 이미지는 열지 않음
  - 작은 이미지는 100%
- `WikiPages.test.tsx` 4건(`/api/tags` 흉내 추가, 끝날 때 `localStorage` 비움)
  - 쓰다 나감 → 다시 열면 안내 → 불러오기 → 저장하면 지움
  - 리비전 경고·버리기·다른 회원 것 유지
  - 새 글 취소하면 지움
  - 태그 `sr`→`SR`·제안 "체납 4건" 고르기
- 브라우저: `99_toolchain/browser/csrf-check.js`에 `persona64` 단계, README에 사용법

## 문서
- `runtime-architecture.md`(마크다운 위키 화면), 회귀 F43, 브라우저 README, B4 기준선(CLAUDE.md, `04_verify/10_test/README.md`)
- 대장(R-062~R-065 등록·완료), 페르소나 검토 문서의 대장 ID 칸(O4·A6·A11 기각)

## 겪은 문제
- 처음 앱 빌드가 실패했다(`npm run build`의 `tsc`). 원인은 `MarkdownView.test.tsx`의 `img.src`였다(`getByRole`은 `HTMLElement`를 돌려준다). sed로 테스트를 고친 뒤 타입 검사를 다시 하지 않아서 생겼다. `as HTMLImageElement`를 붙여 고쳤다.
- Mantine `Alert`는 제목을 `aria-labelledby`로 이어서 `aria-label`이 이름이 되지 않는다. 테스트는 제목으로 찾는다.
