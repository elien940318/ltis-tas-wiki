<!--
title: [개선 보고서] R-061 분할 보기에서 미리보기가 편집 위치를 따라감
tags: 개선보고서, R-061, 편집기, 미리보기, 화면
by: admin
stage: s12
req: R-061
summary: 원문의 제목·코드 펜스와 미리보기의 제목·코드·다이어그램을 짝지어 커서 줄을 미리보기 위치로 비례 계산, 부드럽게 스크롤. 미리보기를 직접 스크롤하면 멈춤
-->
# [개선 보고서] R-061 분할 보기에서 미리보기가 편집 위치를 따라감

| 항목 | 내용 |
|---|---|
| 요구사항 | R-061 (2026-12-07) |
| 단계 | (로드맵 밖) 사용성 개선 |
| 커밋 | `3d070ba` |
| 작업 기록 | `sdd/*/02_screen/63-editor-preview-follow.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
R-056으로 미리보기 높이를 고정하고 안에서 스크롤하게 했더니, 긴 문서의 아래쪽을 고칠 때 미리보기는 맨 위에 머물러 있었다.
### 원인
- 편집기(CodeMirror)와 미리보기(서버가 만든 HTML)는 높이가 다르다. 다이어그램은 원문 몇 줄이 화면에서 수백 픽셀이 된다.
- 단순히 스크롤 비율을 맞추면 다이어그램·코드가 많은 문서에서 크게 어긋난다.

## 2. 사용자 스토리 및 상세 요구사항
- 문서를 쓰는 사람으로서, 지금 고치는 부분의 결과를 미리보기에서 바로 보고 싶다.
- 미리보기를 직접 스크롤해 다른 곳을 볼 때는 끌려가지 않아야 한다.

```mermaid
flowchart LR
  C["커서 줄·칸 안 높이(ratio)"] --> P["anchorPairs: 원문 기준점 ↔ 미리보기 기준점"]
  S["sourceAnchors(원문): # 제목, 밑줄 제목, 펜스 시작·끝"] --> P
  R["previewAnchors(미리보기): h1~h6, pre·다이어그램 위아래"] --> P
  P --> Y["lineToY: 앞뒤 기준점 사이 비례"] --> T["followTop: y - ratio × 칸 높이"] --> SC["scrollTo smooth"]
  W["미리보기 wheel·touch·pointerdown"] -->|"따라가기 끔"| SC
```

## 3. 수용 기준
- 분할 보기에서만 동작(편집만·미리보기만·좁은 화면 탭은 그대로).
- 종류별 개수가 다르거나 순서가 거꾸로인 짝은 버린다(엉뚱한 곳으로 가지 않음).
- 서버는 바꾸지 않는다.

## 4. 검증 시나리오
1. 제목 30개 문서에서 `## 25` 줄을 누름 → 미리보기에 그 제목이 커서 높이 80px 안에 보임.
2. `## 3`을 누름 → 앞쪽으로 돌아감.
3. 미리보기를 휠로 스크롤 → 창 크기를 바꿔도 되돌리지 않음 → 같은 줄을 다시 누르면 다시 따라감.
4. 단위 테스트 `previewFollow.test.ts` 12건, 화면 테스트 1건.

## 5. 기능 명세 및 설계
**개선 후** (`frontend/src/markdown/previewFollow.ts`)
```ts
export function lineToY(pairs: Pair[], line: number): number {
  for (let i = pairs.length - 2; i >= 0; i--) {
    const a = pairs[i];
    if (line >= a.line) {
      const b = pairs[i + 1];
      const t = Math.min(1, (line - a.line) / (b.line - a.line));
      return a.y + t * (b.y - a.y);
    }
  }
  return 0;
}

export function followTop(source, preview, line, ratio, viewport) {
  const y = lineToY(anchorPairs(source, preview), line);
  const max = Math.max(0, preview.height - viewport);
  return Math.round(Math.min(max, Math.max(0, y - ratio * viewport)));
}
```
- 코드 블록은 "여는 펜스 ↔ 블록 위", "닫는 펜스 다음 줄 ↔ 블록 아래" 두 점으로 짝지어 다이어그램이 길어도 어긋나지 않는다.
- 새 미리보기·다이어그램 그리기·창 크기 변경은 `ResizeObserver`로 보고 마지막 커서로 다시 맞춘다.

## 6. 성능 목표 및 성공 지표
- 커서 측정은 `requestMeasure`(같은 key)로 한 프레임에 한 번, 2px 넘게 다를 때만 스크롤.

## 7. 관련 산출물
- `runtime-architecture.md` "마크다운 위키 화면", 회귀 F40, 브라우저 `run.sh editorview`
