# 45. 관리자 회원·그룹 화면 React 전환과 엑셀 일괄 등록 삭제 (9단계 9-4, 2/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-022, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/45-admin-member-screens.md` |
| 구현 | `03_build/02_screen/45-admin-member-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

## 회귀 범위
- 계획의 "회귀 범위"를 따랐다: B1·B2·B3·B4, S1·S4, F11·F12·F16, F28, F30(새), F17·F26·F27, F23, F13.
- 스키마 변경은 없다(Flyway V8 그대로).
- 시험은 V8 뒤 시드(`seed44.sql`)에서 했다. 끝나고 사용자 DB를 `backup44.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 145, Failures: 0, Errors: 0, Skipped: 0`(139 + `AdminMemberServiceTest` 6), 화면 `Test Files  16 passed (16)`·`Tests  89 passed (89)`(86 + 회원·그룹 3), `BUILD SUCCESS`. PC `tsc --noEmit` 오류 없음 |
| B3 | 지운 코드 참조 | ✅ `src`·`converter`(java·xml·jsp·js)에서 `AdminUserService`·`AdminGroupService`·DAO·`MailSendUserVo`·`GroupUserVo`·`GroupInfoVo`·`UserSummaryVo`·`ExcelFileController`·`SYSTEM_FILE_DOWNLOAD_PATH`·`getWeUserList`·`excelUpload`·`/common/download`·`_sample.xls`·`org.apache.poi`를 검색했다. 결과 0건 |
| S1·S4·B2 | `docker compose restart app`(사용자 DB) | ✅ `Schema \`glider\` is up to date. No migration necessary.`, `Started TasWikiApplication in 28.219 seconds`, `/actuator/health` 200 |
| F30·F11·F12·F16·F17 | `bash sdd/99_toolchain/permission/all.sh seed44.sql` | ✅ `OK` 219, `!!` 0(43의 180 − 지운 `/common/download` 2 + 45 절 41). 판정 줄 원문은 아래에 적는다 |
| F30·F27·F26 화면 | 시드에서 `run.sh join` → `main` → `rest` → `account`, 그다음 `members`(시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". 판정 줄 원문은 아래에 적는다 |
| F28·F23·F21~F25 | 시드에서 `admin`, `wikidelete`, `spaces` → `react` → `markdown`, `lists`·`dashboard`·`board`·`spacemanage`·`myinfo`(각각 시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". `OK` 수: admin 8, wikidelete 5, spaces 10, react 7, markdown 15, lists 8, dashboard 7, board 8, spacemanage 7, myinfo 6 |
| 콘솔 오류 | 위 단계 | 아래 세 건뿐이다(43과 같다).<br>• rest가 일부러 보내는 `POST /api/wikis/1/agree` 404.<br>• 시드 DB의 회원 2번 프로필 사진 파일이 없어서 나는 404(개발 데이터).<br>• wikidelete가 지운 뒤 일부러 확인하는 `GET /api/wikis/23` 404 |
| F13 | 시험 뒤 앱 로그 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup44.sql` 복원 | ✅ `공간 3, 회원 3, V8` |

권한 행렬(F30·F11·F12·F16·F17)의 판정 줄 원문:
- 일반 회원 403: `OK owner 기대 403 실제 403 일반 회원 /api/admin/users`부터 `/admin/group`까지 9개, 등급 수정·그룹 회원 넣기·비밀번호 초기화 API.
- 회원 상세: `회원 상세 칸: authYn away … email grade groups … visitedAt, 비밀번호 칸: 0`.
- 400·404: `등급 수정 API(자기 등급)` 400, `승인 API(이미 승인)` 400, `비밀번호 초기화 API(승인 대기 회원)` 400.
- 승인·초기화: `임시 비밀번호 길이: 12`, `45 회원3 등급=1 전문=Y 포인트=45 / 41 가입 회원 승인=Y 변경 필요=Y 기본 그룹 행=1`.
- 그룹: `그룹 삭제 API(기본 그룹)` 400, `그룹 만들기 API(등급 1을 관리자로)` 400, `다시 넣기 응답: {"data":{"added":1}}`, `45 그룹 3 회원 행(회원:사용)=1:Y,3:Y,5:Y 넣은 사람=1`, `45 지운 그룹 사용=N 수정자=1 회원 행 사용=N,N,N / 기본 그룹 사용=Y`.
- 옛 주소와 지운 경로: `/admin/user`·`/admin/group` 302, `/common/download`·`/excelUpload`·`/admin/group/adduser` 404.

브라우저 단계(F30·F27·F26)의 판정 줄 원문:
- `OK` 수: join 8, main 10(옛 그룹 주소 → `/app/admin/groups`), rest 9, account 5, members 6.
- rest: `OK 관리자: 가입 승인 (45: React 회원 화면, 승인 대기 → 관리 창 승인 버튼, fetch POST)`.
- account: `password-reset: 200, 임시 비밀번호 12자, 창에 보임 true` → 임시 비밀번호 로그인 → 변경 화면 → `password: 200`.
- members: `PUT 200, 포인트 45`, 그룹 만들기 `POST 200`, 회원 넣기 `POST 200 {"data":{"added":1}}`, 빼기 `DELETE 200`, `DELETE 200, 기본 그룹 지우기 버튼 0`.

### 고친 것 (검증에서 찾음)
- 서비스: 옛 코드처럼 비밀번호 초기화 로그(대상·처리자 번호만)를 남긴다. 첫 B4 실행을 멈추고 넣은 뒤 다시 실행했다.
- 브라우저 도구의 선택자 두 곳(처음 실행 때 account·members에서 FAIL 3).
  - `getByLabel('임시 비밀번호')`가 알림 제목과 코드 두 요소를 찾았다 → 코드 요소로 좁혔다.
  - `getByLabel('회원 찾기')`가 결과 묶음 라벨까지 찾았다 → `exact`로 바꿨다.
  - 고친 뒤 join~account와 members를 시드에서 다시 실행했고 FAIL 0이었다. 화면 동작 문제는 아니었다.

## 남은 위험
- `WE_GROUP_USER`에 키가 없어 예전에 겹친 행이 남아 있을 수 있다. 새 코드는 행을 더 겹치게 만들지 않는다. 목록은 회원별로 묶어 보여 준다.
- "강제탈퇴"는 옮기지 않았다(원본에서도 동작하지 않았음).
- 접근 제어 화면(46)은 아직 JSP다.
- 배포하지 않았다.
