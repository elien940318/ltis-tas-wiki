# 67. 지운 그룹·뺀 그룹 회원이 공간 권한을 계속 받는 문제 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-068 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/09_security/67-inactive-group-access.md` |
| 검증 기록 | `04_verify/09_security/67-inactive-group-access.md` |
| 작성일 | 2026-12-09 |

## 결과 요약
- 공간 권한은 이제 사용 중인 그룹의 사용 중인 그룹 회원에게만 준다. 관리자 회원·그룹 화면에 보이는 그룹과 그룹 회원만 권한을 받는다.
  - 그룹에서 뺀 회원과 지운 그룹의 회원은 그 그룹으로 받던 공간 조회·수정 권한을 잃는다.
  - 그 공간은 목록(공간 목록, 검색, 대시보드 등 `viewableSpace`를 쓰는 곳)에서도 빠진다.
- 공간 정보의 구성원 표시와 설정 화면의 고른 그룹에서 지운 그룹을 뺐다.
- 자바 코드·스키마·화면은 바꾸지 않았다. 쿼리 3개 파일만 고쳤다.

## 쿼리
| 쿼리 | 바꾼 것 |
|---|---|
| `SpaceManage.checkGroupIntoMe`(권한 판정) | `we_group_info` 조인, `b.we_use_yn = 'Y'`, `g.we_use_yn = 'Y'` |
| `SpaceManage.viewableSpace`(목록 조각, 조회·수정 그룹 2곳) | `we_group_info` 조인, `vgu.we_use_yn = 'Y'`, `vgi.we_use_yn = 'Y'` |
| `SpaceView.granted`(공간 목록 `joined`, 공간 정보 `granted`, 2곳) | `WE_GROUP_INFO` 조인, `ggu.WE_USE_YN = 'Y'`, `ggi.WE_USE_YN = 'Y'` |
| `SpaceView.members`(공간 정보 구성원) | 그룹 줄에 `g.WE_USE_YN = 'Y'` |
| `SpaceSettings.selectedGroups`(설정의 고른 그룹) | `g.WE_USE_YN = 'Y'`. 저장하면 지운 그룹의 권한 행도 없어진다(저장은 행을 지우고 다시 넣는다) |
- 그룹을 지우면 그룹 회원 행도 사용 안 함이 되지만(45), 그룹 조건도 함께 넣었다. 옛 데이터에서 그룹만 사용 안 함인 경우를 막기 위해서다.
- 범위 밖: `SpaceManage.getGroupParticipant`는 부르는 곳이 없어 그대로 두었다.

## 테스트
- 브라우저 `99_toolchain/browser/csrf-check.js`에 새 단계 `groupaccess`(5단계)를 넣었다.
  - 그룹 회원은 보기·쓰기 가능
  - 그룹에서 빼면 403, 목록·검색에서 빠짐
  - 다시 넣으면 권한이 돌아옴
  - 그룹을 지우면 403, 구성원·설정에 지운 그룹이 없음
  - README에 사용법을 적었다.
- 쿼리만 바꿔서 자바 단위 테스트는 더하지 않았다(쿼리는 단위 테스트에서 실행되지 않는다).

## 문서
- `runtime-architecture.md` "공간 권한": 사용 중인 그룹·그룹 회원만
- 회귀 F45, 대장 R-068
- 23(공간 권한)·45(관리자 회원·그룹 화면)의 02_plan·03_build 헤더에 `이후 변경`
