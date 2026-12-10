<!--
title: [개선 보고서] R-039 Flyway 도입(기준선 V1, 기동 때 적용)
tags: 개선보고서, R-039, 5단계, Flyway, DB
by: admin
stage: s05
req: R-039
summary: 흩어진 스키마·기본 데이터·변경 SQL을 V1 기준선으로 합치고 기동 때 Flyway가 적용, 개발 계정은 반복 마이그레이션
-->
# [개선 보고서] R-039 Flyway 도입(기준선 V1, 기동 때 적용)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-039 (2026-11-24, R-023에서 분리) |
| 단계 | 5단계(5-3) |
| 커밋 | `689e709`, `76e8219` |
| 작업 기록 | `sdd/*/03_architecture/24-spring-boot.md` "5-3", 규칙 `sdd/01_planning/04_data/schema-management.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
스키마는 원본 SQL 파일, 기본 데이터는 또 다른 파일, 변경은 날짜 이름의 SQL(`migration/2026...sql`)을 손으로 돌렸다.
### 원인
- 어느 DB에 어느 변경이 적용됐는지 기록이 없었다.
- 로컬 initdb는 볼륨을 처음 만들 때만 돈다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 새 버전을 띄우면 스키마 변경이 한 번씩만 자동으로 적용되길 원한다.
- 바꿀 때는 새 `V<N>__*.sql`을 추가하고, 커밋한 V 파일은 고치지 않는다.

```mermaid
flowchart LR
  A["앱 기동"] --> F["Flyway"] --> H[("flyway_schema_history")]
  F --> V1["V1 기준선(테이블 43)"] --> V2["V2 BCrypt(자바)"] --> V3["V3 문서 형식"] --> Vn["… V14 잠금 삭제"]
  F -.로컬만.-> R["R__dev_seed.sql 개발 계정"]
  F --> I["InitialAdminCreator(Flyway 뒤)"]
```

## 3. 수용 기준
- 빈 DB: V1부터 적용, 개발 환경은 개발 계정까지. 운영은 초기 관리자.
- Flyway가 실패하면 앱이 뜨지 않는다.

## 4. 검증 시나리오
1. `down -v` → `up` → `flyway_schema_history`에 V1(과 이후 버전)·R 행.
2. 다시 기동 → 새로 적용되는 것 없음.

## 5. 기능 명세 및 설계
- 버전 고정: **Flyway 7.15.0**. Boot BOM의 8.5.13은 MySQL 지원이 별도 모듈이고, 모듈을 넣어도 Community Edition이 MySQL 5.7을 거부했다(`FlywayEditionUpgradeRequiredException`).
- `V1__baseline.sql` = 머리 주석 + 원본 DDL + 기본 데이터. 원본 SQL 파일과 날짜 이름 변경 SQL은 지웠다(WAR에 SQL이 들어가지 않음).
- `InitialAdminCreator`에 `@DependsOnDatabaseInitialization`(Flyway 뒤 실행).
- 지금까지의 버전: V1 기준선 · V2 BCrypt(자바) · V3 문서 형식 · V4 템플릿 형식 · V5 옛 원문 백업 · V6 홍보 메뉴 · V7 삭제 표시 · V8 삭제 칸 정리 · V9 React 메뉴 · V10 접근 IP 길이 · V11 옛 메뉴 이름 · V12 안 쓰는 테이블 13개 · V13 기본 문구 · V14 잠금 삭제.

## 6. 성능 목표 및 성공 지표
- 기동 때 이력 표 조회와 체크섬 검사. 지표: 손으로 돌리는 변경 SQL 0.

## 7. 관련 산출물
- `04_data/schema-management.md`, 데이터 사전 `04_data/data-dictionary.md`, `CLAUDE.md`(커밋한 V 파일은 고치지 않음)
