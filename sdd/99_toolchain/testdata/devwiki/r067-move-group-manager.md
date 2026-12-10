<!--
title: [개선 보고서] R-067 그룹 관리자(등급 3·8)의 위키 이동 권한
tags: 개선보고서, R-067, 이동, 권한, SQL
by: admin
stage: s13
req: R-067
summary: 등급 3·8은 자기가 관리하는 그룹 공간의 남의 문서도 옮김. 그룹 공간 판정 쿼리 추가
-->
# [개선 보고서] R-067 그룹 관리자(등급 3·8)의 위키 이동 권한

| 항목 | 내용 |
|---|---|
| 요구사항 | R-067 (2026-12-09) |
| 작업 기록 | `sdd/02_plan/01_feature/66-wiki-move-group-manager.md` |
| 커밋 | `59456d3` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "3,8 또한 본인이 관리하는 그룹에 속해있는 문서라면 이동 권한을 부여해."
- 확인 질문의 답: **그룹 공간의 문서**. 내가 관리하는 그룹이 공간 권한 목록(`WE_SPACE_GROUP`)에 들어 있는 공간의 문서다.
  - 고르지 않은 안: "그룹 회원이 쓴 문서"(기본 그룹 1번의 관리자가 거의 모든 문서를 옮기게 됨).

### 분석
- R-066은 처음 쓴 사람·등급 9만 옮겼다. 팀 공간을 정리하는 팀장(그룹 관리자)이 팀원 문서를 옮길 수 없었다.
- 판정 기준을 공간 권한 판정(`SpacePermissionService`)과 맞춘다.
  - **지금 공개 범위가 GROUP일 때의 그룹 행만** 친다(범위를 바꾼 뒤 남은 옛 행은 치지 않음).
  - 그룹이 **사용 중**이어야 한다(R-068과 같은 기준).
- 양쪽 공간 수정 권한 규칙은 그대로다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 운영팀장(등급 3, 운영팀 그룹 관리자)은 **운영팀 공간의 팀원 문서를 정리해 옮기고** 싶다.

### 증상과 재현
1. `t03.opslead`(운영팀장)로 `[시험] 권한 3 운영팀`의 운영담당 문서를 연다.
2. 개선 전: 처음 쓴 사람이 아니어서 **이동 버튼이 없었다**.

{{shot:group-manager-move|개선 후: 운영팀장에게 운영담당이 쓴 문서의 "이동" 버튼이 보인다}}

### 흐름
```mermaid
flowchart TD
  A[이동 요청] --> B{원래 공간 수정 권한?}
  B -->|아니오| X[403]
  B -->|예| C{등급 9 또는 처음 쓴 사람?}
  C -->|예| OK[옮길 공간 수정 권한 확인 → 이동]
  C -->|아니오| D{등급 3·8?}
  D -->|아니오| X
  D -->|예| E{"내가 관리하는 사용 중 그룹이<br/>이 공간의 지금 공개 범위 그룹 행에?"}
  E -->|예| OK
  E -->|아니오| X
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 등급 3·8 회원이 관리하는 그룹 공간의 남의 문서는 이동 버튼이 보이고 옮길 수 있다(옮길 공간 수정 권한 필요는 그대로) | 단위 테스트, 브라우저 `wikimove` |
| AC2 | 그룹 공간이 아니거나(전체 공개·다른 그룹·남은 옛 행) 그룹이 사용 중이 아니면 403, 버튼 없음 | 단위 테스트, 브라우저 `wikimove` |
| AC3 | 등급 1은 그룹 관리자여도 남의 문서를 옮기지 못한다 | 단위 테스트 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 팀장이 팀원 문서 이동
1. `t03.opslead`로 `[시험] 권한 3 운영팀` → 운영담당이 쓴 문서 → **이동**.
2. 같은 공간의 다른 부모 아래로 옮긴다.
- 기대 결과: 성공.

### TC2. 다른 팀 공간
1. `t03.opslead`로 `[시험] 권한 1 전체 공개`의 남의 문서를 연다.
- 기대 결과: 이동 버튼 없음(그룹 공간 아님).

### TC3. 등급 1 그룹 관리자
1. 단위 테스트: 등급 1 + 그룹 관리자 → `decideMove` false.

## 5. 기능 명세 및 설계
### 바꾼 파일
- `WikiMoveService`(`decideMove`·`canMove`), `WikiMoveDao`, `WikiMove.xml`(`managesSpaceGroup`), `MarkdownWikiApiController`

### 전후 비교 (Java)
```diff
- /** 원래 공간 수정 권한(canEditSource)이 있을 때 처음 쓴 사람 또는 등급 9 */
- public static boolean canMove(MemberSessionVo user, Object authorIdx, boolean canEditSource) {
+ public static boolean decideMove(MemberSessionVo user, Object authorIdx, boolean canEditSource, boolean managesSourceGroup) {
+     if (!canEditSource || user == null || user.isGuest() || user.getWeUserIdx() == null) return false;
+     return isAdminOrAuthor(user, authorIdx) || (isGroupManagerGrade(user) && managesSourceGroup);
+ }
+ /** 그룹 공간 조회는 등급 9·처음 쓴 사람이 아닌 등급 3·8일 때만 한다 */
+ public boolean canMove(MemberSessionVo user, int sourceSpaceIdx, Object authorIdx, boolean canEditSource) {
+     if (isAdminOrAuthor(user, authorIdx)) return true;
+     return isGroupManagerGrade(user) && dao.managesSpaceGroup(user.getWeUserIdx(), sourceSpaceIdx);
+ }
```
### 새 SQL
```sql
-- WikiMove.managesSpaceGroup: 내가 관리하는 사용 중 그룹이 그 공간의 지금 공개 범위에 맞는 그룹 행에 있는지
SELECT COUNT(*) FROM WE_SPACE s
  JOIN WE_SPACE_GROUP sg ON sg.WE_SPACE_IDX = s.WE_SPACE_IDX
  JOIN WE_GROUP_INFO g ON g.WE_GROUP_IDX = sg.WE_GROUP_IDX
 WHERE s.WE_SPACE_IDX = #{spaceIdx} AND g.WE_GROUP_OWNER = #{userIdx} AND g.WE_USE_YN = 'Y'
   AND ( (s.WE_VIEW_PRIVACY = 'GROUP' AND sg.WE_VIEW_PERMIT = 1 AND sg.WE_INSERT_PERMIT = 0 AND sg.WE_EDIT_PERMIT = 0)
      OR (s.WE_EDIT_PRIVACY = 'GROUP' AND sg.WE_VIEW_PERMIT = 0 AND sg.WE_INSERT_PERMIT = 1 AND sg.WE_EDIT_PERMIT = 1) )
```

## 6. 성능 목표 및 성공 지표
- 새 쿼리는 위키 보기 화면(`canMove`)마다 등급 3·8 회원에게만 한 번 실행된다. 목표: 위키 보기 응답에 체감 지연 없음(수 ms).

{{plan:r067-manages}}

- 해석: `s`는 기본 키(`const`)로 한 행, `sg`는 공간 권한 행이 적어 전체 스캔이어도 비용이 작다. `g`는 기본 키 조인. 등급 9·처음 쓴 사람은 이 쿼리를 아예 부르지 않는다.

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 권한 표 | 위키 이동: 등급 3·8 + 관리하는 그룹 공간 | 반영(`permission-matrix.md`) |
| 사용자 매뉴얼 "위키 이동" | 그룹 관리자 행 추가 | 반영(기본공간 15번 문서) |
| 시험 계정 안내 | 개발팀장·운영팀장의 이동 권한 | 반영(`[시험] 권한 1` 안내 문서) |
