<!--
title: [개선 보고서] R-044 화면 오류가 리눅스에서 404로 보이던 문제와 오류 응답 정리
tags: 개선보고서, R-044, 5단계, 버그, 오류처리
by: admin
stage: s05
req: R-044
summary: 오류 뷰 이름 대소문자 때문에 리눅스(Docker)에서 404가 되던 것, 상태 코드·POST 응답·스택 노출을 정리. 9단계에 /error 하나로
-->
# [개선 보고서] R-044 화면 오류가 리눅스에서 404로 보이던 문제와 오류 응답 정리

| 항목 | 내용 |
|---|---|
| 요구사항 | R-044 (2026-11-24, 사용자 결정으로 5단계에 포함) |
| 단계 | 5단계(5-4), 9단계 48에서 최종 형태 |
| 커밋 | `76e8219` |
| 작업 기록 | `sdd/*/03_architecture/24-spring-boot.md` "5-4" |

## 1. 개선 (개발 배경 및 목적)
### 개요
서버 오류가 나면 안내 화면 대신 404가 보였다. Windows 개발 PC에서는 괜찮았다.
### 원인
- 예외의 기본 뷰 이름이 `/error`였고 오류 처리기의 접두어 `/error`와 합쳐 `/error/error`가 됐다. 파일은 `ERROR.jsp`였다. 대소문자를 구분하는 리눅스·실행형 WAR에서는 찾지 못해 404.
- 요청 값 오류도 500이었고, 오류 화면이 스택을 출력했다. 등록하지 않은 상태(405)는 Tomcat 기본 화면이 나왔다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 오류가 나면 무엇이 잘못됐는지 안내 화면을 보고 싶다(내부 스택 말고).

```mermaid
flowchart LR
  X["예외"] --> R["HandlerExceptionResolver"]
  R -->|"전"| V1["/error/error → ERROR.jsp 못 찾음(리눅스) → 404"]
  R -->|"후(5단계)"| V2["/error/ERROR, 400·403·405·500"]
  R -->|"지금(9단계)"| V3["/error 하나(ErrorPageController), /api/**는 JSON"]
```

## 3. 수용 기준
- 서버 오류 500, 요청 값 오류 400, 권한 403, 방식 405가 각각 안내 화면으로 나온다. 스택이 화면에 없다.
- POST의 오류는 레이아웃 없이 `sendError`(요청 속성 `message`).

## 4. 검증 시나리오
1. 없는 공간 번호·잘못된 숫자 파라미터 → 400 안내.
2. GET 전용 주소에 POST → 405 안내(Tomcat 기본 화면 아님).
3. 지금: `/api/없는주소` → JSON 404.

## 5. 기능 명세 및 설계
**개선 전**: `DEFAULT_VIEW_NAME = "/error"` → `/error/error`
**개선 후(5단계)**: `DEFAULT_VIEW_NAME = "/ERROR"` → `/error/ERROR`, 상태 코드 계산 `httpStatusOf`, 기본 오류 페이지 등록, 스택 출력 JSP 삭제, 테스트 5건.
**지금(9단계 48)**: JSP를 모두 지우고 오류 화면은 `ErrorPageController`의 `/error` 하나. 원래 주소가 `/api/**`면 JSON. 사용자 입력은 `HtmlUtils.htmlEscape`.

## 6. 성능 목표 및 성공 지표
- 해당 없음. 지표: 리눅스·Windows에서 같은 오류 화면.

## 7. 관련 산출물
- `runtime-architecture.md`, `CLAUDE.md` "오류 화면은 /error 하나다"
