<!--
title: [개선 보고서] R-036 보안 설정을 기본 거부로, 거부는 403
tags: 개선보고서, R-036, 3단계, 보안
by: admin
stage: s03
req: R-036
summary: 목록에 없는 주소가 열려 있던 규칙을 맨 끝 /** 로그인 필요로 바꾸고, 거부 시 500 대신 403
-->
# [개선 보고서] R-036 보안 설정을 기본 거부로, 거부는 403

| 항목 | 내용 |
|---|---|
| 요구사항 | R-036 (2026-11-23) |
| 단계 | 3단계(4단계 몫을 앞당김) |
| 커밋 | `85c6d79` |
| 작업 기록 | `sdd/*/09_security/16-default-deny.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
보안 설정이 막을 주소를 하나씩 나열하는 방식이었다. 목록에 없는 새 주소·관리자 DWR은 누구나 부를 수 있었다.
### 원인
- 규칙 맨 끝에 기본 규칙(`/**`)이 없었다. 관리자 화면도 12개를 하나씩 적어 빠진 주소가 있었다.
- 권한이 없을 때 거부 처리기가 POST에서도 레이아웃 있는 오류 화면을 그려 500이 났다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 새 주소를 만들면 자동으로 로그인이 필요하길 원한다(열 때만 명시).

```mermaid
flowchart TB
  R["요청"] --> N{"보안 필터 밖?"}
  N -->|"예(정적 파일)"| OK1["통과"]
  N -->|"아니오"| A{"/api/admin/**, /admin/**"}
  A -->|"맞음"| L9["등급 9"]
  A -->|"아님"| P{"비로그인 허용 목록"}
  P -->|"맞음"| OK2["누구나"]
  P -->|"아님"| D["/** 로그인 필요(기본 거부)"]
```

## 3. 수용 기준
- 규칙 맨 끝이 `/**` 로그인이다. 관리자 경로는 `/admin/**` 하나로 등급 9.
- 권한 없음은 GET이 아니면 레이아웃 없는 403(`sendError`), `/api/**`는 403 JSON.

## 4. 검증 시나리오
1. 로그아웃 상태로 목록에 없는 주소 → 로그인 화면.
2. 일반 회원으로 `/admin/index` → 403.
3. 일반 회원으로 관리자 POST → 500이 아니라 403.

## 5. 기능 명세 및 설계
**개선 전** (규칙 끝부분, 기본 규칙 없음)
```xml
<intercept-url pattern="/admin/patch" method="GET" access="hasRole('ROLE_USER') and leastLevel(9)" />
<intercept-url pattern="/admin/license" method="GET" access="hasRole('ROLE_USER') and leastLevel(9)" />
<intercept-url pattern="/admin/extension" method="GET" access="hasRole('ROLE_USER') and leastLevel(9)" />
```
**개선 후** (맨 끝)
```xml
<intercept-url pattern="/**" access="hasRole('ROLE_USER')" />
```
- 지금 비로그인 허용: React `/app/login`·`/app/join`, `/api/account/*` 3개, `/app/assets/**`, `GET /actuator/health`(CLAUDE.md).

## 6. 성능 목표 및 성공 지표
- 해당 없음(설정). 지표: 규칙 없이 열린 주소 0.

## 7. 관련 산출물
- `runtime-architecture.md` 접근 제어, `CLAUDE.md` "보안 설정은 기본 거부다"
