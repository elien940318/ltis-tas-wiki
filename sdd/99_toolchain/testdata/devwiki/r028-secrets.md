<!--
title: [개선 보고서] R-028 시크릿 분리와 키 교체
tags: 개선보고서, R-028, 10단계, 보안, 설정
by: admin
stage: s10
req: R-028
summary: 쓰지 않던 원본 키를 지우고, 운영 시크릿은 저장소 밖 .env, prod는 값이 빠지거나 짧으면 기동 거부
-->
# [개선 보고서] R-028 시크릿 분리와 키 교체

| 항목 | 내용 |
|---|---|
| 요구사항 | R-028 (2026-11-26) |
| 단계 | 10단계 |
| 커밋 | `798f7c1` |
| 작업 기록 | `sdd/*/06_iac/51-production-image.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
저장소에 원본의 라이선스 키(`we.active.key`), `activekey.txt`, 예전 메일 설정 흔적이 있었다.
### 원인
- 원본 설치 마법사·라이선스 기능(이미 지움)의 흔적이라 아무도 읽지 않았다.
- 운영 값(DB 비밀번호, 자동 로그인 키)을 어디에 둘지 정해져 있지 않았다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 시크릿을 저장소·이미지에 넣지 않고 `.env`로만 넘기고 싶다.
- 빠뜨리면 조용히 기본값으로 뜨지 말고 기동을 멈춰야 한다.
- git 이력의 옛 값은 효력이 없으므로 이력을 다시 쓰지 않는다(2026-11-26 사용자 결정).

```mermaid
flowchart LR
  E[".env (git 제외)"] --> P{"ProdConfigCheck(prod)"}
  P -->|"DB_HOST·DB_USERNAME·DB_PASSWORD·TASWIKI_REMEMBER_ME_KEY 있음, 키 32자+"| OK["기동"]
  P -->|"빠짐·빈 값·짧은 키"| X["IllegalStateException(이름만)"]
```

## 3. 수용 기준
- `activekey.txt`·쓰지 않던 키가 없다. `config.properties`에는 `file.maxSize`만.
- `docker/prod/.env`는 git 제외, 예시는 `.env.example`.
- 오류 메시지에 값이 들어가지 않는다.

## 4. 검증 시나리오
1. `.env`의 `DB_PASSWORD`를 비우고 기동 → 이름만 알리고 종료.
2. 자동 로그인 키를 20자로 → 종료.
3. `ProdConfigCheckTest` 3건 통과.

## 5. 기능 명세 및 설계
**개선 후** (`ProdConfigCheck` 요지)
```java
if (!problems.isEmpty()) {
    throw new IllegalStateException("운영 설정이 빠졌습니다(prod 프로필): " + String.join(", ", problems) ...);
}
if (key != null && !key.trim().isEmpty() && key.trim().length() < REMEMBER_ME_KEY_MIN) { ... }
```
- 개발 프로필의 기본값은 로컬 전용(개발 계정 비밀번호 등)으로 남겼다.

## 6. 성능 목표 및 성공 지표
- 해당 없음(설정). 지표: 저장소의 유효한 시크릿 0.

## 7. 관련 산출물
- `CLAUDE.md` "시크릿을 저장소·이미지에 넣지 않는다", `06_iac/configuration.md`
