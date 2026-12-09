# 68. 위키 편집기: 엑셀·HTML 표 붙여 넣기를 마크다운 표로 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-069 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/68-table-paste.md` |
| 검증 기록 | `04_verify/02_screen/68-table-paste.md` |
| 작성일 | 2026-12-09 |

## 결과 요약
- 마크다운 편집기(위키 작성·수정, 템플릿 작성)에 표를 붙여 넣으면 마크다운 표로 바뀐다.
  - 엑셀처럼 탭으로 나뉜 여러 줄, 또는 웹 페이지의 HTML 표만 복사한 경우
  - 첫 줄이 머리글이다. 칸 안의 `|`는 `\|`, 줄바꿈은 `<br>`이 된다.
- 바꾸면 알림 "표를 마크다운 표로 바꿨습니다. 원래 글자로 되돌리려면 Ctrl+Z를 누르세요."가 뜬다. Ctrl+Z 한 번이면 원래 텍스트가 남는다.
- 엑셀 복사처럼 그림과 표 글자가 함께 오면 그림을 올리지 않고 표로 바꾼다. 전에는 그림 첨부로 올라갈 수 있었다. 그림만 붙여 넣으면 전처럼 올린다.
- 서버·DB·패키지는 바꾸지 않았다.

## 화면
- `markdown/tablePaste.ts`(새, 순수 함수)
  - `tableFromClipboard(html, text)`: HTML 표를 먼저, 없으면 탭 텍스트. 표가 아니면 `null`
  - `rowsFromTsv`
    - 엑셀 따옴표 규칙: 감싼 칸 안의 탭·줄바꿈은 그대로, `""`는 `"` 하나
    - 끝의 빈 줄은 뺀다.
    - 줄 2개 이상, 모든 줄의 칸 수가 같고 2칸 이상일 때만 표로 본다.
  - `rowsFromHtml`
    - `DOMParser`로 읽는다. 스크립트를 실행하지 않고 그림도 불러오지 않는다.
    - `style`·`script`를 빼고, 본문 글자가 그 표의 글자와 같을 때만 쓴다. 표가 하나이고 중첩이 없어야 한다.
    - `<br>`·블록 경계는 줄바꿈, `colspan`은 빈 칸으로 채운다.
  - `toMarkdownTable`: 칸 수를 가장 긴 줄에 맞추고, 칸 줄마다 앞뒤 공백을 정리한다.
  - `inCodeBlock`: 커서가 열린 울타리 코드 블록(```` ``` ````·`~~~`) 안인지
- `markdown/MarkdownEditor.tsx`: 붙여 넣기 처리기의 맨 앞에 `pasteTable`
  - 코드 블록 안이 아니고 표면, 원래 텍스트를 넣는 변경과 그 범위를 `insertBlock`(앞뒤 빈 줄 맞춤)으로 표로 바꾸는 변경을 따로 보낸다. 두 변경 모두 `userEvent: 'input.paste'`다.
  - 실행 취소 기록은 `input.type`·`delete` 변경만 앞 변경과 묶는다(`@codemirror/commands`의 `joinableUserEvent`). 그래서 Ctrl+Z 한 번에 표로 바꾸기만 되돌아간다.
  - 그다음은 지금처럼 파일 업로드, CodeMirror 기본 붙여 넣기 순서다.

## 테스트
- 화면 `markdown/tablePaste.test.ts`(새, 8건)
  - 엑셀 탭 텍스트, 따옴표 칸, 표가 아닌 탭 텍스트, 이스케이프
  - HTML 표: `th`·`br`·`p`·`colspan`, 표 밖 글·여러 표·중첩은 null, 스크립트를 실행하지 않음
  - 코드 블록 판정
- 브라우저 새 단계 `tablepaste`(6단계): 새 위키 작성 화면에 클립보드 데이터를 실은 붙여 넣기 사건을 보낸다. README에 사용법을 적었다.

## 문서
- `runtime-architecture.md`(마크다운 위키 "화면"), 회귀 F46, B4 기준선(CLAUDE.md, `04_verify/10_test/README.md`)
- 대장 R-069, 페르소나 검토 D6·O7의 대장 ID 칸
