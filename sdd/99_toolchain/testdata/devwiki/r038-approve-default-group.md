<!--
title: [개선 보고서] R-038 관리자가 승인한 회원을 기본 그룹에 넣기
tags: 개선보고서, R-038, 3단계, 계정, SQL
by: admin
stage: s03
req: R-038
summary: 메일 인증 때 하던 기본 그룹 가입이 R-033 뒤 빠져 기본 공간이 안 보이던 회귀를 승인 처리에서 함께 넣어 고침
-->
# [개선 보고서] R-038 관리자가 승인한 회원을 기본 그룹에 넣기

| 항목 | 내용 |
|---|---|
| 요구사항 | R-038 (2026-11-23, R-033 회귀) |
| 단계 | 3단계 |
| 커밋 | `2157655` |
| 작업 기록 | `sdd/*/01_feature/14-approve-default-group.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
R-033 뒤 승인한 회원이 기본 공간(기본 그룹 공개)을 볼 수 없었다.
### 원인
예전에는 메일 인증 처리(`updateUserAuth`)가 기본 그룹(1번)에 회원을 넣었다. 메일 인증을 지우면서 그 동작도 사라졌다.

## 2. 사용자 스토리 및 상세 요구사항
- 승인된 회원으로서, 로그인하면 기본 공간이 보여야 한다.
- 관리자가 기본 그룹에서 뺀 회원(사용 중지)을 다시 살리지 않는다.

```mermaid
flowchart LR
  A["승인(대기 회원만 1행 변경)"] -->|"1행"| G{"그룹 1에 그 회원 행 있음?"}
  G -->|"없음"| I["넣기(입력자 = 승인한 관리자)"]
  G -->|"있음(N 포함)"| S["그대로"]
```

## 3. 수용 기준
- 승인하면 `we_group_user`에 (그룹 1, 회원, Y, 승인한 관리자)가 생긴다. 두 번 승인하면 FAIL.
- 기존 DB 정리 SQL을 두 번 실행해도 같다(뒤에 Flyway V1에 포함).

## 4. 검증 시나리오
1. 새 회원 가입 → 승인 → 로그인 → 기본 공간이 보인다.
2. 관리자가 그 회원을 그룹에서 빼고 다시 승인 시도 → FAIL, 그룹은 그대로.

## 5. 기능 명세 및 설계
**개선 후** (`AdminManage.insertDefaultGroupUser`)
```sql
INSERT INTO we_group_user (we_group_idx, we_user_idx, we_use_yn, we_ins_date, we_ins_user)
SELECT 1, #{weUserIdx}, 'Y', now(), #{insUserIdx}
FROM   dual
WHERE  NOT EXISTS (SELECT 1 FROM we_group_user WHERE we_group_idx = 1 AND we_user_idx = #{weUserIdx})
```
- 지금은 `AdminMemberService` 한 트랜잭션에서 승인과 그룹 넣기를 한다(9단계 45).

## 6. 성능 목표 및 성공 지표
- 승인 1건에 INSERT…SELECT 1개(`NOT EXISTS`는 그룹 회원 수십 행 스캔). 별도 실행 계획 비교는 하지 않았다.

## 7. 관련 산출물
- 관리자 업무 안내 가입 승인, 회귀 F9
