<!--
title: [개선 보고서] R-078 다크 모드 전환을 토글 스위치로
tags: 개선보고서, R-078, 다크모드, 화면
by: t02.devlead
stage: s13
req: R-078
summary: 글자 버튼을 해·달 아이콘 토글 스위치로, 헤더 아랫줄 메뉴 뒤 세로선 오른쪽 맨 끝에 따로
-->
# [개선 보고서] R-078 다크 모드 전환을 토글 스위치로

| 항목 | 내용 |
|---|---|
| 요구사항 | R-078 (2026-12-09) |
| 작업 기록 | `sdd/02_plan/02_screen/77-color-scheme-switch.md` |
| 커밋 | `63891df` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "다크모드 전환 버튼은 토글모양의 표기로 변경하자. 우선 현재 위키서비스랑 어울리는 괜찮은 UI의 토글을 몇개 예시로 보여줘"
- 시안 5개 중 → "4번으로 하고, 토글위치는 가운데 두지말고 맨 우측 같은 공간에 따로 뒀으면하는데 … 이미지로 한번 예시보여줘봐"
- 실제 화면 이미지 A·B안 중 → **"A안으로 수정해줘."**

### 분석
- R-071의 글자 버튼("어둡게 보기"/"밝게 보기")은 지금 상태인지 바꿀 상태인지 헷갈렸다.
- 시안 4: 트랙 안에 해·달 아이콘이 **늘 함께** 있고 흰 손잡이가 고른 쪽을 덮는다. 상태가 한눈에 보인다.
- A안: 메뉴 목록과 떨어진 **맨 오른쪽 자리, 앞에 옅은 세로선**.
- 접근성: `role="switch"`, 이름 "어둡게 보기", `aria-checked`(켜짐 = 어둡게), 마우스를 올리면 바꿀 방향을 알려 준다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 회원은 **지금이 밝은지 어두운지 보고 한 번에 바꾸는** 익숙한 스위치를 원한다.

### 증상과 재현
1. 개선 전: 아랫줄 메뉴 사이에 "어둡게 보기" 글자 버튼이 있어 메뉴와 구분되지 않았고, 글자가 지금 상태인지 바꿀 상태인지 헷갈렸다.

{{shot:header-light|개선 후 밝게: 헤더 아랫줄 오른쪽 끝, 세로선 뒤의 토글(손잡이가 해 쪽)}}

{{shot:header-dark|개선 후 어둡게: 손잡이가 달 쪽으로, 헤더 색도 어둡게}}

### 흐름
```mermaid
flowchart LR
  A["밝게<br/>aria-checked=false"] -->|누름 / Space| B["어둡게<br/>aria-checked=true"]
  B -->|누름 / Space| A
  A -.-> T1["title: 어둡게 보기로 바꾸기"]
  B -.-> T2["title: 밝게 보기로 바꾸기"]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 헤더 아랫줄 메뉴 뒤 세로선 오른쪽 끝에 토글 스위치가 있다 | 브라우저 `darkmode`, 캡처 |
| AC2 | 누르면 모드가 바뀌고 `aria-checked`·제목이 바뀐다. 다시 열어도 유지(R-071 그대로) | `ColorScheme.test.tsx` |
| AC3 | 키보드로 초점이 보이고(노란 테두리) Space로 바뀐다 | 화면 확인 |
| AC4 | 좁은 화면(1000px 아래)에서도 줄이 깨지지 않는다 | 화면 확인 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 전환
1. 아무 화면에서 토글을 누른다.
- 기대 결과: 어둡게, 손잡이가 달 쪽. 다시 누르면 밝게.

### TC2. 키보드
1. Tab으로 토글에 초점을 옮긴다.
- 기대 결과: 노란 테두리. Space로 전환.

### TC3. 스크린 리더 이름
1. 접근성 트리에서 스위치를 찾는다.
- 기대 결과: 역할 switch, 이름 "어둡게 보기", 상태 켜짐/꺼짐.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `layout/AppLayout.tsx`, `layout/legacy.css`, `layout/ColorScheme.test.tsx`, 브라우저 확인 `darkmode`

### 전후 비교 (React)
```diff
-                <li>
-                  <ColorSchemeToggle />
-                </li>
-                <li className="tw-bar" aria-hidden>|</li>
+            {/* 77 (R-078): 메뉴와 떨어진 맨 오른쪽 자리(앞에 옅은 세로선) */}
+            <div className="tw-scheme-slot">
+              <ColorSchemeToggle />
+            </div>
```
```diff
- <button type="button" onClick={() => setColorScheme(dark ? 'light' : 'dark')}>
-   {dark ? '밝게 보기' : '어둡게 보기'}
+ <button type="button" role="switch" aria-checked={dark} aria-label="어둡게 보기"
+   title={dark ? '밝게 보기로 바꾸기' : '어둡게 보기로 바꾸기'} className="tw-scheme"
+   onClick={() => setColorScheme(dark ? 'light' : 'dark')}>
+   <span className="tw-scheme-track" aria-hidden>
+     <span className="tw-scheme-knob" />
+     <svg className="tw-scheme-sun" …/>
+     <svg className="tw-scheme-moon" …/>
+   </span>
```
### CSS
```css
.tw-scheme-slot { margin-left: 26px; padding-left: 22px; border-left: 1px solid rgba(255,255,255,.35); }
/* 트랙 52×24, 손잡이 24×20, 켜지면 translateX(24px). 해 #e8a10c, 달 #173f5a, 초점 #ffe600 */
@media (prefers-reduced-motion: reduce) { .tw-scheme-knob { transition: none; } }
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음. 아이콘은 인라인 SVG라 추가 요청이 없다.
- 성공 지표: 화면 테스트·브라우저 `darkmode` 통과, 사용자 확인(A안 화면 그대로).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(공통 헤더) | 토글 스위치 모양·위치(A안) | 반영(`runtime-architecture.md`) |
| 사용자 매뉴얼 "다크 모드" | "해·달 스위치" 설명 | 반영(기본공간 19번 문서) |
| 브라우저 확인 도구 | `darkmode` 단계의 선택자 | 반영(`99_toolchain/browser`) |
