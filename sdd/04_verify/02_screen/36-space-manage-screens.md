# 36. 공간 관리 화면 React 전환 (9단계 9-2, 2/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/36-space-manage-screens.md` |
| 구현 | `03_build/02_screen/36-space-manage-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F5·F11·F12·F15·F16·F18·F22, 새 F23) 그대로. 개발 DB는 35와 같은 상태라 35의 `backup35.sql`(원래 상태)·`seed35.sql`(권한 행렬 전제의 시드)을 그대로 썼다. 시나리오마다 `seed35.sql`로 되돌렸고 끝나고 `backup35.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B1·B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 32.714 seconds`, `/actuator/health` 200 |
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 106, Failures: 0, Errors: 0, Skipped: 0`(97 − 지운 `SpaceServiceTest` 1 + `SpaceSettingsTest` 7 + `UserActionServiceImplTest` 2 + `SpacePermissionServiceTest` 1), 화면 `Test Files  10 passed (10)`·`Tests  59 passed (59)`(54 + `SpaceManagePages.test` 5), `BUILD SUCCESS` |
| B3 | `src`·`frontend/src`·`docker`·`pom.xml`에서 지운 JSP·주소·JS·메서드·쿼리 이름 grep | ✅ 0건(걸린 줄은 정규식이 잡은 `selectList` 호출뿐). 처음 grep에서 **헤더 JSP(`MainHeader.jsp`)가 지운 `/space/createSpaceCheck`를 부르고 접근 거부 처리기가 그 주소를 따로 다루는 것**을 찾아 고침(아래) |
| F11·F12 | curl(회원 `user@`, 등급 1) | ✅ `/space/form 302 …/app/spaces/new`, `/space/1/form 302 …/app/spaces/1/settings`, `/space/joinManage/1 302 …/app/spaces/1/members`, 만들기 API `{"error":{"code":"FORBIDDEN",…}} 403`. 지운 `/space/createSpaceCheck`는 `/space/{공간}` 이동 주소에 걸려 400(숫자 아님) |
| F16 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 108, `!!` 0(35의 92에서 옛 공간 관리 행 6개를 새 시험 22개로). 조회 행렬 `공간 설정 API /api/spaces/2/settings (관리) 403 403 403 200 200`, `가입 관리 API … 403 403 403 200 200`, 옛 주소 2개 모두 302. 주요 줄: `OK viewer 기대 403 실제 403 공간 만들기 API(등급 1)`, `OK admin 기대 409 … (같은 이름)`, `OK admin 기대 400 … (없는 회원)`, `OK admin 기대 404 실제 404 가입 승인 API(다른 공간 경로)`, `OK owner 기대 400 실제 400 로고 API(그림이 아님) {"error":{…"그림 파일이 …`, `OK owner 기대 200 실제 200 로고 API {"data":{"logoUrl":"/resource/real/space/2/…`, `OK viewer 기대 200 실제 200 그룹 공개 공간 보기(회원 행)`, `OK stranger 기대 403 … 그룹 공개 공간 보기(승인 전)`, `OK stranger 기대 200 … (승인 뒤)`, `OK owner 기대 409 … 가입 승인 API(이미 처리)`, `OK owner 기대 200 실제 200 초대 API {"data":{"invited":[5],"skipped":[2]}}`, `OK stranger 기대 200 실제 200 초대 수락 API(공간 번호를 1로 위조) {"data":{"rtnResult":2,…`, `OK stranger 기대 200 … 초대 수락 뒤 보기`, `36 초대 5 공간=2 상태=APPROVE 초대한 사람=2`. 목록 실측: 새 API 4개(`settings`·`joins`·`space-members/groups`·`users?q=r043`) 모두 `stranger[]`, stranger 칸이 빈 줄이 아닌 것은 35와 같은 두 줄뿐 |
| F23 화면 | `bash sdd/99_toolchain/browser/run.sh spacemanage`(시드 DB) | ✅ 7단계 `OK`, `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. 주요 출력 `POST 200, 공간 3`, `logo 200`, `PUT 200`(승인), `PUT 200`(설정 저장). 헤더·보안 설정을 고치고 다시 빌드한 앱에서 다시 실행해 같은 결과 |
| F22·S1·S3·S4·F15·F18 | 시드 DB에서 브라우저 `spaces` → `main` → `react` → `markdown` → `lists` | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". 요청 수 spaces 19·main 13·react 5·markdown 33·lists 7(35와 같음). 콘솔 오류는 spaces 1·main 3·lists 1건, 모두 `/dashboard`의 회원 2번 예전 시험 프로필 사진(`/resource/real/2/20261123/thumb/…png`, 파일 없음)으로 대시보드 HTML의 `src`와 데이터 폴더를 대조해 확인. main의 3건은 이번에 spaces 단계를 먼저 돌려 회원 2의 항목이 대시보드에 더 보였기 때문(35는 main을 먼저 돌려 0) |
| F5 | 초대 수락 API(내 정보 화면이 씀) | ✅ 위 F16의 초대 수락 줄. 화면(JSP `/user/myspace`)은 9-3에서 옮긴다 |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0, `innodb_trx` 0. 이번 `ERROR` 2건: 일부러 부른 `/space/createSpaceCheck`의 숫자 변환 실패(400), 권한 행렬의 기존 건(`/common/download` 경로 조작 시험, 34·35와 같음) |
| 되돌리기 | `backup35.sql` 복원, 시험 로고 파일(`/data/real/space/`) 삭제 | ✅ 회원 3·공간 2 |

### 고친 것 (구현·검증에서 찾음)
- **초대 수락 API의 공간 번호**: 수락할 때 요청 본문의 `spaceIdx`로 가입 기록의 공간을 덮어썼다. 수락하면 권한을 주게 바꾸면서 기록 값을 쓰도록 고쳤다(F16의 "공간 번호를 1로 위조" 줄). 대기 중이 아닌 기록·종류가 맞지 않는 변경도 받지 않는다.
- **초대한 사람이 비워짐**: 1차 권한 행렬에서 확인 줄이 `NULL` → 자체 ORM이 모든 컬럼을 UPDATE해 `we_ins_user`가 비워졌다(옛 동작) → 기록 값을 넣어 2차 `초대한 사람=2`.
- **헤더의 공간 만들기**: 지운 등급 확인 주소를 부르고 있었다(B3에서 찾음) → 바로 이동, 등급은 React 화면 안내와 API 검사로.
- 도구: 브라우저 `spacemanage`의 선택자가 라디오 "전체 사용자"와 회원 배지 "사용자"를 함께 잡음 → 고른 회원 목록 안에서 정확히. 화면 테스트의 `MultiSelect` 찾기(role이 textbox가 아니고 라벨이 둘) → `getAllByLabelText(…)[0]`.

## 남은 위험
- 대시보드 공지 쿼리는 그룹 공개 공간의 회원 행을 보지 않는다(덜 보임, 누출 아님, 9-3).
- 받은 초대·내 신청 목록 화면(`/user/myspace`)은 JSP 그대로(9-3).
- 로고를 바꾸면 이전 파일은 데이터 폴더에 남는다(지우지 않음).
- 그룹·회원 목록이 아주 많을 때의 화면(그룹 `MultiSelect`, 회원 검색 50건 제한)은 시드 규모에서만 봤다.
- 배포하지 않음.
