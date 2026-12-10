# 82. 그룹 관리자의 그룹 회원 관리 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-083 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/82-group-manager-members.md` |
| 검증 기록 | `04_verify/01_feature/82-group-manager-members.md` |
| 작성일 | 2026-12-10 |

## 결과 요약
| 파일 | 내용 |
|---|---|
| `web/user/myinfo/MyGroupService`(새) | `groups`(내가 그룹 관리자인 사용 중 그룹, 등급 3 아래면 빈 목록), `members`(번호·닉네임·이름·넣은 날·`manager`, 아이디 뺌), `add`, `remove`(그룹 관리자 본인이 들어 있으면 400). 모두 `requireOwned`: 그룹이 없거나 지웠으면 404, `canManage`(그룹 관리자 본인 + 등급 3 이상)가 아니면 403. 넣기·빼기·목록은 `AdminMemberService.addGroupUsers`·`removeGroupUsers`·`groupUsers`를 그대로 부른다(승인된 회원만, 100명, 이미 있으면 그대로, 빼면 사용 안 함) |
| `api/MyGroupApiController`(새) | `GET /api/me/groups`, `GET·POST·DELETE /api/me/groups/{groupIdx}/users`. 빼기의 `userIdxs`는 쉼표 목록(`ids`, 숫자가 아니면 400) |
| `AdminMemberDao`·`AdminMember.xml` | `ownedGroups`(`groupColumns`, `WE_GROUP_OWNER` = 본인, 사용 중) |
| `AdminMemberService` | 클래스 Javadoc에 "그룹 관리자 확인 뒤 `MyGroupService`도 부른다" 한 줄 |
| `MyGroupServiceTest`(새), `MyGroupApiControllerTest`(새) | 그룹 관리자 판정 2건(본인·등급 3/8/9 허용, 남·관리자의 남의 그룹·등급 1·등급 없음·관리자 없음·비로그인 거부), 번호 목록 읽기 2건 |
| `frontend/src/api/myinfo.ts` | `MyGroup`·`MyGroupMember`, `useMyGroups`·`useMyGroupMembers`·`useMyGroupMemberActions`(넣기·빼기 뒤 그룹·공간·대시보드 쿼리 다시 읽기) |
| `frontend/src/pages/MyInfoPages.tsx` | 내 정보 메뉴에 "내 그룹"(등급 3 이상), `MyGroupsPage`(관리하는 그룹이 여럿이면 고르기, 없으면 안내), `MyGroupPanel`(그룹 이름·설명, 회원 찾기 `UserPicker` → 고른 회원 넣기, 회원 표(그룹 관리자 배지, 본인은 고르기 칸 없음) → 고른 회원 빼기) |
| `frontend/src/App.tsx` | `/my/groups` |
| `MyInfoPages.test.tsx` | 등급 1에겐 메뉴 없음, 관리하는 그룹 없으면 안내, 넣기(POST 본문·CSRF 헤더·알림)·빼기(DELETE 주소)·이름 글자 출력·본인 고르기 없음 3건 |
| `99_toolchain/permission/group-manager.sh`(새) | 시험 계정으로 31줄 확인, 만든 그룹 회원 행은 끝에 지움 |
| 기획 문서 | `permission-matrix.md`(등급 3 설명, 내 정보 표, 관리자 표), `api-conventions.md`(API 4행), `runtime-architecture.md` 화면 표, `code-map.md`(내 그룹 행), `admin-guide.md` 3장, 용어집 "그룹 관리자", `code-index.md`(다시 만듦), 권한 도구 README |
| 앞 작업 기록 | 45의 02_plan·03_build 헤더 `이후 변경`에 82 |

- 계획에 적었던 `permission/write.sh` 행 추가는 하지 않았다. `write.sh`의 역할(stranger·viewer·editor·owner·admin, 시드 DB)에는 그룹 관리자가 없어서, 시험 계정으로 도는 새 도구 `group-manager.sh`로 대신했다.
- 서버의 권한 검사(`SpacePermissionService`)는 바꾸지 않았다. 그룹 회원 행이 바뀌면 다음 요청부터 그대로 반영된다(R-068).
- 개발 DB의 그룹 회원은 바꾸지 않았다(도구가 넣고 뺀 행은 지움). 튼튼이는 아직 개발팀 그룹 회원이 아니다.
