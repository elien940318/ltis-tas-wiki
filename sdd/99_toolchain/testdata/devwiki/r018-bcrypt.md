<!--
title: [개선 보고서] R-018 비밀번호 단방향 암호화(BCrypt)와 자동 로그인 위조 차단
tags: 개선보고서, R-018, 6단계, 보안, 비밀번호, Flyway
by: admin
stage: s06
req: R-018
summary: 되돌릴 수 있던 PBE 암호문을 V2에서 복호화해 BCrypt로 다시 저장, 자동 로그인 서명 키를 설정으로, 서명에 저장 값
-->
# [개선 보고서] R-018 비밀번호 단방향 암호화(BCrypt)와 자동 로그인 위조 차단

| 항목 | 내용 |
|---|---|
| 요구사항 | R-018 (2026-11-24, 사용자 요청 4) |
| 단계 | 6단계 |
| 커밋 | `ec8cf67` |
| 작업 기록 | `sdd/*/09_security/27-bcrypt-account.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
비밀번호를 단방향(되돌릴 수 없게)으로 저장해 달라는 요청이다.
### 원인
- 저장 방식이 `PBEWithMD5AndDES`(고정 salt, 반복 16)이고 키를 같은 행(`WE_USER_KEY`)에 두어 복호화할 수 있었다. 평문 비밀번호 찾기 메일(R-033에서 지움)이 이것을 이용했다.
- 컬럼이 `VARCHAR(50)`이라 BCrypt 값(68자)이 들어가지 않았다.
- 자동 로그인: 키 `gliderWikiUser` 고정, `UserDetails`의 비밀번호 칸이 상수 `"PASSWORD"` → 아이디와 만료 시각만으로 쿠키 서명을 만들 수 있었다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 재설정하지 않고 같은 비밀번호로 계속 로그인하되 저장은 안전하길 원한다.
- 평문·저장 값·임시 비밀번호는 로그와 세션 객체에 남기지 않는다.

```mermaid
sequenceDiagram
  participant F as Flyway V2(한 번)
  participant DB as WE_USER
  F->>DB: WE_USER_PWD VARCHAR(50) → 100, WE_USER_PWD_RESET_YN 추가
  loop 회원마다
    F->>F: 옛 암호문 + 회원 키 → 복호화(이 클래스 안에서만)
    F->>DB: UPDATE WE_USER_PWD = {bcrypt}…
  end
  F->>DB: DROP COLUMN WE_USER_KEY
```

## 3. 수용 기준
- 모든 저장 값이 `{bcrypt}`로 시작하고, 기존 비밀번호로 로그인된다.
- 비밀번호는 `PasswordService.encode/matches`로만 만들고 비교한다.
- 운영(`prod`)은 자동 로그인 키(32자 이상)가 없으면 기동하지 않는다(10단계).

## 4. 검증 시나리오
1. 옛 DB로 기동 → V2 적용 로그 → 개발 계정 로그인 성공.
2. `SELECT WE_USER_PWD FROM WE_USER` → 모두 `{bcrypt}$2a$`.
3. 자동 로그인 후 비밀번호 변경 → 옛 쿠키 무효.

## 5. 기능 명세 및 설계
**개선 전** (자동 로그인 설정과 사용자 정보)
```xml
<remember-me key="gliderWikiUser" remember-me-parameter="_spring_security_remember_me" ... />
```
```java
public static final String BLANK_PASSWORD = "PASSWORD";
return new GliderwikiUserDetails(result.getWeUserId(), BLANK_PASSWORD, true, true, true, true, ...);
```
**개선 후**
```xml
<remember-me key="#{rememberMeKey.value}" ... />
```
- `UserDetails`의 비밀번호 칸에 회원의 저장 값 → 비밀번호를 바꾸면 쿠키 서명이 달라져 무효.
- `PasswordService.matches`는 저장 값이 비었거나 `{id}`가 없으면 false.
- V2(`install/migration/V2__bcrypt_passwords.java`): `canExecuteInTransaction=false`, 옛 복호화 코드는 이 클래스에만.

## 6. 성능 목표 및 성공 지표
- 로그인 1회에 BCrypt 비교 1회(기본 강도 10). V2는 회원 수에 비례해 한 번만 실행.
- 지표: 복호화 가능한 저장 값 0, `SecretKeyPBECipher` 삭제.

## 7. 관련 산출물
- `CLAUDE.md` 비밀번호 규칙, `04_data/schema-management.md`(V2), 데이터 사전 `WE_USER`
