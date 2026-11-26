# 14. 승인한 회원을 기본 그룹에 넣기 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-038 |
| 계획 | `02_plan/01_feature/14-approve-default-group.md` |
| 이후 변경 | `24-spring-boot`(변경 SQL `migration/20261123_approved_users_default_group.sql`을 Flyway 기준선 V1에 포함하고 파일은 지움), `45-admin-member-screens`(승인·기본 그룹 넣기를 `AdminMemberService` 한 트랜잭션으로) |
| 검증 | `04_verify/01_feature/14-approve-default-group.md` |
| 구현일 | 2026-11-23 |

## 바꾼 것
| 파일 | 내용 |
|---|---|
| `AdminUserService` / `AdminUserServiceImpl` | `approveUser(weUserIdx)` → `approveUser(weUserIdx, approverIdx)`. 서비스가 쓰던 프로그래밍 방식 트랜잭션(`tx`) 안에서 승인하고, 1행이 바뀌었으면 기본 그룹에 넣는다. 예외가 나면 끝나지 않은 트랜잭션을 롤백하고 다시 던진다 |
| `AdminUserDao` / `AdminUserDaoImpl` | `insertDefaultGroupUser(weUserIdx, insUserIdx)` 추가(파라미터는 `HashMap`) |
| `AdminManage.xml` | `AdminManage.insertDefaultGroupUser`: `INSERT ... SELECT 1, 회원, 'Y', now(), 입력자 FROM dual WHERE NOT EXISTS (그룹 1에 그 회원의 행)` |
| `GroupController.approveUser` | 로그인한 관리자 번호를 승인자로 넘긴다 |
| `migration/20261123_approved_users_default_group.sql` | 기존 DB 정리: 승인된 회원 중 그룹 1에 행이 하나도 없는 회원을 넣는다(입력자 1번). 두 번 실행해도 같음 |
| `docker/mysql/initdb/04-dev-extras.sql` | 주석의 참조를 지운 `updateUserAuth`에서 `approveUser`로 |

## 동작
- 승인 대기 회원을 승인하면 `we_group_user`에 (그룹 1, 회원, `Y`, 입력자 = 승인한 관리자)가 생긴다.
- 이미 승인된 회원을 다시 승인하면 FAIL이고 그룹에는 아무것도 하지 않는다.
- 그룹 1에 그 회원의 행이 이미 있으면(관리자가 사용 중지한 `N` 포함) 넣지 않는다. 관리자가 뺀 회원을 되살리지 않는다.
- 예전 메일 인증 처리와 달리 입력자는 회원 본인이 아니라 승인한 관리자다. 등급·방문일·포인트는 다시 쓰지 않는다(가입 때 등급 1, 나머지는 로그인 때 갱신).

## 문서
`runtime-architecture.md`(회원 가입과 로그인), 회귀 기준 F9, 검증 시나리오 F9(그룹 확인, 정리에 그룹 행 삭제 추가), `README.md`(기존 DB 정리 SQL), 요구사항 대장(R-038 완료), 로드맵 진행 현황

## 회귀 범위
계획과 같다: B1·B2·B4, F1·F9·F10, D1·D2.
