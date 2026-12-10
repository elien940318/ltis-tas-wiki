<!--
title: [개선 보고서] R-070 보기 화면 코드 문법 강조·diff 줄 색·복사 버튼
tags: 개선보고서, R-070, 코드강조, 화면
by: admin
stage: s12
req: R-070
summary: highlight.js로 언어 10종 강조, diff +·-·@@ 줄 배경, 언어 이름과 복사 버튼. 코드 화면에서만 불러옴
-->
# [개선 보고서] R-070 보기 화면 코드 문법 강조·diff 줄 색·복사 버튼

| 항목 | 내용 |
|---|---|
| 요구사항 | R-070 (2026-12-09, 페르소나 검토 D3) |
| 작업 기록 | `sdd/02_plan/02_screen/69-code-highlight.md` |
| 커밋 | `de2dbef` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 페르소나 검토 D3: "보기 화면의 코드 블록에 문법 강조가 없다(편집기에서만 된다). Java·SQL·XML 수정 내역을 읽기 어렵다."
- 시안(지금·적용 후 비교)을 보고 사용자 결정: "이대로 진행하자."
  1. 강조 언어: Java, SQL, XML/HTML, JavaScript/TypeScript, JSON, YAML, Bash/Shell, Properties, Python, diff
  2. 언어를 적지 않은 블록은 자동 감지하지 않는다.
  3. 오른쪽 위에 언어 이름과 **복사** 버튼. 줄 번호는 넣지 않는다.
  4. `diff`: `+` 초록, `-` 빨강, `@@` 파랑 배경.

### 분석
- 위키 HTML은 서버가 새니타이즈한 값만 넣는 것이 규칙이다(R-016). 강조 결과를 넣는 것은 예외가 되므로, **코드 글자를 `textContent`로 읽어 highlight.js가 이스케이프한 결과만** 넣는다. 코드 안의 `<script>`는 글자로만 보인다.
- highlight.js는 크므로 **코드 블록이 있는 문서에서만** `import()`로 불러온다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 개발자는 **SR 변경 내역의 Java·SQL 코드와 diff를 색으로 구분해** 빨리 읽고, 버튼으로 복사하고 싶다.

### 증상과 재현
1. 기능 시험 → "코드 강조 Java"를 연다.
2. 개선 전: 모든 코드가 한 가지 색이었다. 복사하려면 마우스로 끌어 골라야 했다.

{{shot:code-java|개선 후: Java 코드 블록의 키워드·문자열·주석 색, 오른쪽 위 언어 이름과 복사 버튼}}

### 흐름
```mermaid
sequenceDiagram
  participant V as MarkdownView
  participant H as highlight.ts(import)
  V->>V: 서버 html 넣기(새니타이즈됨)
  V->>V: pre code 있나?
  V->>H: 있을 때만 import()
  H->>H: textContent 읽기 → hljs.highlight(언어)
  H->>V: 이스케이프된 강조 html을 그 code 요소에
  V->>V: 언어 이름·복사 버튼(no-print)
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 정한 언어의 코드 블록이 색으로 강조된다(별칭 포함). 언어가 없거나 모르는 언어는 그대로 | `highlight.test.ts`, 브라우저 `codehighlight` |
| AC2 | `diff` 블록의 `+`·`-`·`@@` 줄에 초록·빨강·파랑 배경 | 브라우저 `codehighlight` |
| AC3 | 코드 블록마다 복사 버튼, 누르면 코드 글자가 클립보드로 | 화면 테스트 |
| AC4 | 코드 안의 HTML 글자(`<script>` 등)는 글자로만 보인다 | 화면 테스트 |
| AC5 | HTML 내보내기에 강조 색이 남고 복사 버튼은 없다 | `exportHtml.test.ts` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 언어 강조
1. "코드 강조 Java", "코드 강조 SQL"을 연다.
- 기대 결과: 키워드 색, 오른쪽 위 `java`·`sql`.

### TC2. diff
1. "코드 강조 diff"를 연다.
- 기대 결과: `+` 초록, `-` 빨강, `@@` 파랑 줄.

### TC3. 복사
1. 복사 버튼을 누르고 메모장에 붙여 넣는다.
- 기대 결과: 코드 글자 그대로(강조 태그 없음).

### TC4. 강조하지 않는 경우
1. 언어 없는 블록, `go` 블록.
- 기대 결과: 색 없음, 복사 버튼은 있음.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `markdown/highlight.ts`(새), `MarkdownView.tsx`, `exportHtml.ts`, `markdown.css`, `package.json`(highlight.js 고정 버전)

### 핵심 코드 (TypeScript)
```ts
// 서버 html(새니타이즈됨)의 코드 글자를 textContent로 읽어 highlight.js로 강조한 값을 그 코드 요소에 넣는다.
// 이것이 MarkdownView 밖에서 HTML을 넣는 유일한 예외다(CLAUDE.md React 규칙).
import hljs from 'highlight.js/lib/core';
import java from 'highlight.js/lib/languages/java';
import sql from 'highlight.js/lib/languages/sql';
// … xml, javascript, typescript, json, yaml, bash, properties, python
hljs.registerLanguage('java', java);
hljs.registerAliases(['shell', 'console'], { languageName: 'bash' });
```
```diff
  // MarkdownView.tsx
+ // 69: 코드 블록 강조·복사 버튼(R-070). 코드 블록이 있을 때만 highlight.js를 불러온다
+ if (!container || !container.querySelector('pre > code:not(.language-mermaid)')) return;
+ void import('./highlight').then(({ highlightCodeBlocks }) => {
+   if (!cancelled) highlightCodeBlocks(container);
+ });
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음.
- 목표: 코드 블록이 없는 문서는 highlight.js를 받지 않는다(첫 화면 크기 그대로). 코드 2,000줄 문서도 강조 뒤 화면이 멈추지 않는다.
- 성공 지표: 코드 없는 문서의 네트워크 요청에 highlight 청크 0건(빌드 결과에서 별도 청크로 분리 확인).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 개발 규칙(CLAUDE.md React 규칙) | 코드 강조 예외 명시 | 반영 |
| 런타임 구조 "마크다운 위키" | 강조 방식·불러오기 | 반영(`runtime-architecture.md`) |
| 사용자 매뉴얼 "코드 블록과 문법 강조" | 언어 목록·복사·diff | 반영(기본공간 07번 문서) |
