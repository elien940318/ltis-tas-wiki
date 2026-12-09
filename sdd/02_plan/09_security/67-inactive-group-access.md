# 67. 지운 그룹·뺀 그룹 회원이 공간 권한을 계속 받는 문제 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-068 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 10단계 뒤 보안 보강(사용자 요구, 2026-12-09) |
| 상태 | 완료 (2026-12-09) |
| 선행 작업 | `23-space-permission`(R-043 권한 판정), `36-space-manage-screens`(공간 설정), `45-admin-member-screens`(그룹 삭제·회원 빼기를 사용 안 함으로) |
| 작성일 | 2026-12-09 |
| 구현 기록 | `03_build/09_security/67-inactive-group-access.md` |
| 검증 기록 | `04_verify/09_security/67-inactive-group-access.md` |

## 문제 (66 검증 중 발견, 2026-12-09)
- 관리자가 그룹을 지우거나 그룹에서 회원을 빼면 행을 지우지 않고 사용 안 함(`WE_USE_YN='N'`)으로 바꾼다(45).
  - 그룹 삭제: `WE_GROUP_INFO`와 그 그룹의 `WE_GROUP_USER` 모두
  - 회원 빼기: 그 회원의 `WE_GROUP_USER`
- 그런데 공간 권한을 판정하는 쿼리는 사용 여부를 보지 않는다. 그래서 지운 그룹의 회원이나 그룹에서 뺀 회원이 그룹 공간을 계속 보고 고친다.
- 사용자 영향: 팀에서 빠진 사람이 팀 공간 문서를 계속 보고 고칠 수 있다(정보 노출·무단 수정).

## 고칠 곳 (조사)
| 쿼리 | 쓰는 곳 | 고칠 것 |
|---|---|---|
| `SpaceManage.checkGroupIntoMe` | `SpacePermissionService`(조회·수정 판정, 모든 공간 API) | 그룹 회원·그룹 사용 중 |
| `SpaceManage.viewableSpace`(조각) | 목록 쿼리 14곳(대시보드·위키 목록·검색·공간 목록·회원 목록 등) | 같음 |
| `SpaceView.granted`(조각) | 공간 목록 `joined`, 공간 정보의 `granted` | 같음 |
| `SpaceView.members` | 공간 정보의 조회·수정 구성원 표시 | 지운 그룹을 빼기 |
| `SpaceSettings.selectedGroups` | 공간 설정 화면의 고른 그룹 | 지운 그룹을 빼기(지금은 지운 그룹이 고른 그룹으로 보이고, 그대로 저장하면 없는 그룹 400) |
- 조건은 관리자 회원·그룹 화면과 같게 `= 'Y'`로 한다(`AdminMember.xml`). 관리자 화면에 보이는 그룹과 그룹 회원만 권한을 받게 한다.
  - 개발 DB의 값: 그룹 회원 `Y` 4·`N` 2, 그룹 `Y` 1·`N` 1, 빈 값 없음. 엔티티 `WeGroupUser` 생성자와 그룹 넣기 쿼리도 `Y`를 넣는다.
- 범위 밖: `SpaceManage.getGroupParticipant`는 DAO에만 있고 부르는 곳이 없다. 고치지 않는다.

## 방식
- 다섯 쿼리에 조건을 더한다. 그룹 회원 조인에는 `gu.WE_USE_YN = 'Y'`, 그룹 사용 여부는 `WE_GROUP_INFO` 조인 `g.WE_USE_YN = 'Y'`.
  - 그룹을 지우면 회원 행도 사용 안 함이 되지만, 그룹 조건도 함께 둔다(옛 데이터에서 그룹만 사용 안 함인 경우).
- 자바 코드·스키마·화면은 바꾸지 않는다.

## 범위
- `SpaceManage.xml`, `SpaceView.xml`, `SpaceSettings.xml`
- 브라우저 새 단계 `groupaccess`(`99_toolchain/browser/csrf-check.js`, DB 백업 뒤)
  1. 관리자가 그룹(회원 user@ 포함)과 그 그룹 공개 공간(조회·수정 모두 그룹), 위키를 만든다.
  2. 회원: 공간 목록·공간 정보·위키 보기·검색에 나오고 위키를 고칠 수 있다.
  3. 관리자가 회원을 그룹에서 뺀다. 회원은 위키 보기 403, 수정 403, 공간 목록·검색에 나오지 않는다.
  4. 다시 넣으면 돌아온다.
  5. 그룹을 지운다. 회원은 다시 403이고, 공간 정보의 구성원과 설정 화면의 고른 그룹에 지운 그룹이 없다.
- 문서: `runtime-architecture.md`(공간 권한), 회귀 목록에 F45, 브라우저 README, 대장

## 회귀 범위
- 기본: B1·B2·B4
- 새 항목: F45(`groupaccess`)
- 영향: F16(공간 권한)·목록 쿼리 전반. `groupaccess`와 기존 브라우저 단계 `spaces`·`spacemanage`·`wikimove`로 본다.
- 권한 도구 `99_toolchain/permission/`은 시드 DB 전제라 지금 개발 DB에서 돌리지 않는다. 권한 행렬의 조건(회원 행·그룹 행) 자체는 바꾸지 않고 사용 여부 조건만 더하므로 위 단계로 대신한다.

## 완료 기준
| AC | 수용조건 | 확인 방법 |
|---|---|---|
| R-068-AC1 | 그룹에서 뺀 회원은 그 그룹으로 받던 공간 조회·수정 권한을 잃고, 공간 목록·검색 목록에서도 빠진다 | 브라우저 `groupaccess` |
| R-068-AC2 | 지운 그룹의 회원도 같다. 공간 정보의 구성원과 설정 화면의 고른 그룹에 지운 그룹이 나오지 않는다 | 브라우저 `groupaccess` |
| R-068-AC3 | 다시 넣은 회원과 사용 중인 그룹의 회원은 전처럼 권한을 받는다 | 브라우저 `groupaccess` |
| 회귀 | B4 실패 0, `groupaccess`·`spaces`·`spacemanage`·`wikimove` FAIL 0 | B4, 브라우저 |

## 실행 체크리스트
- [x] 조사·대장 등록
- [x] 쿼리 수정
- [x] 브라우저 단계 `groupaccess`
- [x] 검증(B4, 앱 기동, `groupaccess`·`spaces`·`spacemanage`·`wikimove`)
- [x] 문서·대장·커밋·푸시

## 진행 메모
- 2026-12-09: 계획 작성. 구현·검증 완료(구현·검증 기록 참고). 자바 코드는 바꾸지 않아 단위 테스트는 더하지 않았다.
