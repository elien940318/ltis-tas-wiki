<!--
title: [개선 보고서] R-034 자체 ID/PW 계정(아이디 규칙·관리자 초기화·첫 로그인 변경 강제)
tags: 개선보고서, R-034, 6단계, 계정, 관리자
by: admin
stage: s06
req: R-034
summary: 이메일 형식 강제를 풀고 아이디는 허용 문자·길이만, 비밀번호를 잊으면 관리자가 임시 비밀번호로 초기화하고 첫 로그인 때 변경
-->
# [개선 보고서] R-034 자체 ID/PW 계정(아이디 규칙·관리자 초기화·첫 로그인 변경 강제)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-034 (2026-11-24, R-027 대체) |
| 단계 | 6단계 |
| 커밋 | `ec8cf67` |
| 작업 기록 | `sdd/*/09_security/27-bcrypt-account.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
외부 계정 연동(R-035)이 정해지기 전까지 자체 아이디·비밀번호로 운영한다(2026-11-23 사용자 결정).
### 원인
- 아이디가 이메일 형식이어야 했다(메일 인증 전제). 메일 기능은 지웠다(R-033).
- 비밀번호를 잊은 사용자를 도울 방법이 없었다.
- 대소문자만 다른 아이디가 따로 가입될 수 있었다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 사내에서 쓰는 아이디(예: `hong.gd`)로 가입하고 싶다.
- 관리자로서, 비밀번호를 잊은 회원에게 임시 비밀번호를 주고 싶다. 임시 비밀번호는 화면에 한 번만 보인다.

```mermaid
sequenceDiagram
  participant M as 관리자
  participant A as 앱
  participant U as 회원
  M->>A: 비밀번호 초기화
  A-->>M: 임시 비밀번호(한 번 표시, 저장은 BCrypt)
  U->>A: 임시 비밀번호로 로그인
  A-->>U: 비밀번호 변경 화면만(다른 주소는 막힘)
  U->>A: 새 비밀번호(6자 이상)
  A-->>U: 정상 이용
```

## 3. 수용 기준
- 아이디는 소문자로 저장·조회, 허용 문자 `a-z 0-9 . _ @ -`, 4~50자. 형식(이메일) 강제 없음.
- 초기화된 회원은 `/user/password`(지금 React 화면) 외 요청이 막힌다.
- 임시 비밀번호는 로그·세션에 남지 않는다.

## 4. 검증 시나리오
1. `Hong.GD`로 가입 → `hong.gd`로 저장 → 같은 아이디로 다시 가입 → 중복.
2. 관리자 회원 화면에서 초기화 → 임시 비밀번호로 로그인 → 변경 화면 → 변경 뒤 대시보드.
3. 시험 계정 `t09.reset`(R-075)이 이 상태다.

## 5. 기능 명세 및 설계
**개선 후** (`PasswordService`)
```java
public static final Pattern USER_ID_PATTERN = Pattern.compile("^[a-z0-9._@-]{4,50}$");
public static final int MIN_PASSWORD_LENGTH = 6;
public String generateTemporaryPassword() { ... }   // SecureRandom 12자, 헷갈리는 0·O·1·l·I 제외
public static String normalizeUserId(String userId) { ... }   // trim + 소문자
```
- 컬럼 `WE_USER_PWD_RESET_YN`(V2), 세션 `MemberSessionVo.isPasswordChangeRequired()`, `PasswordChangeRequiredInterceptor`.

## 6. 성능 목표 및 성공 지표
- 해당 없음(계정 규칙). 지표: 메일 없이 비밀번호 분실 처리 가능.

## 7. 관련 산출물
- 관리자 업무 안내 "등급·비밀번호 초기화", `CLAUDE.md` 아이디 규칙
