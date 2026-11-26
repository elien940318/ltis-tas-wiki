# 14. 승인한 회원을 기본 그룹에 넣기 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-038 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계. R-033(메일 기능 제거, 관리자 승인)의 회귀 수정 |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `24-spring-boot`(변경 SQL `migration/20261123_approved_users_default_group.sql`을 Flyway 기준선 V1에 포함하고 파일은 지움), `45-admin-member-screens`(승인·기본 그룹 넣기를 `AdminMemberService` 한 트랜잭션으로) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/01_feature/14-approve-default-group.md` |
| 검증 기록 | `04_verify/01_feature/14-approve-default-group.md` |

## 배경
R-033 이전의 메일 인증 처리(`LoginServiceImpl.updateUserAuth`, 커밋 `3853fa0^`)는 인증할 때 회원을 기본 그룹에 넣었다(`new WeGroupUser(1, 회원번호)`, 같은 트랜잭션). R-033에서 만든 관리자 승인(`POST /admin/user/approve` → `AdminManage.approveUser`)은 `WE_USER_AUTH_YN`만 바꾼다. 그래서 승인한 회원이 기본 그룹(1번)에 없다.

## 영향
- 그룹으로 공개한 공간(`we_space_group`과 `we_group_user` 조인: `MainManage.xml`, `SpaceManage.xml`)에 승인한 회원이 접근하지 못한다.
- 관리자 그룹별 회원 목록(`AdminManage.xml`의 `we_group_user` 조인)에 나오지 않는다.

## 조사 결과
- `we_group_user`에는 기본 키·고유 제약이 없다. 그룹에서 뺄 때는 행을 지우지 않고 `WE_USE_YN='N'`으로 바꾼다(`deleteGroupUserDWR`, `deleteUserInGroupDWR`).
- 예전 처리는 등급을 1로, 방문일·포인트(1)도 다시 썼다. 가입(`registUser`)이 이미 등급 1(`NEW_USER_GRADE`)로 프로필을 만들기 때문에 등급은 같다. 방문일·포인트는 로그인 때 갱신되므로 이번에는 그룹만 다룬다.
- 로컬 개발 DB에는 R-033 이후 승인한 회원이 없다(검증용 newbie 계정은 지웠음). 개발 사용자 2번은 그룹 1 행이 두 개다(이번 범위 아님, 중복을 만들지 않도록 아래처럼 막는다).

## 결정
- 승인할 때 같은 트랜잭션에서 기본 그룹(1번)에 넣는다. 승인 쿼리가 실제로 1행을 바꿨을 때만 넣는다.
- 넣는 쿼리는 그룹 1에 그 회원의 행이 없을 때만 넣는다(`INSERT ... SELECT ... WHERE NOT EXISTS`). 관리자가 그룹에서 뺀 회원(`WE_USE_YN='N'` 행)은 되살리지 않는다.
- 입력자(`WE_INS_USER`)는 승인한 관리자로 적는다(예전에는 회원 본인). 그래서 `approveUser`에 승인자 번호를 넘긴다.
- 이미 R-033 이후에 승인한 회원을 위한 정리 SQL을 `migration/20261123_approved_users_default_group.sql`로 둔다. 승인된 회원(`Y`) 중 그룹 1에 행이 하나도 없는 회원을 넣는다. 두 번 실행해도 결과가 같다.

## 범위
**포함**: `AdminUserService(Impl).approveUser`, `AdminUserDao(Impl)`, `AdminManage.xml`(쿼리 1개 추가), `GroupController`(승인자 전달), 정리 SQL, 문서(아키텍처 회원 절, 회귀 F9)

**제외**: `we_group_user`의 중복 행 정리와 고유 제약 추가(R-029 스키마 정리), 회원 가입·승인 화면

## 완료 기준
- [x] 가입 → 승인 → `we_group_user`에 (1, 회원, `Y`, 입력자=관리자) 1행
- [x] 이미 승인된 회원을 다시 승인하면 FAIL이고 그룹 행이 늘지 않음
- [x] 정리 SQL: 그룹 1 행이 없는 승인 회원만 들어가고, 두 번 실행해도 행이 늘지 않음
- [x] 승인한 회원이 그룹 1로 공개한 공간 목록 조회에 포함됨(관리자 그룹별 회원 목록 DWR `AdminUserService.getUserListByGroup(1)`)
- [x] B1, B2, B4(16건 실패 0), F1, F9, F10, D1
- [x] 줄바꿈이 바뀐 파일 없음
- [x] 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B4 | 서비스·DAO 시그니처 변경 |
| ✅ | F1·F9 | 가입·승인·로그인 흐름 |
| ✅ | F10 | 가입 시나리오의 로그 |
| ✅ | D1 | 매퍼 쿼리 추가 |
| ✅ | D2 | 스키마는 그대로, 데이터 정리 SQL 추가(`migration/`) |
| ⛔ | S·F2~F8 | 공통 레이아웃·위키·업로드·인스톨러와 무관 |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-038 진행)
- [x] 2. 승인 처리 수정, 정리 SQL
- [x] 3. 검증
- [x] 4. sdd 기록, 커밋·푸시
- [x] 5. 대시보드 갱신

## 검증 방법
`04_verify/01_feature/14-approve-default-group.md`에 기록한다.
