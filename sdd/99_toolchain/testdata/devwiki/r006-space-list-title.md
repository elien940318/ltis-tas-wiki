<!--
title: [개선 보고서] R-006 전체 공간 보기에서 공간 제목이 비어 나옴
tags: 개선보고서, R-006, 0단계, 버그, SQL, MySQL
by: admin
stage: s00
req: R-006
summary: MySQL 5.7 derived_merge로 HashMap 키가 대문자가 되어 화면 값이 빔 → 파생 테이블 컬럼에 별칭
-->
# [개선 보고서] R-006 전체 공간 보기에서 공간 제목이 비어 나옴

| 항목 | 내용 |
|---|---|
| 요구사항 | R-006 (2026-11-22) |
| 단계 | 0단계 출발점 |
| 커밋 | `1845416` |
| 작업 기록 | `sdd/*/01_feature/05-fix-space-list-title.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
전체 공간 보기(`/space`)와 대시보드 최근 공간에서 제목·개설일·개설자가 비어 있고, 제목을 눌러도 이동하지 않았다.
### 원인
- 쿼리가 파생 테이블(`FROM (SELECT ...) a`)의 컬럼을 별칭 없이 고른다.
- MySQL 5.7부터 `derived_merge`가 켜져 있으면 결과 컬럼 이름이 테이블 정의의 대문자(`WE_SPACE_NAME`)로 돌아온다.
- 결과를 `HashMap`으로 받으므로 키가 대문자가 되어 화면의 `${list.we_space_name}`(소문자)이 비었다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 전체 공간 목록에서 공간 이름을 보고 눌러 들어가고 싶다.
- DB 설정(`derived_merge=off`)에 기대지 않고 어느 MySQL 5.7+에서도 맞아야 한다.

```mermaid
flowchart LR
  Q["SELECT a.we_space_name FROM (서브쿼리) a"] -->|"derived_merge=on"| K["HashMap 키: WE_SPACE_NAME"]
  K --> J["JSP: list.we_space_name → 빈 값"]
  Q2["a.we_space_name AS we_space_name"] --> K2["키: we_space_name"] --> J2["제목 표시"]
```

## 3. 수용 기준
- 전체 공간 보기·관리자 공간 목록·대시보드 최근 공간에 제목·개설일·개설자·글 수가 나온다.
- HashMap을 돌려주는 다른 쿼리는 영향이 없다(21개를 `derived_merge` 켜고 끄고 비교).

## 4. 검증 시나리오
1. 전체 공간 보기 → 제목이 보인다 → 제목을 누르면 그 공간으로 간다.
2. 대시보드 "최근 공간"·"더보기" → 같다.

## 5. 기능 명세 및 설계
**개선 전** (`SpaceManage.getAllSpaceList`)
```sql
SELECT a.we_space_idx
     , a.we_space_name
     , a.we_ins_date
     , a.we_view_privacy
  FROM ( ... ) a
```
**개선 후**
```sql
SELECT a.we_space_idx    AS we_space_idx
     , a.we_space_name   AS we_space_name
     , a.we_ins_date     AS we_ins_date
     , a.we_view_privacy AS we_view_privacy
  FROM ( ... ) a
```
- 같은 규칙을 `CLAUDE.md` "꼭 지킬 것"에 넣었다(파생 테이블 컬럼에는 별칭).

## 6. 성능 목표 및 성공 지표
- 별칭만 붙여 실행 계획은 같다(별칭은 결과 이름만 바꾼다). 이 쿼리의 옛 화면은 9단계에서 React 공간 목록(`SpaceView.spaces`)으로 바뀌었다. 지금 쿼리의 실행 계획은 R-068 보고서에 있다.

## 7. 관련 산출물
- `runtime-architecture.md` "MySQL 5.7+ 호환 규칙", `CLAUDE.md`
