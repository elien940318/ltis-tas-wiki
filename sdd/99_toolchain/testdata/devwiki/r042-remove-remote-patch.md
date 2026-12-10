<!--
title: [개선 보고서] R-042 원격 패치·확장 기능과 업체 서버용 REST 제거
tags: 개선보고서, R-042, 4단계, 정리, 보안
by: admin
stage: s04
req: R-042
summary: 원본 업체 서버에서 패치·확장 기능을 받던 관리자 기능과 /service/* REST, 예제 코드와 그 라이브러리를 지움
-->
# [개선 보고서] R-042 원격 패치·확장 기능과 업체 서버용 REST 제거

| 항목 | 내용 |
|---|---|
| 요구사항 | R-042 (2026-11-23) |
| 단계 | 4단계 첫 작업 |
| 커밋 | `f8b64d6` |
| 작업 기록 | `sdd/*/01_feature/20-remove-remote-patch.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
관리자 "정보관리"에 원본 업체 서버(gliderwiki.org)에서 패치·확장 기능·라이선스를 받는 기능이 있었다. 업체 서버가 부르는 REST(`/service/*`)는 비로그인 허용이었다.
### 원인
- 외부 서버에서 jar·JSP를 받아 앱에 넣는 구조는 사내 운영에서 쓸 수 없고 위험하다.
- 이 기능만 쓰는 HttpClient 4.2·rome·jdom이 Spring 5 업그레이드를 방해했다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 앱이 외부 서버와 통신하거나 외부 코드를 받지 않길 원한다.

```mermaid
flowchart LR
  G["gliderwiki.org(업체 서버)"] -.전.-> S["/service/* (비로그인)"]
  AD["관리자 정보관리"] -.전.-> G
  X["삭제"] --- S & AD
```

## 3. 수용 기준
- `/admin/patch`·`/admin/license`·`/admin/extension`·`/service/*`가 404다. 관련 라이브러리가 없다.

## 4. 검증 시나리오
1. 위 주소들 → 404.
2. 관리자 메뉴에 "정보관리"가 없다.

## 5. 기능 명세 및 설계
- 지운 것: `admin/PatchController`, `rest` 패키지 12개 파일(`PatchServiceRest`, `Employee*` 예제 등), `web.xml`의 `rest` 서블릿, `rest-context.xml`, 버전 정보 properties, 매퍼 쿼리 2개, 라이브러리 rome·jdom·HttpClient 계열 5개, 원격 패치가 내려주던 파일 폴더.
- 남긴 것: 테이블 `we_patch`·`we_function`(→ 11단계 R-029에서 지움), `config.properties`의 키(→ 10단계 R-028에서 지움).

## 6. 성능 목표 및 성공 지표
- 해당 없음(삭제). 지표: 외부로 나가는 통신 코드 0.

## 7. 관련 산출물
- `runtime-architecture.md` 구성 요소, 회귀 F7(지운 경로 404)
