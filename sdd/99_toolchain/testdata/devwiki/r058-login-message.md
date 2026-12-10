<!--
title: [개선 보고서] R-058 로그인 실패 안내가 버튼을 상자 밖으로 밀어내던 문제
tags: 개선보고서, R-058, 로그인, 화면
by: admin
stage: s12
req: R-058
summary: 안내 자리를 LOGIN 그림 아래 두 줄 높이로 고정, 폼을 흐름 안에 두어 상자가 함께 늘어남
-->
# [개선 보고서] R-058 로그인 실패 안내가 버튼을 상자 밖으로 밀어내던 문제

| 항목 | 내용 |
|---|---|
| 요구사항 | R-058 (2026-11-27) |
| 작업 기록 | `sdd/02_plan/02_screen/60-login-message-slot.md` |
| 커밋 | `aefd51e` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- 로그인 실패 안내(승인 대기 등)가 나오면 아래 컴포넌트가 밀려 내려간다. 사용자 사진: 로그인 버튼이 회색 상자 테두리를 넘었다.
- 토스트(사라지고 입력칸과 멀리 뜸)·모달(흔한 비밀번호 오타마다 닫아야 함)을 검토한 뒤 사용자 결정: **"그냥 안내메시지 자리를 고정해두자."**

### 분석
- 안내(`Alert`)가 실패했을 때만 체크박스 위에 끼어들어 아래 요소를 밀었다.
- 로그인 폼이 `position: absolute`라 회색 상자(`min-height: 330px`)가 폼 높이를 따라 늘지 않았다. → 버튼이 상자를 넘었다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 비밀번호를 잘못 친 회원은 **같은 자리에서 안내를 보고 바로 다시 입력**하고 싶다(버튼 위치가 바뀌지 않게).

### 증상과 재현
1. `/app/login?error=disabled`(승인 대기)를 연다.
2. 개선 전: 빨간 안내 상자가 끼어들며 로그인 버튼이 회색 상자 아래로 넘어갔다.

{{shot:login-error|개선 후 비밀번호 틀림: 안내가 LOGIN 그림 아래 고정 자리(두 줄)에 나오고 버튼 위치는 그대로}}

### 흐름
```mermaid
flowchart TD
  A[로그인 실패] --> B["/app/login?error=bad|disabled"]
  B --> C[".tw-login-msg(높이 36px 고정)에 문구"]
  C --> D[입력칸·버튼 위치 변화 없음]
  E[아이디·비밀번호 다시 입력] --> F[안내 지움]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 안내가 없을 때·승인 대기·틀림에서 로그인 버튼 위치가 같고 회색 상자 안에 있다(넓은 화면 1280·좁은 화면 800) | 브라우저 `loginlayout` |
| AC2 | 안내 문구가 두 줄 자리 안에 다 보인다 | 브라우저 `loginlayout` |
| AC3 | 입력을 고치면 안내가 사라진다 | 화면 테스트 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 버튼 위치 비교
1. `/app/login`, `?error=disabled`, `?error=bad`를 차례로 연다.
- 기대 결과: 세 경우 로그인 버튼의 위쪽 좌표가 같다(브라우저 도구가 숫자로 비교).

### TC2. 좁은 화면
1. 창 너비 800에서 TC1을 반복한다.
- 기대 결과: 같은 결과, 버튼이 상자 안.

### TC3. 안내 지우기
1. `?error=bad`에서 비밀번호 칸에 한 글자 친다.
- 기대 결과: 안내가 사라진다(자리는 남음).

## 5. 기능 명세 및 설계
### 바꾼 파일
- `pages/GuestPages.tsx`, `layout/legacy.css`

### 전후 비교 (React)
```diff
- {error && (
-   <Alert color="red" role="alert" p="xs" mb="xs" maw={256}>
-     {error}
-   </Alert>
- )}
+ {/* 60: 안내 자리는 늘 비워 둔다(안내가 생겨도 아래 요소가 밀리지 않게, 두 줄까지) */}
+ <div className="tw-login-msg" role="alert">
+   {error}
+ </div>
```
### 전후 비교 (CSS)
```diff
- .tw-box-top { position: relative; min-height: 330px; ... }
- .tw-login { position: absolute; right: 0; top: 0; width: 350px; padding: 0 0 30px 50px; }
+ /* 60: 로그인 폼을 흐름 안에 두어(전에는 absolute) 상자가 폼 높이만큼 늘어난다 */
+ .tw-box-top { position: relative; display: flex; justify-content: space-between; align-items: flex-start; min-height: 330px; ... }
+ .tw-login { flex: 0 0 350px; width: 350px; padding: 0 0 30px 50px; }
+ .tw-login-msg { height: 36px; max-width: 256px; margin: 0 0 6px; overflow: hidden; color: #e03131; font-size: 12px; line-height: 18px; }
```

## 6. 성능 목표 및 성공 지표
- 쿼리 변경 없음.
- 성공 지표: 세 상태 × 두 창 너비에서 버튼 좌표 차이 0px, 버튼 아래 끝 ≤ 상자 아래 끝(브라우저 `loginlayout` 측정값).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| UI 설계서(로그인) | 안내 자리 위치·높이 | 반영 |
| 사용자 매뉴얼 | 변경 없음 | 해당 없음 |
