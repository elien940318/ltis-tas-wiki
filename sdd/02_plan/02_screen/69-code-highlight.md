# 69. 위키 보기 화면 코드 강조·diff 줄 색·복사 버튼 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-070 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 10단계 뒤 기능 보강(페르소나 검토 D3, 사용자 요구 2026-12-09) |
| 상태 | 완료 (2026-12-09) |
| 선행 작업 | `31-markdown-wiki-screens`(본문 표시 `MarkdownView`), `32-markdown-wiki-extras`(HTML 내보내기) |
| 작성일 | 2026-12-09 |
| 구현 기록 | `03_build/02_screen/69-code-highlight.md` |
| 검증 기록 | `04_verify/02_screen/69-code-highlight.md` |
| 이후 변경 | `70-dark-mode`(어둡게 보기의 코드 강조·diff·복사 버튼 색, R-071) |

## 사용자 요구와 결정 (2026-12-09)
- 페르소나 검토 D3: 보기 화면의 코드 블록에 문법 강조가 없다(편집기에서만 된다). Java·SQL·XML 수정 내역을 읽기 어렵다.
- 시안(scratchpad `d3mock/d3-mock.png`, highlight.js로 그린 지금·적용 후 비교)을 보고 사용자가 "이대로 진행하자"고 정했다.
  1. 강조 언어: Java, SQL, XML/HTML, JavaScript/TypeScript, JSON, YAML, Bash/Shell, Properties, Python, diff
  2. 언어를 적지 않은 블록은 자동 감지하지 않고 그대로 둔다.
  3. 코드 블록 오른쪽 위에 언어 이름과 "복사" 버튼(언어가 없는 블록에도 복사 버튼). 줄 번호는 넣지 않는다.
  4. `diff`: `+` 줄 초록 배경, `-` 줄 빨간 배경, `@@` 줄 파란 배경. diff 안의 코드는 강조하지 않는다.
  5. 색은 GitHub 밝은 테마 계열(앱에 다크 모드가 없다).

## 지금 구조 (조사)
- 서버 렌더러(flexmark)는 코드 블록을 `<pre><code class="language-java">`로 내보내고, 새니타이저는 `language-*` 클래스만 허용한다. 보기 화면은 그대로 글자로 보인다(강조 span 0개, 페르소나 검토에서 측정).
- `MarkdownView.tsx`가 서버 html을 넣은 뒤 Mermaid 블록을 그 자리에서 그림으로 바꾼다(`import('./mermaid')`). 편집기 미리보기도 같은 컴포넌트를 쓴다.
- HTML 내보내기(`exportHtml.ts`)는 화면 본문을 복제하고, 화면 전용 요소를 뺀 뒤 자체 CSS를 붙인다.

## 방식
- 서버·새니타이저·원문은 바꾸지 않는다. 화면이 그린 뒤 강조를 입힌다.
- 새 파일 `markdown/highlight.ts`(코드 블록이 있을 때만 `import()`로 불러온다)
  - `highlight.js/lib/core`에 위 언어만 등록한다. 별칭: `html`→xml, `sh`·`shell`→bash, `js`→javascript, `ts`→typescript, `yml`→yaml
  - `highlightCodeBlocks(container)`: Mermaid가 아닌 `pre > code`마다 한 번(표시 속성)
    - 등록한 언어: `hljs.highlight(글자, { ignoreIllegals: true })`의 결과를 코드 요소에 넣는다. highlight.js는 글자를 이스케이프하고 강조 `<span>`만 붙인다.
    - `diff`: 줄마다 `<span class="diff-line diff-add|diff-del|diff-hunk">`(글자는 이스케이프)
    - 언어가 없거나 모르는 언어: 글자 그대로
    - 블록에 언어 이름(`.code-lang`)과 "복사" 버튼(`.code-copy`)을 붙인다.
  - 이 결과는 서버가 새니타이즈한 html이 아니라 화면이 만든 값이다. 코드 글자를 `textContent`로 읽어 highlight.js(이스케이프)로만 만든다. 이 예외를 주석과 `runtime-architecture.md`에 적는다.
- `MarkdownView.tsx`
  - html이 바뀌면 `pre > code`가 있을 때 `import('./highlight')`를 부른다(Mermaid와 같은 방식).
  - 복사 버튼은 감싼 요소의 클릭으로 받는다. `navigator.clipboard.writeText`, 쓸 수 없으면(https가 아닌 사내 주소) 임시 `textarea` + `execCommand('copy')`. 버튼 글자를 잠시 "복사됨"으로 바꾼다.
- `markdown.css`: 강조 색, diff 줄 배경, 버튼·언어 이름 위치
- `exportHtml.ts`: 복사 버튼·언어 이름은 화면 전용이라 뺀다(`stripScreenOnly`). 강조 색·diff 줄 색을 내보내기 CSS에 넣는다.
- 패키지: `highlight.js` 11.11.1(2024-12 공개, 2주 넘음), 정확한 버전, `package-lock.json` 커밋

## 범위
- 화면: `package.json`·`package-lock.json`, `markdown/highlight.ts`(새), `markdown/MarkdownView.tsx`, `markdown/markdown.css`, `markdown/exportHtml.ts`
- 테스트
  - 화면 단위 `markdown/highlight.test.ts`(새): 언어별 강조, 별칭, diff 줄, 언어 없음·모르는 언어는 그대로, Mermaid 제외, 두 번 불러도 한 번, `<script>` 글자는 글자로
  - `MarkdownView.test.tsx`: 복사 버튼을 누르면 코드 글자가 클립보드로
  - `exportHtml.test.ts`: 화면 전용 버튼·언어 이름을 뺌
  - 브라우저 새 단계 `codehighlight`: 실제 보기 화면에서 Java·SQL 강조, diff 줄 배경색, 언어 없는 블록 그대로, 복사 버튼, HTML 내보내기 파일에 강조가 남고 버튼은 없음
- 문서: `runtime-architecture.md`(마크다운 위키 "화면"), 회귀 F47, 브라우저 README, B4 기준선, 대장, 페르소나 검토 D3 ID 칸

## 회귀 범위
- 기본: B1·B2·B4
- 새 항목: F47(`codehighlight`)
- 영향: 본문 표시(Mermaid·이미지 크게 보기)와 내보내기 → F19(`markdown`), `editorview`(미리보기)
- 서버를 바꾸지 않아 F20 등 서버 시험은 제외한다.

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-070-AC1 | 보기 화면에서 정한 언어의 코드 블록이 색으로 강조된다(별칭 포함). 언어가 없거나 모르는 언어는 그대로다 | 화면 단위 테스트, 브라우저 `codehighlight` |
| R-070-AC2 | `diff` 블록의 `+`·`-`·`@@` 줄에 초록·빨강·파랑 배경 | 화면 단위 테스트, 브라우저 `codehighlight` |
| R-070-AC3 | 코드 블록마다 "복사" 버튼이 있고 누르면 코드 글자가 클립보드로 간다. 언어가 있으면 언어 이름이 보인다 | 화면 단위 테스트, 브라우저 `codehighlight` |
| R-070-AC4 | 코드 안의 HTML 글자(`<script>` 등)는 글자로만 보인다 | 화면 단위 테스트 |
| R-070-AC5 | HTML 내보내기 파일에 강조 색이 남고 복사 버튼은 없다 | 화면 단위 테스트, 브라우저 `codehighlight` |
| 회귀 | B4 실패 0, `codehighlight`·`markdown`·`editorview` FAIL 0 | B4, 브라우저 |

## 실행 체크리스트
- [x] 조사·결정(사용자)·대장 등록
- [x] 패키지 추가와 강조 모듈·단위 테스트
- [x] 보기 화면·CSS·내보내기 연결과 테스트
- [x] 브라우저 단계 `codehighlight`
- [x] 검증(B4, 앱 기동, `codehighlight`·`markdown`·`editorview`)
- [x] 문서·대장·커밋·푸시

## 진행 메모
- 2026-12-09: 계획 작성. 구현·검증 완료(구현·검증 기록 참고). 실제 화면 캡처로 첫 줄 밀림·diff 위 빈 줄을 찾아 블록 안 `code`를 블록 요소로 바꿨다. 서버가 붙인 코드 끝 줄바꿈 하나는 빼고 강조한다(복사한 글자에도 끝 줄바꿈 없음).
