<!--
title: [개선 보고서] R-026 CSRF 보호(쿠키 토큰, 상태 변경은 GET 금지)
tags: 개선보고서, R-026, 4단계, 보안, CSRF
by: admin
stage: s04
req: R-026
summary: 꺼져 있던 CSRF를 쿠키 토큰 저장소로 켜고, GET으로 상태를 바꾸던 5곳과 로그아웃을 POST로
-->
# [개선 보고서] R-026 CSRF 보호(쿠키 토큰, 상태 변경은 GET 금지)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-026 (2026-11-23) |
| 단계 | 4단계 |
| 커밋 | `93b9a7d` |
| 작업 기록 | `sdd/*/09_security/22-csrf.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
원본은 CSRF 보호를 꺼 두었다(`<csrf disabled="true"/>`). 로그인한 사용자가 다른 사이트를 열면 그 사이트가 위키를 지우는 요청을 대신 보낼 수 있었다.
### 원인
- AJAX POST 74곳, 폼 31곳에 토큰이 없었다.
- GET으로 상태를 바꾸는 주소가 5곳, 로그아웃도 GET 링크였다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 다른 사이트를 열어도 내 위키가 바뀌지 않길 원한다.
- 개발자로서, 화면 코드마다 토큰을 직접 넣지 않고 공통 처리에 맡기고 싶다.

```mermaid
sequenceDiagram
  participant B as 브라우저
  participant A as 앱
  B->>A: GET 화면
  A-->>B: Set-Cookie XSRF-TOKEN
  B->>A: POST /api/wikis (헤더 X-XSRF-TOKEN = 쿠키 값)
  A-->>B: 200
  Note over B,A: 다른 사이트는 쿠키 값을 읽지 못해 헤더를 못 붙임 → 403
```

## 3. 수용 기준
- GET 외 요청은 토큰이 없으면 403(`/api/**`는 `CSRF_INVALID` JSON).
- 화면의 AJAX·폼·업로드·로그아웃이 모두 토큰을 보낸다. 업로드는 XHR 헤더로(multipart 본문의 토큰은 읽히지 않음).

## 4. 검증 시나리오
1. 화면에서 위키 저장·댓글·첨부·로그아웃 → 성공.
2. curl로 토큰 없이 POST → 403. 토큰 헤더를 붙이면 성공(`sdd/04_verify/10_test/README.md`의 `pc`).

## 5. 기능 명세 및 설계
**개선 전**
```xml
<csrf disabled="true" />
```
**개선 후**
```xml
<!-- 토큰은 쿠키(XSRF-TOKEN)에 두고 JS가 읽어 보낸다: AJAX는 헤더 X-XSRF-TOKEN, 폼은 숨은 필드 _csrf.
     multipart 본문의 _csrf는 이 필터가 읽지 못하므로 업로드는 XHR 헤더로만 보낸다. -->
<csrf token-repository-ref="csrfTokenRepository" />
<beans:bean id="csrfTokenRepository" class="org.springframework.security.web.csrf.CookieCsrfTokenRepository" ... />
```
- 당시 화면 공통: `$.ajaxPrefilter`가 헤더, `submit` 캡처가 폼 숨은 필드. 지금 React는 `frontend/src/api/client.ts`가 헤더를 붙인다.

## 6. 성능 목표 및 성공 지표
- 해당 없음(보안 설정). 지표: 토큰 없는 상태 변경 요청 성공 0, 상태를 바꾸는 GET 0.

## 7. 관련 산출물
- `CLAUDE.md` "CSRF 보호가 켜져 있다", 검증 명령 `pc`, 브라우저 도구 `99_toolchain/browser/`
