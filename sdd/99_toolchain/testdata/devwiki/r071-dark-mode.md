<!--
title: [개선 보고서] R-071 다크 모드
tags: 개선보고서, R-071, 다크모드, 화면
by: t02.devlead
stage: s13
req: R-071
summary: 헤더에서 밝게·어둡게 전환, 처음은 PC 설정, 고른 값은 브라우저 저장. 로그인 화면·인쇄·HTML 저장은 밝게
-->
# [개선 보고서] R-071 다크 모드

| 항목 | 내용 |
|---|---|
| 요구사항 | R-071 (2026-12-09) |
| 작업 기록 | `sdd/02_plan/02_screen/70-dark-mode.md` |
| 커밋 | `34eab02` |
| 상태 | 완료(전환 버튼 모양은 R-078에서 토글 스위치로 바뀜) |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "다크모드 변환기능이 없다고 들었던것같아. 해당기능도 구현하자"
- 세부는 관례에 맞는 기본값으로 정하고 보고한다.

### 분석
- 화면 라이브러리(Mantine)가 색 모드 관리를 제공한다. 고른 값을 **브라우저(`localStorage`)** 에 두면 서버·DB를 바꾸지 않아도 된다.
- 처음에는 PC 설정(`prefers-color-scheme`)을 따른다.
- 예외
  - 로그인·가입 화면은 옛 화면 그림(흰 바탕 GIF·JPG) 때문에 **밝게 고정**한다.
  - 인쇄(PDF)와 HTML 저장은 종이·공유용이라 **밝게** 하고, 끝나면 원래 모드로 돌아온다.
  - Mermaid 그림은 어두운 바탕에서 선이 안 보여 흰 바탕 상자에 둔다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 밤에 문서를 읽는 회원은 **눈이 덜 부신 어두운 화면**으로 보고 싶다.

### 증상과 재현
1. 어떤 화면에서든 색 모드를 바꿀 방법을 찾는다.
2. 개선 전: 없었다. PC를 다크 모드로 해도 위키는 늘 밝았다.

{{shot:dark-diff|개선 후 어둡게 보기: 헤더·본문·코드 강조·diff 줄 색이 어두운 색으로}}

### 흐름
```mermaid
stateDiagram-v2
  [*] --> PC설정: 처음(auto)
  PC설정 --> 어둡게: 헤더 전환
  PC설정 --> 밝게: 헤더 전환
  어둡게 --> 밝게
  밝게 --> 어둡게
  어둡게 --> 인쇄중: beforeprint
  인쇄중 --> 어둡게: afterprint
  인쇄중: 인쇄 중에는 밝게
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 헤더에서 밝게·어둡게를 바꾸고, 다시 열어도 유지된다. 고르기 전에는 PC 설정을 따른다 | 화면 테스트, 브라우저 `darkmode` |
| AC2 | 어두운 모드에서 헤더·본문(표·알림·코드 강조·diff·복사 버튼)이 어둡게 읽힌다. Mermaid는 흰 바탕 상자 | 브라우저 `darkmode` |
| AC3 | 로그인·가입 화면은 저장한 값과 관계없이 밝다 | 화면 테스트 |
| AC4 | 인쇄할 때는 밝고 끝나면 원래 모드. HTML 저장은 밝다 | 브라우저 `darkmode` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 전환과 기억
1. 기능 시험 → "코드 강조 diff"를 열고 헤더에서 어둡게로 바꾼다.
2. 브라우저를 닫았다 다시 연다.
- 기대 결과: 어둡게 그대로.

### TC2. 로그인 화면
1. 어둡게인 채로 로그아웃.
- 기대 결과: 로그인 화면은 밝다. 다시 로그인하면 어둡게.

### TC3. 인쇄
1. 어둡게에서 인쇄·PDF.
- 기대 결과: 미리보기가 밝다. 닫으면 다시 어둡게.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `App.tsx`(색 모드 관리자·인쇄·로그인 화면), `layout/AppLayout.tsx`(전환 버튼), `layout/legacy.css`·`markdown/markdown.css`(어두운 색)

### 핵심 코드 (React)
```diff
- import { Loader, MantineProvider } from '@mantine/core';
+ import { Loader, localStorageColorSchemeManager, MantineProvider } from '@mantine/core';
+ // 70 (R-071): 다크 모드. 처음은 PC 설정(auto), 헤더에서 고른 값은 이 브라우저에 저장한다(서버에 두지 않음)
+ const colorSchemeManager = localStorageColorSchemeManager({ key: 'taswiki-color-scheme' });
+
+ /** 로그인·가입 화면은 옛 화면 그림(흰 바탕 GIF·JPG) 때문에 밝게 고정한다(70) */
+ export function isGuestPath(pathname: string): boolean {
+   return /^\/(login|join)\/?$/.test(pathname);
+ }
+
+ /** 인쇄(PDF)하는 동안만 밝게. 저장한 선택은 바꾸지 않고 끝나면 되돌린다(70) */
+ function PrintInLight() {
+   useEffect(() => {
+     const root = document.documentElement;
+     let previous: string | null = null;
+     const before = () => { previous = root.getAttribute('data-mantine-color-scheme'); root.setAttribute('data-mantine-color-scheme', 'light'); };
+     const after = () => { if (previous) root.setAttribute('data-mantine-color-scheme', previous); previous = null; };
+     window.addEventListener('beforeprint', before);
+     window.addEventListener('afterprint', after);
+     ...
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음(서버 변경 없음).
- 성공 지표: 모드 전환이 새로 고침 없이 즉시 반영, 다시 열 때 처음부터 고른 모드로 그려짐(깜박임 없음, 브라우저 `darkmode`).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(공통 헤더·색) | 어두운 색 팔레트, 전환 위치 | 반영(R-078에서 토글로 다시 바뀜) |
| 사용자 매뉴얼 "다크 모드" | 전환·예외(로그인·인쇄) | 반영(기본공간 19번 문서) |
