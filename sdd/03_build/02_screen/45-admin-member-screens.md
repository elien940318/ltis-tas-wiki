# 45. 관리자 회원·그룹 화면 React 전환과 엑셀 일괄 등록 삭제 (9단계 9-4, 2/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-022, R-043 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `42-admin-content-screens`, `15-remove-dwr`, `36-space-manage-screens`, `40-my-info-screens` |
| 계획 | `02_plan/02_screen/45-admin-member-screens.md` |
| 검증 | `04_verify/02_screen/45-admin-member-screens.md` |
| 날짜 | 2026-11-26 |
| 이후 변경 | `46-admin-system-screens`(관리자 하위 메뉴에 메뉴·접근 제어, JSP 링크 묶음 삭제), `56-list-paging`(관리자 회원 목록을 화면에서 20건씩 나누고 개수 선택), `67-inactive-group-access`(그룹 삭제·회원 빼기가 공간 권한도 거둠, R-068), `82-group-manager-members`(그룹 회원 목록·넣기·빼기 서비스를 그룹 관리자의 내 그룹 API도 부름) |

## 결과 요약
관리자 회원 관리와 그룹 관리를 React(`/app/admin/users`, `/app/admin/groups`)로 옮겼다. 사용자 결정대로 엑셀 일괄 등록은 지웠다. 함께 지운 것은 컨트롤러, 화면, 양식 파일, 양식 내려받기 경로, POI 의존성이다.

옛 회원·그룹 API는 도메인 객체를 배열로 내보냈다. 이것을 화면에 필요한 칸만 내는 camelCase 응답으로 다시 만들었다. 옛 서비스·DAO·쿼리는 새 서비스 하나(`AdminMemberService`)와 새 매퍼(`AdminMember.xml`)로 바꿨다.

원본의 문제 두 가지를 고쳤다.
- 기본 그룹을 지울 수 있었다. 이제 400이다.
- 그룹 회원을 다시 넣으면 행이 겹쳤다. 이제 한 행만 다시 사용으로 바꾼다.

옛 주소 `/admin/user`와 `/admin/group`은 새 화면으로 이동한다. 아직 JSP인 관리자 화면은 접근 제어(46)만 남았다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `sql/AdminMember.xml`(새), `mybatis-config.xml` | 회원 쿼리: 목록(상태 `all`·`pending`·`away`, 검색어는 아이디·닉네임·이름, 등급, 그룹, 200건), 상세(이메일), 가입 그룹, 등급·전문사용자·포인트 수정(탈퇴 회원 제외), 승인.<br>그룹 쿼리: 관리자 후보(등급 3 이상·승인·탈퇴 아님), 넣을 수 있는 회원 수, 그룹 목록·상세(관리자 닉네임, 기본 그룹 표시, 회원 수), 만들기(새 번호), 고치기, 지우기(기본 그룹 제외), 그룹 회원 목록·넣기·빼기.<br>비밀번호 칸은 읽지 않는다. MyBatis 별칭 `groupInfoVo`·`groupUserVo`·`mailSendUserVo`·`weInstallUser`는 지웠다 |
| `admin/member/AdminMemberDao`·`AdminMemberService`(새, `@Transactional`) | 입력 검사:<br>• 등급 1·3·8·9, 전문사용자 Y·N, 포인트 0~9999999.<br>• 자기 등급 변경 400, 탈퇴 회원 수정 400.<br>• 승인은 승인 대기 회원만. 승인하면 기본 그룹(1번)에도 넣는다.<br>• 비밀번호 초기화는 승인된 회원만. `PasswordService`로 만들고 BCrypt로 저장, `WE_USER_PWD_RESET_YN='Y'`. 로그에는 대상·처리자 번호만 남긴다.<br>• 그룹 이름 1~50자, 형태 0·1, 설명 400자, 관리자는 후보 회원만.<br>• 만들거나 바꾼 관리자는 그룹 회원으로 넣는다.<br>• 기본 그룹 삭제 400. 그룹을 지우면 그룹 회원 행도 사용 안 함으로 바꾼다.<br>• 회원 넣기는 한 번에 100명까지, 승인된 회원만 받는다. 겹친 번호는 한 번만 넣고, 이미 있는 회원은 그대로 둔다.<br>• 없는 회원·그룹은 404.<br>옛 승인(프로그램 방식 트랜잭션)과 그룹 삭제(트랜잭션 없이 두 번 고침)를 이 트랜잭션 안으로 옮겼다 |
| `api/admin/AdminUserApiController`(다시 만듦) | 회원 API: `GET /api/admin/users?q=&grade=&groupIdx=&status=`, `GET·PUT /api/admin/users/{회원}`, `POST …/approve`, `POST …/password-reset` → `{tempPassword}`.<br>그룹 API: `GET·POST /api/admin/groups`, `GET /api/admin/groups/managers`, `PUT·DELETE /api/admin/groups/{그룹}`, `GET·POST·DELETE /api/admin/groups/{그룹}/users`.<br>처리한 관리자는 세션에서 가져온다. 지운 API: `users/search`, `users/managers`, `users/{회원}/profile`, `GET groups/{그룹}` |
| `admin/GroupController` | 이동만 남겼다: `/admin/user` → `/app/admin/users`, `/admin/group` → `/app/admin/groups`(메뉴와 JSP 관리자 헤더가 쓴다). `POST /admin/group/adduser`, `/admin/user/approve`, `/admin/user/resetPassword`는 지웠다 |
| 엑셀 일괄 등록 삭제 | `web/filehandle/controller/ExcelFileController`.<br>`resource/data/user_sample.xlsx`·`group_sample.xlsx`·`group_user_sample.xlsx`·`*.data.sql`.<br>`CommonInfoController`의 `/common/download`와 보안 규칙, `SystemConst.SYSTEM_FILE_DOWNLOAD_PATH`.<br>`pom.xml`의 POI 3개(`poi`·`poi-ooxml`·`poi-scratchpad`)와 `poi.version` |
| 옛 코드 삭제 | 서비스·DAO: `admin/service/AdminUserService(Impl)`·`AdminGroupService(Impl)`, `admin/dao/AdminUserDao(Impl)`·`AdminGroupDao(Impl)`.<br>VO: `web/vo/MailSendUserVo`·`GroupUserVo`·`GroupInfoVo`, `api/UserSummaryVo`.<br>`CommonService.getWeUserList`(쓰는 곳 없음).<br>`AdminManage.xml`의 회원·그룹 쿼리 15개와 쓰지 않던 `getInstallUserInfo` |
| JSP 삭제 | `admin/group/userMgr.jsp`·`groupMgr.jsp`·`excelupload.jsp`. JSP 관리자 헤더의 회원·그룹 링크는 옛 주소 그대로 둔다(이동한다) |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/adminMembers.ts`(새) | 회원 목록·상세, 그룹 목록, 관리자 후보, 그룹 회원 조회 훅을 둔다. 변경 훅도 둔다: 등급 저장, 승인, 비밀번호 초기화(다시 읽지 않음), 그룹 만들기·고치기·지우기(지운 그룹의 회원 목록은 다시 읽지 않음), 회원 넣기·빼기. 변경 뒤에는 회원·그룹 조회와 관리자 첫 화면 수를 다시 읽는다. 등급·그룹 형태 이름도 이 파일에 있다 |
| `src/pages/AdminMemberPages.tsx`(새) | 회원 화면: 찾기(검색어·등급·그룹·상태), 목록, 관리 창. 관리 창에는 정보와 가입 그룹이 나오고, 등급·전문사용자·포인트를 저장한다(자기 등급은 잠김). 승인 대기 회원은 "승인", 승인된 회원은 확인 뒤 "비밀번호 초기화"를 누를 수 있다. 임시 비밀번호는 창에 한 번만 보인다.<br>그룹 화면: 목록(기본 표시·회원 수), 만들기·고치기 창(관리자는 후보 목록에서 고름), 지우기 확인(기본 그룹엔 버튼 없음), 고른 그룹의 회원(`UserPicker`로 넣기, 골라서 빼기).<br>이름은 모두 글자로 보인다 |
| `src/pages/AdminPages.tsx` | 하위 메뉴에 "회원"·"그룹"을 넣고, JSP 링크는 접근 제어만 남겼다. `Section`·`Confirm`(확인 버튼 글자 `confirmLabel`)·알림 함수를 내보낸다 |
| `src/App.tsx` | 라우트 `admin/users`·`admin/groups` |
| 화면 테스트 | `AdminMemberPages.test.tsx`(새, 3): 회원 찾기 조건·등급 저장 본문·초기화 확인 뒤 임시 비밀번호, 승인 버튼·자기 등급 잠김, 그룹 만들기 본문·회원 넣기·빼기·기본 그룹 지우기 없음·삭제 확인. `AdminPages.test.tsx`의 메뉴 링크 기대값을 고쳤다 |

## C. 단위 테스트 (`src/test`)
- `admin/member/AdminMemberServiceTest`(새, 6건)
  - 목록 조건(상태·등급 400, 없는 회원 404).
  - 등급·포인트 검사(자기 등급 400, 탈퇴 400).
  - 승인·초기화 상태(기본 그룹 넣기, BCrypt 저장·변경 필요 Y).
  - 그룹 값 검사(관리자 후보, 기본 그룹 400, 관리자를 그룹 회원으로).
  - 그룹 회원 넣기·빼기(승인 대기·없는 회원 400, 100명 초과 400, 겹친 번호·이미 있는 회원).
  - 옛 주소 이동.

## D. 도구·문서
- `99_toolchain/permission/write.sh` 45 절
  - 일반 회원 403: 새 API·화면·옛 주소 9개, 등급 수정·그룹 회원 넣기·초기화.
  - 관리자 검사: 목록·상세 칸(비밀번호 칸 0), 400·404, 41 가입 회원 승인·초기화 상태, 그룹 만들기·넣기·빼기·다시 넣기.
  - DB 확인: 회원 행이 겹치지 않는지, 그룹 삭제.
  - 옛 주소 이동, 지운 경로 404.
  - 경로 조작을 시험하던 `/common/download` 두 줄은 지웠다.
- `99_toolchain/browser/csrf-check.js`
  - main의 그룹 회원 추가 단계는 그룹 화면 이동으로 바꿨다.
  - rest의 승인과 account의 비밀번호 초기화는 React 회원 화면으로 바꿨다.
  - 새 단계 `members`: 포인트 저장 → 그룹 만들기 → 회원 넣기·빼기 → 그룹 지우기. README도 고쳤다.
- `01_planning` 갱신
  - `runtime-architecture.md`: React 화면 표, 관리자 비밀번호 초기화, 아이디 소문자 저장(엑셀 삭제).
  - `api-conventions.md`(관리자 API 표), `regression_verification.md`(F30).
  - 대장·로드맵, CLAUDE.md·`04_verify/10_test/README.md` 기준선, `sdd/README.md`.
- 앞 작업에 `이후 변경`을 추가했다.
  - 11: 승인 처리.
  - 14: 승인·기본 그룹.
  - 15: 회원·그룹 API.
  - 17: 일괄 등록 트랜잭션.
  - 22: `/admin/group/adduser`.
  - 23: `/common/download`.
  - 24: 양식 내려받기.
  - 27: 비밀번호 초기화, 일괄 등록 초기 비밀번호.
  - 42: 관리자 메뉴.

## 메모
- "강제탈퇴" 버튼은 원본에서도 처리기가 비어 있어 옮기지 않았다. 회원 탈퇴는 본인이 내 정보 화면(40)에서 한다.
- 그룹 관리자를 바꿔도 옛 관리자는 그룹 회원으로 남는다. 필요하면 그룹 회원에서 뺀다.
- `WE_GROUP_USER`에는 키가 없어 이미 겹친 행이 있을 수 있다. 회원 목록은 회원별로 묶어 보여 주고, 빼기는 그 회원의 사용 중인 행을 모두 사용 안 함으로 바꾼다.
