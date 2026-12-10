<!--
title: [개선 보고서] R-029 쓰지 않는 테이블 정리(V12)와 MySQL 8 전환 보류
tags: 개선보고서, R-029, 11단계, DB, Flyway
by: admin
stage: s11
req: R-029
summary: 기능을 지워 남은 테이블과 원본에서도 안 쓰던 테이블 13개를 V12로 삭제, 알림 테이블은 유지, MySQL 8은 보류
-->
# [개선 보고서] R-029 쓰지 않는 테이블 정리(V12)와 MySQL 8 전환 보류

| 항목 | 내용 |
|---|---|
| 요구사항 | R-029 (2026-11-26 일부 완료, 2026-12-07 보류) |
| 단계 | 11단계 |
| 커밋 | `de098d0` |
| 작업 기록 | `sdd/*/04_data/52-drop-unused-tables.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
로드맵 11단계는 MySQL 8 전환과 쓰지 않는 테이블 정리였다.
### 원인
- 메일·인스톨러·원격 패치를 지운 뒤 그 테이블이 남았고, 원본에서도 쓰는 코드가 없던 테이블이 있었다.
- MySQL 5.7은 2023-10 지원이 끝났지만, 사내 운영 DB를 바꾸는 부담이 커서 사용자가 보류했다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 데이터 사전과 실제 테이블이 같길 원한다.
- 알림 관련 테이블은 남긴다(사용자 결정).

```mermaid
flowchart TB
  A["V12 DROP TABLE IF EXISTS 13개"] --> B["메일 WE_SEND_MAIL, 인스톨러 WE_INSTALL_USER, 원격 패치 WE_PATCH·WE_LICENSE"]
  A --> C["원본에서도 안 씀: WE_BANNER·WE_FUNCTION·WE_MARKUP_TAG·WE_LOG·WE_USER_JOB·WE_USER_POSITION·WE_BBS_ATTACHMENT·WE_WIKI_VIEWER"]
  A --> D["옛 GRAPH 태그: WE_WIKI_GRAPH(47 뒤)"]
  K["남김: WE_ALARM_INFO·WE_USER_ALARM·WE_META_INFO"]
```

## 3. 수용 기준
- 테이블 44 → 31. 지운 테이블의 엔티티 4개·차트 정리 쿼리를 지웠다.
- 두 번 실행해도 안전(`IF EXISTS`).

## 4. 검증 시나리오
1. 개발 DB에 V12 적용 → 지운 테이블이 없다 → 앱 전체 회귀(F37).

## 5. 기능 명세 및 설계
**개선 후** (`V12__drop_unused_tables.sql` 일부)
```sql
DROP TABLE IF EXISTS WE_SEND_MAIL;      -- 메일 전송 내역 (메일 기능 삭제, R-033)
DROP TABLE IF EXISTS WE_PATCH;          -- 원격 패치 대상 파일 (R-042)
DROP TABLE IF EXISTS WE_INSTALL_USER;   -- 설치 사용자 정보 (웹 인스톨러 삭제, R-023)
DROP TABLE IF EXISTS WE_WIKI_GRAPH;     -- 옛 GRAPH 태그 차트 데이터 (옛 태그 파서 삭제, 47)
```

## 6. 성능 목표 및 성공 지표
- 해당 없음(삭제). MySQL 8 전환은 보류라 쿼리 실행 계획 변화 없음.

## 7. 관련 산출물
- 데이터 사전, `schema-management.md` 마이그레이션 표, 로드맵 11단계
