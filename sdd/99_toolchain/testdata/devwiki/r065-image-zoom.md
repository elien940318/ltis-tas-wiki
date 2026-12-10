<!--
title: [개선 보고서] R-065 본문 이미지 크게 보기
tags: 개선보고서, R-065, 이미지, 화면
by: t02.devlead
stage: s12
req: R-065
summary: 본문 그림을 누르면 창에서 크게 보기. 처음 창 너비에 맞춤, 원본·확대·축소, 링크 그림은 링크 우선
-->
# [개선 보고서] R-065 본문 이미지 크게 보기

| 항목 | 내용 |
|---|---|
| 요구사항 | R-065 (2026-12-08, 페르소나 검토 D4) |
| 작업 기록 | `sdd/02_plan/02_screen/64-persona-screen-fixes.md` |
| 커밋 | `109d04c` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 페르소나 검토 D4: "큰 캡처 이미지가 본문 너비로 줄어 읽을 수 없다."

### 분석
- 화면 캡처(1400px 이상)를 붙이면 본문 너비(약 730px)로 줄어 글자가 뭉개진다.
- 너비 지정 문법(`{width=…}`)은 서버 렌더러·새니타이저를 바꿔야 해서 제외했다(사용자 확인). 대신 **눌러서 크게 보기**.
- 처음에는 창에 맞추되 **원본보다 키우지 않는다**(작은 그림이 흐려지지 않게). 링크로 감싼 그림은 링크 동작이 먼저다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 독자는 **본문의 작은 캡처를 눌러 원본 크기로** 확인하고 싶다.

### 증상과 재현
1. 기능 시험 → "이미지 크게 보기 연습"을 연다(2400×1600 그림).
2. 개선 전: 본문 너비로 줄어든 그림뿐이었고, 새 탭으로 열어야 원본을 볼 수 있었다.

{{shot:image-zoom|개선 후: 그림을 누르면 창이 열리고 처음에는 창에 맞춘 크기(배율 표시), 원본·확대·축소 버튼}}

### 흐름
```mermaid
flowchart TD
  A[본문 그림 누름] --> B{링크 안 그림?}
  B -->|예| L[링크로 이동]
  B -->|아니오| C{다이어그램 안?}
  C -->|예| D[다이어그램 크게 보기 R-057]
  C -->|아니오| E[ImageZoom 창]
  E --> F["처음: min(창 너비, 원본)"]
  F --> G[원본 100% / 확대 / 축소 / Esc]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 본문 그림을 누르면 창이 열리고, 처음에는 창에 맞춘 크기이며, 원본·확대·축소가 되고 Esc로 닫힌다 | `MarkdownView.test.tsx`, 브라우저 `persona64` |
| AC2 | 링크로 감싼 그림을 누르면 창을 열지 않는다(링크 동작) | `MarkdownView.test.tsx` |
| AC3 | 작은 그림은 원본보다 키우지 않는다 | 브라우저 `persona64` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 큰 그림
1. "이미지 크게 보기 연습"의 첫 그림을 누른다.
- 기대 결과: 창이 열리고 배율이 100% 미만. **원본 크기**를 누르면 100%, 가로 스크롤.

### TC2. 링크 그림
1. "링크로 감싼 그림"을 누른다.
- 기대 결과: 창 없이 `/app/spaces`로 이동.

### TC3. 작은 그림
1. 80×80 그림을 누른다.
- 기대 결과: 100%로 열린다(키우지 않음).

## 5. 기능 명세 및 설계
### 바꾼 파일
- `markdown/DiagramZoom.tsx`(`ImageZoom` 추가), `markdown/MarkdownView.tsx`, `markdown.css`(커서)

### 전후 비교 (React)
```diff
- import { DiagramZoom } from './DiagramZoom';
+ import { DiagramZoom, ImageZoom, type ZoomImage } from './DiagramZoom';
+ const [zoomedImage, setZoomedImage] = useState<ZoomImage | null>(null);
  const onClick = (event: MouseEvent<HTMLDivElement>) => {
    const target = event.target as Element;
+   if (target instanceof HTMLImageElement && !target.closest('a') && !target.closest('.mermaid-block')) {
+     // 아직 다 받지 못한 이미지는 원본 너비를 모른다. 그때는 보이는 너비로 연다
+     const width = target.naturalWidth || Math.round(target.getBoundingClientRect().width);
+     setZoomedImage({ src: target.currentSrc || target.src, alt: target.alt, width });
+     return;
+   }
    ...
+ <ImageZoom image={zoomedImage} onClose={() => setZoomedImage(null)} />
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음. 그림은 이미 받은 주소를 다시 쓴다(추가 요청 없음, 브라우저 캐시).
- 성공 지표: 1400px 캡처를 창에서 원본 100%로 확인 가능(브라우저 `persona64` 측정: 창 처음 너비 > 730px, 원본 ≥ 1400px).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(위키 보기) | 그림 크게 보기 창 | 반영 |
| 사용자 매뉴얼 "이미지와 첨부 파일" | 눌러서 크게 보기 | 반영(기본공간 09번 문서) |
