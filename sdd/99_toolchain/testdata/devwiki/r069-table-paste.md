<!--
title: [개선 보고서] R-069 엑셀·HTML 표 붙여 넣기를 마크다운 표로
tags: 개선보고서, R-069, 편집기, 표
by: t04.dev
stage: s12
req: R-069
summary: 표일 때만 자동 변환, Ctrl+Z로 원문, 첫 줄 머리글, 칸 안 | 와 줄바꿈 처리
-->
# [개선 보고서] R-069 엑셀·HTML 표 붙여 넣기를 마크다운 표로

| 항목 | 내용 |
|---|---|
| 요구사항 | R-069 (2026-12-09, 페르소나 검토 D6·O7) |
| 작업 기록 | `sdd/02_plan/02_screen/68-table-paste.md` |
| 커밋 | `2ed117d` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 페르소나 검토 D6: "엑셀·웹 페이지의 표를 붙여 넣으면 마크다운 표로 바꿔 달라." O7(표 편집이 불편함)도 대부분 이것으로 해결된다.
- 사용자 결정("그대로 진행해줘")
  1. 붙여 넣은 것이 **표일 때만** 바꾼다(탭으로 나뉜 텍스트, HTML 표). 일반 글은 그대로.
  2. 바로 **Ctrl+Z**를 누르면 원래 텍스트로 돌아간다.
  3. 첫 줄을 머리글로 쓴다.
  4. 칸 안의 `|`는 `\|`로, 줄바꿈은 `<br>`로 바꾼다.

### 분석
- 엑셀은 클립보드에 탭 텍스트·HTML·**그림**을 함께 넣는다. 그림이 있으면 기존 동작(그림 업로드)이 먼저 일어나 표 대신 그림이 올라갔다. → 표 글자가 있으면 업로드하지 않는다.
- 탭 들여쓰기 코드를 표로 오인하지 않게 "2줄 이상, 모든 줄의 칸 수가 같고 2칸 이상"일 때만 표로 본다. 코드 블록 안에서는 바꾸지 않는다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 작성자는 **엑셀로 정리한 시험 결과표를 복사해 그대로** 위키 표로 만들고 싶다.

### 증상과 재현
1. 엑셀에서 SR 목록 4줄을 복사해 새 위키 본문에 붙여 넣는다.
2. 개선 전: 탭이 섞인 글자 덩어리(또는 엑셀이 함께 넣은 그림 파일)가 들어갔다.

{{shot:table-paste|개선 후: 탭 텍스트를 붙여 넣자 마크다운 표로 바뀌고 오른쪽 미리보기에 표, 위에 Ctrl+Z 안내}}

### 흐름
```mermaid
flowchart TD
  P[붙여 넣기] --> C{코드 블록 안?}
  C -->|예| N[그대로]
  C -->|아니오| H{HTML이 표만?}
  H -->|예| T[마크다운 표]
  H -->|아니오| S{"탭 텍스트가 2줄 이상·칸 수 같음?"}
  S -->|예| T
  S -->|아니오| I{그림만?}
  I -->|예| U[그림 업로드 기존 동작]
  I -->|아니오| N
  T --> Z["안내: Ctrl+Z면 원문"]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 탭으로 나뉜 여러 줄을 붙여 넣으면 첫 줄이 머리글인 표가 들어가고 미리보기에 표가 보인다 | `tablePaste.test.ts`, 브라우저 `tablepaste` |
| AC2 | HTML 표만 복사해 붙여 넣으면 표로 바뀐다. 표 밖 글이 섞이면 바꾸지 않는다 | 브라우저 `tablepaste` |
| AC3 | 바꾼 직후 Ctrl+Z 한 번이면 원래 텍스트가 남는다 | 브라우저 `tablepaste` |
| AC4 | 일반 글·한 줄 탭 글·칸 수가 다른 탭 글·코드 블록 안은 바꾸지 않는다 | 단위 테스트 |
| AC5 | 그림과 표 글자가 함께 있으면 업로드하지 않고 표로 바꾼다. 그림만 있으면 업로드한다 | 브라우저 `tablepaste`·`markdown` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 엑셀 표
1. 기능 시험 → "표 붙여 넣기 연습 1"의 코드 블록 **복사** 버튼을 누른다.
2. 새 위키 본문에 붙여 넣는다.
- 기대 결과: `| 번호 | 시험 항목 | … |` 표, 미리보기 표.

### TC2. 되돌리기
1. TC1 직후 Ctrl+Z.
- 기대 결과: 탭 텍스트 원문.

### TC3. 칸 안 특수 문자
1. `로그인 | 오류`, 두 줄짜리 칸이 있는 표를 붙여 넣는다.
- 기대 결과: `로그인 \| 오류`, `메모<br>두 줄`, 표가 깨지지 않는다.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `markdown/tablePaste.ts`(새), `markdown/MarkdownEditor.tsx`(붙여 넣기 처리)

### 핵심 코드 (TypeScript)
```ts
/** 클립보드의 HTML·텍스트가 표면 마크다운 표 글자, 아니면 null. HTML 표를 먼저 본다 */
export function tableFromClipboard(html: string | null | undefined, text: string | null | undefined): string | null {
  const fromHtml = html ? rowsFromHtml(html) : null;
  if (fromHtml) return toMarkdownTable(fromHtml);
  const fromText = text ? rowsFromTsv(text) : null;
  return fromText ? toMarkdownTable(fromText) : null;
}

/** 첫 줄을 머리글로 한 마크다운 표. 칸 앞뒤 공백 정리, `|` → `\|`, 줄바꿈 → `<br>` */
export function toMarkdownTable(rows: string[][]): string {
  const width = Math.max(...rows.map((r) => r.length));
  const cell = (v: string | undefined) => (v ?? '').replace(/\r\n?/g, '\n').split('\n')
    .map((line) => line.trim()).join('<br>').replace(/^(<br>)+|(<br>)+$/g, '').replace(/\|/g, '\\|');
  const line = (r: string[]) => '| ' + Array.from({ length: width }, (_, i) => cell(r[i])).join(' | ') + ' |';
  const [head, ...body] = rows;
  return [line(head), '| ' + Array.from({ length: width }, () => '---').join(' | ') + ' |', ...body.map(line)].join('\n');
}
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음(화면에서만 바꾼다).
- 성공 지표: 300행 표 붙여 넣기도 즉시 변환(체감 지연 없음), 일반 글 오변환 0건(단위 테스트 경계 사례).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(편집기) | 붙여 넣기 변환과 안내 | 반영 |
| 사용자 매뉴얼 "표 쓰기와 엑셀 표 붙여 넣기" | 변환 조건·되돌리기 | 반영(기본공간 06번 문서) |
