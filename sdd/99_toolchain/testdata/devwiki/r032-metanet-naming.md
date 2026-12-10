<!--
title: [개선 보고서] R-032 원본 이름 정리(Gliderwiki → Metanet, 기본 문구 V13)
tags: 개선보고서, R-032, 11단계, 이름, Flyway
by: admin
stage: s11
req: R-032
summary: 원본 이름이 붙은 클래스 12개를 Metanet*으로, 화면 기본 문구 2개를 V13으로. DB 이름과 옛 형식 값은 그대로
-->
# [개선 보고서] R-032 원본 이름 정리(Gliderwiki → Metanet, 기본 문구 V13)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-032 (2026-11-26, 범위 결정 2026-12-07) |
| 단계 | 11단계 |
| 커밋 | `d789d8d` |
| 작업 기록 | `sdd/*/03_architecture/53-metanet-naming.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
패키지는 2단계에서 바꿨지만 클래스 이름(`GliderwikiException` 등)과 화면 기본 문구에 원본 이름이 남았다.
### 원인
2단계는 기계적 변경만 하려고 클래스 이름을 그대로 두었다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 코드에서 원본 이름을 보지 않길 원한다.
- 기존 운영 DB 환경은 최소한으로 바꾼다: DB 이름 `glider`, 문서 형식 값 `GLIDER`, `WE_GLIDER_BACKUP`, 변환기 이름은 그대로(사용자 결정).

```mermaid
flowchart LR
  A["GliderwikiException, GliderwikiHandlerExceptionResolver, GliderwikiAccessDeniedHandler …"] -->|"git mv + 치환 28개 파일"| B["MetanetException, MetanetHandlerExceptionResolver, MetanetAccessDeniedHandler …"]
  C["기본 공간·그룹 설명(글라이더 위키)"] -->|"V13"| D["metanet 위키"]
```

## 3. 수용 기준
- `src/main`·`src/test`(Flyway 제외)에 `Gliderwiki`가 없다. 테스트 통과.
- 기본 공간·그룹 설명이 바뀐다(관리자가 고친 문구는 그대로).

## 4. 검증 시나리오
1. 코드 검색 `Gliderwiki` → 0건(옛 형식 값·변환기 제외).
2. 기본공간 정보 → "metanet 위키 기본 공간입니다…".

## 5. 기능 명세 및 설계
**개선 후** (`V13__metanet_default_texts.sql`)
```sql
UPDATE WE_SPACE
   SET WE_SPACE_DESC = 'metanet 위키 기본 공간입니다. metanet 위키의 전체적인 사용방법과 위키의 작성방법, 사이트 운영정책에 대해서 설명합니다.'
 WHERE WE_SPACE_DESC = 'GLiDER™ Wiki 기본 공간입니다. 글라이더 위키의 전체적인 사용방법과 위키의 작성방법, 사이트 운영정책에 대해서 설명합니다.';
```
- 원래 문구와 같을 때만 바꾼다(관리자가 고친 값은 보존).

## 6. 성능 목표 및 성공 지표
- 해당 없음(이름).

## 7. 관련 산출물
- `runtime-architecture.md` 클래스 이름, 코드 목록 `code-index.md`
