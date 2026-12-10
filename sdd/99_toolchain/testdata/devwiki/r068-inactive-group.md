<!--
title: [개선 보고서] R-068 지운 그룹·뺀 회원이 그룹 공간 권한을 계속 받던 문제
tags: 개선보고서, R-068, 보안, 권한, SQL
by: t02.devlead
stage: s13
req: R-068
summary: 권한 판정·목록 조각·구성원 쿼리에 그룹·그룹 회원 사용 여부 조건. 전후 실행 계획 비교
-->
# [개선 보고서] R-068 지운 그룹·뺀 회원이 그룹 공간 권한을 계속 받던 문제

| 항목 | 내용 |
|---|---|
| 요구사항 | R-068 (2026-12-09, R-067 검증 중 발견) |
| 작업 기록 | `sdd/02_plan/09_security/67-inactive-group-access.md` |
| 커밋 | `dc85995` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- R-067 검증 중 발견한 보안 문제. 팀에서 빠진 사람이 팀 공간 문서를 계속 보고 고칠 수 있다(정보 노출·무단 수정).

### 분석
- 관리자가 그룹을 지우거나 그룹에서 회원을 빼면 행을 지우지 않고 **사용 안 함(`WE_USE_YN='N'`)** 으로 바꾼다.
  - 그룹 삭제: `WE_GROUP_INFO`와 그 그룹의 `WE_GROUP_USER` 모두
  - 회원 빼기: 그 회원의 `WE_GROUP_USER`
- 그런데 공간 권한을 판정하는 쿼리 4곳이 **사용 여부를 보지 않았다**.
  - `SpaceManage.checkGroupIntoMe`(공간 하나 조회·수정 판정), `SpaceManage.viewableSpace`(여러 공간 목록 조각)
  - `SpaceView.granted`(가입한 공간 목록), `SpaceSettings.selectedGroups`(설정의 고른 그룹)

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 관리자는 **그룹에서 회원을 빼면 그 즉시** 그 그룹 공간을 볼 수 없게 하고 싶다.

### 증상과 재현
1. `t04.dev`(개발팀)로 `[시험] 권한 2 개발팀`을 연다. → 보인다(정상).
2. 관리자 → 그룹 → `[시험] 개발팀`에서 `t04.dev`를 뺀다.
3. `t04.dev`로 다시 연다.
4. 개선 전: **여전히 보이고 고칠 수 있었다.** 개선 후: 권한 없음 안내.

{{shot:group-allowed|그룹 회원(t04.dev)에게는 개발팀 공간이 보인다}}

{{shot:group-denied|그룹 밖 회원(t08.staff)은 "이 공간을 볼 권한이 없습니다". 그룹에서 뺀 회원도 개선 후 이 화면이 된다}}

### 흐름
```mermaid
flowchart LR
  A[공간 열기] --> B{그룹 공개 공간?}
  B -->|예| C["WE_SPACE_GROUP ⋈ WE_GROUP_USER<br/>⋈ WE_GROUP_INFO"]
  C --> D{"그룹 회원 사용 중?<br/>그룹 사용 중?"}
  D -->|둘 다 Y| OK[보기·수정]
  D -->|하나라도 N| NO[권한 없음 / 목록에서 빠짐]
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 그룹에서 뺀 회원은 그 그룹으로 받던 조회·수정 권한을 잃고, 공간 목록·검색 목록에서도 빠진다 | 브라우저 `groupaccess` |
| AC2 | 지운 그룹의 회원도 같다. 공간 정보의 구성원과 설정의 고른 그룹에 지운 그룹이 나오지 않는다 | 브라우저 `groupaccess` |
| AC3 | 다시 넣은 회원과 사용 중인 그룹의 회원은 전처럼 권한을 받는다 | 브라우저 `groupaccess` |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 회원 빼기
1. 재현 1~3을 한다.
- 기대 결과: 권한 없음 안내, 전체공간보기에 개발팀 공간 없음, 검색에 그 공간 문서 없음.

### TC2. 다시 넣기
1. 관리자가 `t04.dev`를 다시 넣는다.
- 기대 결과: 다시 보이고 고칠 수 있다.

### TC3. 그룹 삭제
1. 시험용 그룹을 만들어 공간에 연결한 뒤 그룹을 지운다.
- 기대 결과: 회원 모두 권한 없음, 공간 설정의 고른 그룹에서 사라진다.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `SpaceManage.xml`, `SpaceView.xml`, `SpaceSettings.xml`(자바·스키마·화면 변경 없음)

### 전후 비교 (SQL, `SpaceManage.viewableSpace`의 그룹 조건)
```diff
- OR (vs.we_view_privacy = 'GROUP' AND EXISTS (SELECT 1 FROM we_space_group vg
-       INNER JOIN we_group_user vgu ON vg.we_group_idx = vgu.we_group_idx
-     WHERE vg.we_space_idx = vs.we_space_idx AND vgu.we_user_idx = #{viewerIdx} AND vg.we_view_permit = 1))
+ OR (vs.we_view_privacy = 'GROUP' AND EXISTS (SELECT 1 FROM we_space_group vg
+       INNER JOIN we_group_user vgu ON vg.we_group_idx = vgu.we_group_idx
+       INNER JOIN we_group_info vgi ON vgi.we_group_idx = vg.we_group_idx
+     WHERE vg.we_space_idx = vs.we_space_idx AND vgu.we_user_idx = #{viewerIdx}
+       AND vgu.we_use_yn = 'Y' AND vgi.we_use_yn = 'Y' AND vg.we_view_permit = 1))
```
### 전후 비교 (SQL, `SpaceManage.checkGroupIntoMe`)
```diff
  FROM we_space_group a
  INNER JOIN we_group_user b ON a.we_group_idx = b.we_group_idx
+ INNER JOIN we_group_info g ON g.we_group_idx = a.we_group_idx
  WHERE a.we_space_idx = #{spaceIdx} and b.we_user_idx = #{userIdx}
+   and b.we_use_yn = 'Y'
+   and g.we_use_yn = 'Y'
```

## 6. 성능 목표 및 성공 지표
- 목표: 조인이 하나 늘어도 공간 목록 응답이 전과 같은 수준(차이 1ms 안팎).
- 같은 개발 DB에서 공간 목록 쿼리(`SpaceView.spaces`, 보는 사람 t06.both)를 전후로 20회씩 실행했다.

**개선 전**

{{plan:r068-before}}

**개선 후**

{{plan:r068-after}}

- 해석: 개선 후에는 `vgi`(`WE_GROUP_INFO`)가 **기본 키 `eq_ref` 조인**으로 붙는다. 그룹 하나당 한 행만 더 읽으므로 비용이 거의 늘지 않았다. 두 측정의 평균 차이는 측정 오차 범위다.
- `vg`·`vgu`는 인덱스가 없어 전체 스캔이지만 그룹 권한 행이 수십 건이라 영향이 작다. 그룹이 수천 개가 되면 `WE_GROUP_USER(WE_USER_IDX)` 인덱스를 검토한다.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 권한 표 | 그룹 권한은 사용 중인 그룹·그룹 회원만 | 반영(`permission-matrix.md`) |
| 개발 규칙(CLAUDE.md) | 그룹 행으로 권한을 볼 때 `WE_USE_YN='Y'`를 함께 본다 | 반영 |
| 관리자 매뉴얼 "그룹 관리" | 빼면 바로 권한이 없어진다 | 반영(운영 매뉴얼 12번 문서) |
