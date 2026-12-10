<!--
title: [개선 보고서] R-016 자체 위키 태그 대신 마크다운으로 위키 작성
tags: 개선보고서, R-016, 8단계, 마크다운, 보안, 편집기
by: admin
stage: s08
req: R-016
summary: flexmark(GFM·알림·각주) + OWASP 새니타이저, CodeMirror 6 편집기·미리보기·Mermaid, 원문 보존, 문서 형식 컬럼 V3
-->
# [개선 보고서] R-016 자체 위키 태그 대신 마크다운으로 위키 작성

| 항목 | 내용 |
|---|---|
| 요구사항 | R-016 (2026-11-25, 사용자 요청 3) |
| 단계 | 8단계(9단계 47에서 옛 경로 삭제) |
| 커밋 | `a2d3409` 외 작업 30~32, 47 |
| 작업 기록 | `sdd/*/01_feature/30-markdown-engine.md`, `02_screen/31-…`, `32-…` |

## 1. 개선 (개발 배경 및 목적)
### 개요
"자체 위키 태그를 제거하고 마크다운 방식의 위키 작성 기능 제공" 요청이다.
### 원인
- 옛 태그는 표준이 아니고, 옛 파서가 만든 HTML을 이스케이프 없이 저장·출력했다(XSS).
- 화면 편집기(WYSIWYG)는 원문을 다시 써서 리비전 비교에 표기 차이만 쌓인다 → **원문 보존 우선**(2026-11-24 사용자 결정), 원문 편집기 CodeMirror 6.

## 2. 사용자 스토리 및 상세 요구사항
- 작성자로서, 툴바와 단축키로 마크다운을 쓰고 옆 미리보기로 결과를 확인하고 싶다.
- Mermaid 다이어그램(보안 수준 strict)을 쓰고 싶다.
- 서버는 원문을 고치지 않고 저장하고, 화면에는 새니타이즈한 HTML만 넣는다.

```mermaid
sequenceDiagram
  participant E as 편집기(CodeMirror)
  participant A as API
  participant R as MarkdownRenderer
  E->>A: POST /api/markdown/render (미리보기)
  A->>R: render(원문)
  R-->>A: sanitize(HTML), 제목·링크·각주
  A-->>E: html
  E->>A: POST /api/spaces/{공간}/wikis (저장)
  A->>A: 원문 + HTML + 제목·링크·태그 행 저장(한 트랜잭션)
```

{{shot:editor-split|위키 편집기의 분할 보기(왼쪽 원문, 오른쪽 서버 렌더링 미리보기)}}

## 3. 수용 기준
- 표·취소선·작업 목록·자동 링크·각주·알림 블록 5종·Mermaid가 그려진다.
- 허용 목록 밖 태그·속성(`script`, `on*`, `javascript:`)은 제거된다.
- 수정은 리비전 충돌을 검사한다(편집 시작 리비전과 다르면 409).

## 4. 검증 시나리오
### 4-1 작성
1. 새 위키 → 툴바로 표·코드 블록 넣기 → 미리보기 확인 → 저장 → 보기 화면이 같다.
### 4-2 보안
1. `[x](javascript:alert(1))`, `<img onerror>` → 보기에서 제거.
### 4-3 충돌
1. 두 창에서 같은 위키 수정 → 뒤에 저장한 쪽이 409 안내.
- 기능 시험 공간의 "GFM 기능 모음", "HTML·스크립트 시도", "Mermaid 1·7" 문서.

## 5. 기능 명세 및 설계
**개선 후** (`MarkdownRenderer`)
```java
List<Extension> extensions = Arrays.<Extension>asList(TablesExtension.create(), StrikethroughExtension.create(),
        TaskListExtension.create(), AutolinkExtension.create(), FootnoteExtension.create());
...
Document document = parser.parse(source);
convertAlerts(document);
String html = MarkdownHtmlPolicy.sanitize(renderer.render(document));
```
**개선 후** (`V3__wiki_format.sql`)
```sql
ALTER TABLE WE_WIKI
  ADD COLUMN WE_WIKI_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER' COMMENT '문서 형식 : GLIDER(옛 위키 태그), MARKDOWN' AFTER WE_WIKI_MARKUP;
```
- `WE_WIKI_FORMAT`은 자체 ORM 엔티티(`WeWiki`)에 넣지 않고 `MarkdownWiki.xml`에서만 다룬다(ORM이 모든 컬럼을 덮어씀).

## 6. 성능 목표 및 성공 지표
- 렌더링은 저장·미리보기 때만, 보기는 저장된 HTML. 편집기·mermaid는 그 화면에서만 불러온다.
- 원문 최대 200,000자, 기능 시험 공간의 "긴 문서" 사례로 확인.

## 7. 관련 산출물
- 사용 안내(기본공간) 마크다운 문서, `runtime-architecture.md`, `MarkdownRendererTest`
