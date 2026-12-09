# 69. 위키 보기 화면 코드 강조·diff 줄 색·복사 버튼 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-070 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/69-code-highlight.md` |
| 검증 기록 | `04_verify/02_screen/69-code-highlight.md` |
| 이후 변경 | `70-dark-mode`(어둡게 보기의 코드 강조·diff·복사 버튼 색, R-071) |
| 작성일 | 2026-12-09 |

## 결과 요약
- 위키 보기 화면과 편집기 미리보기의 코드 블록에 문법 강조가 생겼다(`MarkdownView`를 함께 쓴다).
  - 언어: Java, SQL, XML/HTML, JavaScript/TypeScript, JSON, YAML, Bash/Shell, Properties, Python
  - 별칭: `html`, `js`, `ts`, `yml`, `sh`, `shell` 등
- `diff` 블록은 `+` 줄 초록, `-` 줄 빨강, `@@` 줄 파랑 배경이다.
- 코드 블록 오른쪽 위에 언어 이름과 "복사" 버튼이 있다. 언어가 없는 블록에도 복사 버튼은 있다.
- 언어를 적지 않았거나 모르는 언어의 블록은 글자 그대로 둔다.
- HTML 저장 파일에는 강조와 색이 남고, 버튼과 언어 이름은 빠진다.
- 서버·새니타이저·DB는 바꾸지 않았다. 패키지 `highlight.js` 11.11.1을 더했다.

## 화면
- `package.json`·`package-lock.json`: `highlight.js` 11.11.1(2024-12-25 공개), 정확한 버전
- `markdown/highlight.ts`(새, `import()`로만 불러온다)
  - `highlight.js/lib/core`에 언어 10개를 등록했다. `shell`·`console`은 bash 별칭이다.
  - `highlightCodeBlocks(container)`: Mermaid가 아닌 `pre > code`마다 한 번 처리한다(`data-highlighted`).
    - 코드 글자를 `textContent`로 읽고, 서버가 붙인 끝 줄바꿈 하나를 뺀다.
    - 정한 언어: `hljs.highlight(…, { ignoreIllegals: true })`로 강조
    - `diff`: `diffLines`(줄마다 `diff-line diff-add|diff-del|diff-hunk`. 줄 끝 줄바꿈은 줄 안에 두어 복사한 글자가 원래와 같다)
    - 그 밖: 글자 그대로
    - `pre`에 `code-block` 클래스, 언어 이름 `.code-lang`, 복사 버튼 `.code-copy`(`aria-label="코드 복사"`)를 붙인다.
- `markdown/MarkdownView.tsx`
  - html이 바뀌면, Mermaid가 아닌 코드 블록이 있을 때 `import('./highlight')`
  - 복사 버튼은 감싼 요소의 클릭으로 받는다. `copyText`는 보안 컨텍스트면 `navigator.clipboard.writeText`, 아니면(https가 아닌 사내 주소) 임시 `textarea` + `execCommand('copy')`를 쓴다. 버튼 글자는 1.5초 동안 "복사됨"(실패하면 "복사 실패")이다.
- `markdown/markdown.css`
  - 강조 색(GitHub 밝은 테마 계열), diff 줄 배경, 버튼·언어 이름 위치
  - 블록 안 `code`는 `display: block`, 여백·배경 없음
- `markdown/exportHtml.ts`: `stripScreenOnly`가 `.code-copy`·`.code-lang`·`data-highlighted`를 뺀다. 내보내기 CSS에 같은 강조 색과 diff 줄 색을 넣었다.

## 테스트
- 화면 `markdown/highlight.test.ts`(새, 7건)
  - 강조 span, 별칭·언어, diff 줄(글자 보존), 언어 없음·모르는 언어·Mermaid
  - 한 번만 처리, HTML 글자는 글자로, 언어 이름 읽기
- `MarkdownView.test.tsx` 1건: 강조와 복사 버튼, 클립보드 글자
- `exportHtml.test.ts` 1건: 버튼·언어 이름은 빼고 강조와 CSS는 남김
- 브라우저 새 단계 `codehighlight`(5단계), README

## 문서
- `runtime-architecture.md`(마크다운 위키 "화면"), CLAUDE.md React 규칙(강조 HTML 예외)
- 회귀 F47, B4 기준선, 대장 R-070, 페르소나 검토 D3 ID 칸

## 겪은 문제
- 첫 실제 화면 캡처에서 두 가지가 어긋났다. 블록 안 `code`를 `display: block`, 여백·배경 없음으로 바꿔 고쳤다.
  - 첫 줄만 몇 픽셀 오른쪽으로 밀렸다. 공통 스타일이 블록 안 `code`에 인라인 코드용 여백을 준다.
  - diff 블록 위에 빈 줄이 생겼다. 인라인 `code` 안에 블록 줄이 들어갔기 때문이다.
- diff 줄을 블록으로 나눌 때 처음에는 줄바꿈 글자를 빠뜨렸다. 그러면 복사할 때 줄이 하나로 붙고 빈 줄은 높이가 0이 된다. 줄 끝 줄바꿈을 줄 안에 넣어 고쳤다.
- 브라우저 단계의 처음 기준(Java 키워드 3개 이상)이 틀렸다. highlight.js는 `int`를 타입으로, `true`를 리터럴로 분류한다. 키워드·타입 이름을 확인하는 기준으로 바꿨다.
