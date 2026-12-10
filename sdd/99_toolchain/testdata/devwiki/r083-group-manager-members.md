<!--
title: [개선 보고서] R-083 그룹 관리자의 그룹 회원 관리
tags: 개선보고서, R-083, 그룹, 권한, 내정보
by: admin
stage: s13
req: R-083
summary: 관리자만 하던 그룹 회원 넣기·빼기를, 그룹 관리자(등급 3 이상)가 내 정보의 "내 그룹"에서 자기 그룹에 한해 직접 하도록
-->
# [개선 보고서] R-083 그룹 관리자의 그룹 회원 관리

| 항목 | 내용 |
|---|---|
| 요구사항 | R-083 (2026-12-10) |
| 작업 기록 | `sdd/02_plan/01_feature/82-group-manager-members.md` |
| 커밋 | `287e0e6` |
| 상태 | 완료 |

## 1. 개선 (개발 배경 및 목적)
> 개요, 원인

### 요청 내용
- "개발팀장 계정으로 로그인한 뒤 개발자 그룹에 튼튼이를 추가하고싶어. 어떤 시나리오로 진행해서 추가할 수 있어 ?" → 지금은 관리자만 그룹 회원을 다룬다고 설명(방법 1 관리자 화면, 2 공간에만 초대, 3 기능 추가) → "공간과 그룹의 차이가 머야" → **"방법 3으로 R-083 진행해줘."**

### 분석
- 그룹 회원 API(`/api/admin/groups/{n}/users`)와 화면은 관리자(등급 9) 전용이었다(R-019 9-4).
- 그룹 관리자(`WE_GROUP_OWNER`)라는 이름이 있지만 하는 일은 "자기 그룹 공간의 남의 위키 이동"(R-067)뿐이었다. 팀장이 팀원을 넣으려면 관리자에게 부탁해야 했다.
- 공간은 "문서를 담는 곳", 그룹은 "회원 명단"이다. 공간의 보기·수정 범위가 "그룹"이면 그룹 명단이 곧 권한이라, 그룹에 넣으면 **그 그룹을 쓰는 모든 공간 권한이 한꺼번에** 생긴다.

## 2. 사용자 스토리 및 상세 요구사항 (User stories & Functional Specs)
> 개선 내용

### 사용자 스토리
- 팀장(그룹 관리자)은 새 팀원이 오면 관리자를 거치지 않고 팀 그룹에 넣어, 팀 공간을 바로 보고 고치게 하고 싶다.

### 상세 요구사항
- 내 정보 메뉴 "내 그룹"(`/app/my/groups`, 등급 3 이상에게만 메뉴).
- 자기가 그룹 관리자인 사용 중 그룹의 회원 목록(닉네임·이름·넣은 날, 그룹 관리자 배지), 회원 찾기로 넣기, 골라 빼기.
- 서버: 대상 그룹의 그룹 관리자 본인 + 등급 3 이상만(아니면 403), 없는 그룹 404, 그룹 관리자 본인 빼기 400. 넣기·빼기 규칙은 관리자 화면과 같은 서비스.
- 그룹 만들기·지우기·그룹 관리자 바꾸기는 지금처럼 관리자만.

### 흐름
```mermaid
flowchart LR
  subgraph 전
    L1[팀장] -->|부탁| A1[관리자] --> G1["관리자 → 그룹 → 회원 넣기"]
  end
  subgraph 후
    L2["팀장(그룹 관리자, 등급 3+)"] --> M2["내 정보 → 내 그룹"] --> C2{"내 그룹인가?"}
    C2 -->|예| G2["회원 넣기·빼기"] --> S2["그룹 공간 권한 바로 반영"]
    C2 -->|아니오| X2[403]
  end
```

## 3. 수용 기준
| AC | 수용 조건 | 확인 방법 |
|---|---|---|
| AC1 | 그룹 관리자는 자기 그룹 회원을 보고, 넣고, 뺄 수 있다 | 화면 테스트, `permission/group-manager.sh` |
| AC2 | 남의 그룹·등급 1은 403, 없는 그룹 404, 본인 빼기·빈 목록 400 | `MyGroupServiceTest`, `group-manager.sh` |
| AC3 | 넣으면 그 그룹 공간 권한이 바로 생기고 빼면 바로 없어진다 | `group-manager.sh` |
| AC4 | 등급 1에게는 메뉴가 없고, 관리하는 그룹이 없으면 안내만 | 화면 테스트 |

## 4. 검증 시나리오 (테스트 케이스)
### TC1. 팀장이 팀원 넣기
1. 개발팀장(`t02.devlead`)으로 로그인 → 내 정보 → 내 그룹.
2. "[시험] 개발팀"에서 회원 찾기 "튼튼이" → 고른 회원 넣기.
- 기대 결과: "1명을 넣었습니다." 튼튼이로 "[시험] 권한 2 개발팀" 공간이 열린다.

### TC2. 남의 그룹
1. 운영팀장(`t03.opslead`)으로 개발팀 그룹 회원 API를 부른다.
- 기대 결과: 403. DB 그대로.

### TC3. 빼기
1. 개발팀장이 튼튼이를 골라 빼기. 본인 줄에는 고르기 칸이 없다.
- 기대 결과: 튼튼이는 다시 개발팀 공간을 못 연다(403, R-068).

## 5. 기능 명세 및 설계
### 바꾼 파일
- 서버: `MyGroupService`(새, `web.user.myinfo`), `MyGroupApiController`(새), `AdminMemberDao.ownedGroups`, `AdminMember.xml`
- 화면: `MyInfoPages.tsx`(`MyGroupsPage`·`MyGroupPanel`, 메뉴), `api/myinfo.ts`, `App.tsx`
- 도구: `sdd/99_toolchain/permission/group-manager.sh`(31줄, 만든 행은 끝에 지움)

### 권한 판정 (Java)
```java
/** 그룹 관리자 본인이고 등급 3 이상인지 */
public static boolean canManage(MemberSessionVo user, Object ownerIdx) {
    return isManagerGrade(user) && sameUser(user.getWeUserIdx(), ownerIdx);
}

private Map<String, Object> requireOwned(MemberSessionVo user, int groupIdx) {
    Map<String, Object> group = dao.group(groupIdx);       // 사용 중 그룹만
    if (group == null) throw ApiException.notFound("그룹이 없습니다.");
    if (!canManage(user, group.get("ownerIdx"))) throw ApiException.forbidden();
    return group;
}
// 넣기·빼기는 관리자 화면과 같은 AdminMemberService.addGroupUsers·removeGroupUsers
```
### 쿼리 (SQL)
```sql
-- AdminMember.ownedGroups: 내가 그룹 관리자인 사용 중 그룹
SELECT ... FROM WE_GROUP_INFO g
  LEFT JOIN WE_USER u ON u.WE_USER_IDX = g.WE_GROUP_OWNER
 WHERE g.WE_USE_YN = 'Y' AND g.WE_GROUP_OWNER = #{userIdx}
 ORDER BY g.WE_GROUP_NAME, g.WE_GROUP_IDX
```

## 6. 성능 목표 및 성공 지표
- 그룹 목록은 그룹 관리자 조건 한 번(그룹 수가 적어 전체 훑기도 무시할 수준). 회원 목록·넣기·빼기는 관리자 화면과 같은 쿼리.
- 성공 지표: 팀원 넣기에 관리자가 끼지 않는다. 넣은 즉시 공간 권한이 반영된다(다음 요청부터).

## 7. 관련 산출물
| 산출물 | 바꿀 내용 | 상태 |
|---|---|---|
| 권한 표 | 등급 3 설명, 내 그룹 행, 관리자 표 | 반영(`permission-matrix.md`) |
| API 규칙 | `/api/me/groups/**` 4행 | 반영(`api-conventions.md`) |
| 관리자 매뉴얼 | 그룹 관리자가 내 그룹에서 회원 관리 | 반영(`admin-guide.md`) |
| 기능 지도 | 내 그룹 행 | 반영(`code-map.md`) |
| 남은 위험 | 등급을 내려도 다시 로그인 전까지는 쓸 수 있음 | 기록(검증 기록) |
