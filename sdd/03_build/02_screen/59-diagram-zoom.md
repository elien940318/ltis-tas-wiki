# 59. 다이어그램 크게 보기 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-057 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/59-diagram-zoom.md` |
| 검증 기록 | `04_verify/02_screen/59-diagram-zoom.md` |
| 작성일 | 2026-11-27 |

## 결과 요약
- 본문의 Mermaid 그림마다 그 위 오른쪽에 "크게 보기" 버튼이 있다. 버튼이나 그림을 누르면 전체 화면 창에서 크게 본다.
- 창에서는 확대·축소(50~400%, 25% 단위)·맞춤을 할 수 있고, Esc로 닫는다.

## 바뀐 파일
- `frontend/src/markdown/mermaid.ts`
  - 그린 그림(`.mermaid-diagram`, `role=img`, 말풍선 "누르면 크게 봅니다")과 버튼(`button.mermaid-zoom.no-print`, 접근성 이름 "다이어그램 크게 보기")을 `.mermaid-block`으로 감싸 코드 블록 자리에 넣는다.
  - 오류 안내는 그대로다.
- `frontend/src/markdown/MarkdownView.tsx`
  - 본문 요소의 `onClick`에서 누른 곳이 `.mermaid-zoom`이나 `.mermaid-diagram`이면 그 블록의 SVG를 `DiagramZoom`에 넘긴다.
- `frontend/src/markdown/DiagramZoom.tsx`(새)
  - Mantine `Modal fullScreen`이고 제목은 "다이어그램 크게 보기"다.
  - 넣는 방법: 콜백 ref에서 SVG를 `cloneNode(true)`한다. `height` 속성을 지우고 `width="100%"`, `max-width: none`, `height: auto`로 바꿔 `replaceChildren`으로 넣는다.
  - 그림을 감싼 요소의 너비를 `배율 × 100%`로 한다(창 안 스크롤). 열 때마다 100%에서 시작한다.
- `frontend/src/markdown/markdown.css`
  - `.mermaid-block`은 세로 flex다. 버튼은 `order: -1`로 그림 위 오른쪽(`align-self: flex-end`)에 둔다.
  - 그림에 `cursor: zoom-in`을 준다. 인쇄에서는 기존 `.no-print`로 숨는다.
- `frontend/src/markdown/exportHtml.ts`
  - `stripScreenOnly(root)`: `.mermaid-zoom`을 지우고, `aria-label`과 그림의 `title`을 지운다.
  - `downloadWikiHtml`이 이것을 쓴다(전에는 `aria-label`만 지웠다).

## 테스트·도구·문서
- 화면 테스트 111건
  - `MarkdownView.test.tsx` 1건: 버튼으로 창 열기, 본문과 다른 복제본(`width=100%`, `max-width: none`), 확대 두 번 150%·축소 125%·맞춤 100%, Esc 닫기, 그림 눌러 열기.
  - `exportHtml.test.ts` 1건: 버튼·접근성 이름·말풍선을 지우고, 그림·오류 안내·본문의 `no-print` 글은 남긴다.
- 브라우저 도구
  - `editorview`에 두 단계를 더했다. 보기 화면에서는 그린 그림마다 버튼이 있고, 창 맞춤 너비가 본문보다 크며, 150% 너비가 맞고, Esc로 닫힌다. 수정 화면 미리보기에서는 그림을 누르면 창이 열린다.
  - `markdown`의 HTML 저장에 `zoomButton`(파일에 `mermaid-zoom` 없음)을 더했다.
- 문서
  - `runtime-architecture.md`, 회귀 F41, 브라우저 README.
  - B4 기준선(`04_verify/10_test/README.md`·`CLAUDE.md`).
  - 대장 R-057.
  - 앞 작업 31·32의 `이후 변경`.
