<!--
title: [개선 보고서] R-022 DWR 제거와 REST API 규칙
tags: 개선보고서, R-022, 3단계, API, 보안
by: admin
stage: s03
req: R-022
summary: 화면이 서버 객체를 직접 부르던 DWR(메서드 42개)을 /api/** JSON으로 바꾸고 응답·오류·인증 규칙을 정함
-->
# [개선 보고서] R-022 DWR 제거와 REST API 규칙

| 항목 | 내용 |
|---|---|
| 요구사항 | R-022 (2026-11-23) |
| 단계 | 3단계 |
| 커밋 | `c15f579`, `ed3e2f1`, `a71f67b` |
| 작업 기록 | `sdd/*/05_api/15-remove-dwr.md`, 규칙 `sdd/01_planning/05_api/api-conventions.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
JSP의 자바스크립트가 DWR로 서버의 서비스 메서드를 직접 불렀다(원격 클래스 13개, 메서드 42개, JSP 18곳).
### 원인
- DWR은 2017년 이후 관리되지 않고 Spring 5와 호환이 불확실했다.
- 화면이 회원 번호를 인자로 넘겼고(`"${loginUser.weUserIdx}"`), 서버가 도메인 객체(`WeUser`)를 그대로 돌려줘 **당시 복호화할 수 있는 비밀번호 암호문과 키가 응답에 실렸다.**

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 화면(뒤의 React 포함)이 그대로 쓸 수 있는 하나의 API 규칙을 원한다.
- 회원 번호는 요청 값이 아니라 로그인 세션에서 가져온다. 도메인 객체를 그대로 내보내지 않는다.

```mermaid
sequenceDiagram
  participant P as JSP 스크립트
  participant D as DWR(전)
  participant A as /api/**(후)
  P->>D: CommonService.getWeUserList(회원번호, ...)
  D-->>P: WeUser 목록(비밀번호 저장 값 포함)
  P->>A: GET /api/users?nick=
  A-->>P: {"data":[회원 요약]} (세션의 회원, 비밀번호 없음)
```

## 3. 수용 기준
- `/dwr/**`와 DWR 라이브러리·설정이 없다. 같은 기능이 `/api/**`로 동작한다.
- 응답은 `{"data": ...}`, 오류는 `{"error": {code, message}}`, 로그인 안 됨 401·권한 없음 403 JSON.

## 4. 검증 시나리오
### 4-1 사용자 기능
1. 회원 검색·인맥 추가·즐겨찾기 삭제·공간 가입 취소 → 전과 같이 동작한다.
### 4-2 응답 확인
1. `GET /api/users` 응답에 비밀번호·키 칸이 없다.
2. 로그아웃 상태로 `/api/users` → 401 JSON.

## 5. 기능 명세 및 설계
**개선 전** (JSP)
```javascript
CommonService.getWeUserList("${loginUser.weUserIdx}", userNick, userEmail, userName, callBackWeUserList);
UserActionService.cancelJoinToSpaceDWR(userIdx, joinIdx, spaceIdx, joinStatus, callBackUpdateJoin);
```
**개선 후**
```javascript
TasApi.get('/api/users', {nick: userNick, email: userEmail, name: userName}, callBackWeUserList);
TasApi.put('/api/space-joins/' + joinIdx, {spaceIdx: spaceIdx, status: joinStatus}, callBackUpdateJoin);
```
- 공통: `ApiException`(상태·코드·메시지), `ApiResponses.ok/writeError`, `/api/**` 예외는 JSON, 진입점·거부 처리기가 `/api/**`에 JSON.
- 이 규칙을 7단계 React(`frontend/src/api/client.ts`)가 그대로 쓴다.

## 6. 성능 목표 및 성공 지표
- 쿼리는 그대로(서비스 메서드를 감쌈). 지표: 도메인 객체를 내보내는 API 0, 클라이언트가 보낸 회원 번호를 믿는 API 0.

## 7. 관련 산출물
- `api-conventions.md`, `runtime-architecture.md`, `CLAUDE.md` "REST API" 규칙
