# 14. 승인한 회원을 기본 그룹에 넣기 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-038 |
| 계획 | `02_plan/01_feature/14-approve-default-group.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 결과
| ID | 방법 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target package` | ✅ BUILD SUCCESS, 16건 실패 0 |
| B2 | `docker compose restart app` | ✅ 첫 화면 200 |
| 참조 | `src/main`·`src/test`에서 `approveUser(` | ✅ 서비스 호출은 `GroupController` 한 곳, 테스트에는 없음 |
| F9 가입 | `POST /registUser`(newbie) | ✅ `rtnResult:1`, `WE_USER_AUTH_YN=N`, 그룹 행 0 |
| F9 비로그인 승인 | `POST /admin/user/approve` | ✅ 302(로그인으로), 그룹 행 0 그대로 |
| F9 승인 | 관리자로 `POST /admin/user/approve` | ✅ `SUCCESS`. `we_group_user` = (1, 3, `Y`, 입력자 1) 한 행. 앱 로그 "회원 승인 : weUserIdx=3, result=1, 처리자=1" |
| F9 재승인 | 같은 요청 반복 | ✅ `FAIL`, 그룹 행 1 그대로 |
| F9 로그인 | newbie로 로그인, `/user/profile` | ✅ 302, `weUserIdx = "3"` |
| 그룹 기준 조회 | DWR `AdminUserService.getUserListByGroup(1)` | ✅ admin, user(행 두 개라 두 번), newbie가 나옴 |
| D2 정리 SQL | newbie의 그룹 행을 지우고 `migration/20261123_approved_users_default_group.sql`을 두 번 실행 | ✅ 1차: newbie 1행 추가(전체 3 → 4), 2차: 변화 없음. newbie 행을 `N`으로 바꾸고 다시 실행: 추가 없음(`N` 그대로) |
| F10 | 시나리오 중 앱 로그에서 `[###SQL`, 결과 출력, `WE_USER_KEY`·`WE_USER_PWD`, `taswiki1234` | ✅ 0건 |
| 정리 | newbie의 그룹·프로필·사용자 행 삭제 | ✅ 사용자 1·2번만 남음 |
| 줄바꿈 | `git diff --numstat`, CR 수 = LF 수 | ✅ |
| 브라우저 확인 (사용자) | 시크릿 창에서 가입 → 승인 전 로그인 거부 안내 → 관리자 화면 "승인대기회원보기" → 회원 상세 [승인] → "승인되었습니다", "승인 완료"로 바뀜 → 승인 후 로그인. 기본 그룹 가입 확인 | ✅ 2026-11-23 사용자 확인 "정상적으로 처리된다" |

## 남은 위험
- `we_group_user`에 고유 제약이 없다. 다른 경로(공간 초대 등)로 같은 행이 두 번 생길 수 있다(로컬 개발 사용자 2번이 그룹 1 행 두 개). 그룹별 목록에 같은 회원이 두 번 나온다. 정리와 제약 추가는 R-029(스키마 정리) 범위로 남긴다.
- ~~승인 버튼(회원 상세 화면의 JS)은 브라우저로 확인하지 않았다~~ → 2026-11-23 사용자가 브라우저로 확인함(아래 "브라우저 확인")
- 운영 DB가 생기면 R-033 이후 승인한 회원이 있는지 보고 정리 SQL을 실행해야 한다(README "알려진 제약").

## 대시보드 갱신 (2026-11-23)
| 항목 | 결과 |
|---|---|
| 데이터 생성 | 커밋 `d5005ea` 기준. 요구사항 39건(완료 20, 확정 14, 접수 4, 대체 1). 3단계 4/6(R-024·R-033·R-023·R-038 완료, 다음 R-022), 5단계에 R-039 |
| 업로드 | `requirements.json` → `/_blob/6930389fe6b41e511195f2da92ce03a3`, `stages.json` → `/_blob/425130132c0956fda0d83093171fffa7` |
| 데이터셋 | `datasets/reqs`·`datasets/stages`의 주소·설명·갱신 시각을 `if_version: 2`로 고정해 갱신(→ 버전 3). 페이지(`index.html`)는 바뀌지 않아 다시 올리지 않음 |
| 이전 파일 | 이전 JSON 자산 두 개 삭제 |
| 페이지 검사 | `data/users/me/check`는 이전 데이터 때의 `passed`(03:38Z). 새 데이터로 그려진 결과는 페이지를 다시 열어야 생긴다 |
