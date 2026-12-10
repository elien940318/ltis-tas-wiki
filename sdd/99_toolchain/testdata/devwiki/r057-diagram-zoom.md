<!--
title: [개선 보고서] R-057 다이어그램 크게 보기
tags: 개선보고서, R-057, mermaid, 화면
by: t04.dev
stage: s12
req: R-057
summary: 본문 Mermaid 그림마다 크게 보기 버튼, 창 너비에 맞춘 그림과 확대·축소·Esc
-->
# [개선 보고서] R-057 다이어그램 크게 보기

| 항목 | 내용 |
|---|---|
| 요구사항 | R-057 (2026-11-27) |
| 작업 기록 | `sdd/02_plan/02_screen/59-diagram-zoom.md` |
| 커밋 | `fe63d5b` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- R-056에서 나중으로 미룬 대안 3번(다이어그램 크게 보기)을 진행한다("3번도 해줘").

### 분석
- 큰 순서도·시퀀스 다이어그램은 본문 너비로 줄어 글자를 읽기 어렵다.
- 그림을 문자열로 다시 넣으면 새니타이즈를 거치지 않은 HTML이 되므로, **화면에 이미 그린 SVG 요소를 복제**해 창에 넣는다.
- 인쇄·HTML 저장 파일에는 버튼이 없어야 한다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 독자는 **복잡한 다이어그램을 크게 키워** 글자를 읽고 싶다.

### 증상과 재현
1. 기능 시험 → "Mermaid 1: 흐름·순서·상태"를 연다.
2. 개선 전: 그림이 본문 너비에 맞춰 줄어 작은 글자를 읽을 방법이 없었다(브라우저 확대는 화면 전체가 커짐).

{{shot:diagram-zoom|개선 후: 그림 오른쪽 위 "크게 보기"를 누르면 창에 맞춘 그림, 확대·축소·맞춤}}

### 흐름
```mermaid
sequenceDiagram
  participant U as 독자
  participant V as MarkdownView
  participant M as mermaid.ts
  participant Z as DiagramZoom
  M->>V: 그림마다 .mermaid-block + "크게 보기" 버튼(no-print)
  U->>V: 버튼 또는 그림 누름
  V->>V: closest('.mermaid-block')의 svg 찾기
  V->>Z: svg 요소 전달
  Z->>Z: cloneNode로 복제, 창 너비에 맞춤
  U->>Z: 확대/축소/맞춤, Esc
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 본문의 다이어그램마다 크게 보기 버튼이 있고, 버튼이나 그림을 누르면 창 너비에 맞춘 그림이 뜬다 | 화면 테스트, 브라우저 `markdown` |
| AC2 | 확대·축소·맞춤과 Esc 닫기가 된다 | 브라우저 `editorview` |
| AC3 | HTML 저장 파일과 인쇄에는 버튼이 없다 | `exportHtml.test.ts` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 크게 보기
1. "Mermaid 1"을 열고 첫 그림의 "크게 보기"를 누른다.
- 기대 결과: 창이 열리고 배율이 표시된다. 확대 두 번이면 150%.
2. Esc.
- 기대 결과: 창이 닫힌다.

### TC2. 편집기 미리보기
1. 같은 문서 수정 화면의 미리보기에서 그림을 누른다.
- 기대 결과: 같은 창이 열린다.

### TC3. HTML 저장
1. 보기 화면 → HTML 저장.
- 기대 결과: 저장 파일에 "크게 보기" 글자가 없다.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `markdown/DiagramZoom.tsx`(새), `MarkdownView.tsx`, `mermaid.ts`, `exportHtml.ts`, `markdown.css`

### 전후 비교 (TypeScript)
```diff
  // mermaid.ts: 그린 그림을 감싸고 버튼을 단다
- pre.replaceWith(figure);
+ const zoom = document.createElement('button');
+ zoom.type = 'button';
+ zoom.className = 'mermaid-zoom no-print';
+ zoom.textContent = '크게 보기';
+ zoom.setAttribute('aria-label', '다이어그램 크게 보기');
+ const block = document.createElement('div');
+ block.className = 'mermaid-block';
+ block.append(figure, zoom);
+ pre.replaceWith(block);
```
```diff
  // MarkdownView.tsx: 본문은 서버 html이라 감싼 요소에서 누름을 받는다
- <div ref={ref} aria-label={label} dangerouslySetInnerHTML={{ __html: html }} />
+ <div ref={ref} aria-label={label} onClick={onClick} dangerouslySetInnerHTML={{ __html: html }} />
+ <DiagramZoom svg={zoomed} onClose={() => setZoomed(null)} />
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음.
- 성공 지표: 다이어그램 30개 문서에서도 버튼 30개가 붙고 페이지 오류 0(브라우저 `markdown`), 창 열기까지 체감 지연 없음.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(위키 보기) | 다이어그램 크게 보기 버튼과 창 | 반영 |
| 사용자 매뉴얼 "다이어그램(Mermaid)" | 크게 보기 안내 | 반영(기본공간 08번 문서) |
