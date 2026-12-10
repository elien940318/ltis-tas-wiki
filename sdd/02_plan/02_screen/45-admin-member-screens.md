# 45. 관리자 회원·그룹 화면 React 전환과 엑셀 일괄 등록 삭제 (9단계 9-4, 2/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-022, R-043 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-4 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `42-admin-content-screens`(관리자 레이아웃), `15-remove-dwr`(지금의 회원·그룹 API), `36-space-manage-screens`(`UserPicker`), `40-myinfo-screens`(임시 비밀번호 변경) |
| 작성일 | 2026-11-26 |
| 이후 변경 | `46-admin-system-screens`(관리자 하위 메뉴에 메뉴·접근 제어, JSP 링크 묶음 삭제), `56-list-paging`(관리자 회원 목록을 화면에서 20건씩 나누고 개수 선택), `67-inactive-group-access`(그룹 삭제·회원 빼기가 공간 권한도 거둠, R-068), `82-group-manager-members`(그룹 회원 목록·넣기·빼기 서비스를 그룹 관리자의 내 그룹 API도 부름) |
| 구현 기록 | `03_build/02_screen/45-admin-member-screens.md` |
| 검증 기록 | `04_verify/02_screen/45-admin-member-screens.md` |

## 사용자 결정 (2026-11-26, 9-4 시작 때)
- 9-4는 셋으로 나눈다. 이 작업은 2번째인 회원·그룹이다. 시스템(메뉴·접근 제어)은 46이다.
- 원본 기능 중 **엑셀 일괄 등록만 지운다**. 나머지 회원·그룹 기능은 React로 옮긴다.

## 조사 결과 (옛 동작)
- 회원 관리(`/admin/user`, `userMgr.jsp`)는 폼을 GET·POST로 보내 목록을 다시 그린다.
  - 찾기 조건: 아이디·닉네임·이름. 목록에 탈퇴 회원은 나오지 않는다.
  - "탈퇴회원보기"·"승인대기회원보기" 버튼이 있고, 등급·그룹을 고르면 그 회원만 다시 읽는다(`/api/admin/users?grade|groupIdx`).
  - 회원 상세는 `/api/admin/users/{회원}`이다. **도메인 객체(`WeUser`·`WeProfile`)를 배열로 내보낸다.**
  - 회원 상세에서 등급(1·3·8·9), 전문사용자 여부, 포인트를 고친다(`PUT …/profile`). 승인 대기 회원은 승인할 수 있고(`POST /admin/user/approve`, 기본 그룹에도 넣음), 승인된 회원은 비밀번호를 초기화할 수 있다(`POST /admin/user/resetPassword`, 임시 비밀번호를 응답).
  - "강제탈퇴" 버튼은 처리기가 비어 있어 아무 일도 하지 않는다.
- 그룹 관리(`/admin/group`, `groupMgr.jsp`)
  - 그룹 목록: 이름·형태·관리자.
  - 그룹을 만들고(만든 그룹의 관리자는 그룹 회원으로 들어감), 고치고, 지운다(그룹 회원도 사용 안 함으로). 그룹 관리자는 등급 3 이상 회원 중에서 고른다.
  - 그룹 회원을 보고, 더하고(`POST /admin/group/adduser`), 뺀다.
  - 원본의 문제:
    - 기본 그룹(`WE_REQUIRED_YN='Y'`, "삭제불가")도 지울 수 있다.
    - 회원을 더할 때 이미 있는 회원도 행을 다시 넣는다(`WE_GROUP_USER`에 키 없음). 처리한 관리자는 늘 1번으로 적는다.
    - 그룹 응답은 도메인 객체다.
- 엑셀 일괄 등록
  - `ExcelFileController`(`/excelUpload`)가 처리한다. 회원·그룹·그룹 회원을 받고, 초기 비밀번호는 1111이다. 올린 회원 번호는 1번으로 고정되어 있다.
  - 양식 파일은 `resource/data/*_sample.xlsx`이고 내려받기는 `/common/download`(관리자만)다. 양식과 같은 예시 SQL(`*.data.sql`)이 함께 있다.
  - POI(3.8, `poi`·`poi-ooxml`·`poi-scratchpad`)는 이 컨트롤러만 쓴다.
  - 서비스: `AdminUserService.insertUser`·`AdminGroupService.insertGroupInfo`·`insertGroupUser`.
- 옛 서비스·DAO(`AdminUserService`·`AdminGroupService`와 DAO)는 `GroupController`, `AdminUserApiController`, `ExcelFileController`만 쓴다.
- 도구가 옛 화면을 쓴다.
  - 브라우저 도구 main 단계는 `/admin/group`의 `addUserListInGroup`을 쓴다.
  - rest 단계는 `/admin/user`에서 `$.ajax`로 승인한다.
  - account 단계는 `userDetailData`와 `#we_user_pwd_reset`을 쓴다.
  - 권한 도구 `write.sh`는 `/common/download` 경로 조작을 시험한다.

## 범위
### A. API (`/api/admin/**`, 관리자만. camelCase 전용 응답, 새 매퍼 `AdminMember.xml`)
옛 회원·그룹 API(`/api/admin/users*`, `/api/admin/groups*`)를 아래로 바꾼다. 처리한 관리자 번호는 로그인 세션에서 가져온다.

회원:

| 요청 | 내용 |
|---|---|
| `GET /api/admin/users?q=&grade=&groupIdx=&status=` | 회원 목록(최근 가입 순, 200건). `status`는 `all`(탈퇴 제외, 기본), `pending`(승인 대기), `away`(탈퇴). `q`는 아이디·닉네임·이름에서 찾는다. 응답 칸: `userIdx, userId, nick, name, grade, point, techYn, authYn, away, joinedAt, visitedAt` |
| `GET /api/admin/users/{회원}` | 회원 상세: 목록 칸과 `email`, `groups[{groupIdx, name}]`. 없으면 404 |
| `PUT /api/admin/users/{회원}` | 등급·전문사용자·포인트를 고친다. 등급은 1·3·8·9, 전문사용자는 Y·N, 포인트는 0 이상만 받는다. 자기 등급은 바꿀 수 없다(관리자가 스스로 권한을 잃는 것을 막음). 탈퇴 회원은 400 |
| `POST /api/admin/users/{회원}/approve` | 승인 대기 회원을 승인하고 기본 그룹에 넣는다. 대기 회원이 아니면 400 |
| `POST /api/admin/users/{회원}/password-reset` | 비밀번호를 초기화한다. 응답은 `{tempPassword}`. 승인된 회원만 가능(그 밖에는 400). 다음 로그인 때 비밀번호를 바꾸게 한다 |

그룹:

| 요청 | 내용 |
|---|---|
| `GET /api/admin/groups` | 그룹 목록: `groupIdx, name, type, info, ownerIdx, ownerNick, required, memberCount, createdAt` |
| `GET /api/admin/groups/managers` | 그룹 관리자로 고를 수 있는 회원(등급 3 이상, 승인, 탈퇴 아님): `userIdx, userId, nick, name` |
| `POST /api/admin/groups` | 그룹을 만든다. 본문은 `{name, type, info, ownerIdx}`. 이름은 1~50자, 형태는 0(조직)·1(사용자 생성), 설명은 400자까지, 관리자는 위 목록의 회원만 받는다. 관리자는 그룹 회원으로 넣는다 |
| `PUT /api/admin/groups/{그룹}` | 그룹을 고친다. 검사는 만들 때와 같다. 바뀐 관리자도 그룹 회원으로 넣는다 |
| `DELETE /api/admin/groups/{그룹}` | 그룹과 그룹 회원을 사용 안 함으로 바꾼다. 기본 그룹은 400 |
| `GET /api/admin/groups/{그룹}/users` | 그룹 회원 목록 |
| `POST /api/admin/groups/{그룹}/users` | 회원을 더한다. 본문은 `{userIdxs:[…]}`. 이미 들어 있는 회원은 그대로 두고, 빠졌던 회원은 다시 사용으로 바꾼다. 없는 회원과 탈퇴 회원은 400 |
| `DELETE /api/admin/groups/{그룹}/users?userIdxs=` | 회원을 뺀다 |

- 없는 그룹과 지운 그룹은 404다.
- 변경은 한 서비스(`AdminMemberService`, `@Transactional`) 안에서 한다.
  - 승인과 기본 그룹 넣기는 옛 프로그램 방식 트랜잭션을 대신한다.
  - 그룹 삭제는 옛 코드가 트랜잭션 없이 두 번 고치던 것을 하나로 묶는다.

### B. 화면 (`frontend/`)
- 라우트는 `/app/admin/users`와 `/app/admin/groups`다. 관리자 하위 메뉴에 "회원"·"그룹"을 넣고, 아직 JSP인 링크에서는 뺀다(접근 제어만 남음).
- 회원 화면
  - 찾기 조건: 검색어, 등급, 그룹, 상태(전체·승인 대기·탈퇴).
  - 목록에서 회원을 누르면 관리 창이 열린다. 창에는 정보와 가입 그룹이 보인다.
  - 창에서 등급·전문사용자·포인트를 저장한다. 승인 대기 회원은 "승인"을, 승인된 회원은 확인 뒤 "비밀번호 초기화"를 누를 수 있다. 초기화하면 임시 비밀번호를 창에 한 번만 보여 준다.
  - 모든 이름은 글자로 보여 준다.
- 그룹 화면
  - 목록에는 기본 그룹 표시와 회원 수가 나온다.
  - "그룹 만들기"·"고치기" 창: 이름, 형태, 설명, 관리자(위 관리자 목록에서 고름).
  - 지우기는 확인 뒤에 한다. 기본 그룹은 지우기 버튼이 없다.
  - 그룹을 고르면 회원 목록이 나온다. 회원은 `UserPicker`로 찾아 더하고, 골라서 뺀다.

### C. 지우는 것
- 엑셀 일괄 등록
  - `ExcelFileController`, `excelupload.jsp`.
  - `resource/data`의 `*_sample.xlsx`와 `*.data.sql`.
  - `/common/download`와 그 보안 규칙, `SystemConst.SYSTEM_FILE_DOWNLOAD_PATH`.
  - POI 의존성 3개.
  - 서비스의 일괄 등록 메서드와 쿼리.
- 옛 화면·서비스
  - `userMgr.jsp`·`groupMgr.jsp`.
  - `GroupController`의 화면·POST 처리는 지우고, 옛 주소 `/admin/user`·`/admin/group`만 남겨 `/app/admin/…`로 이동시킨다.
  - `AdminUserService`·`AdminGroupService`와 그 DAO·구현.
  - `AdminManage.xml`의 회원·그룹 쿼리, 쓰지 않는 `getInstallUserInfo`.
  - `MailSendUserVo`·`GroupUserVo`·`GroupInfoVo`·`UserSummaryVo`와 MyBatis 별칭.
  - `CommonService.getWeUserList`는 쓰는 곳이 없으면 지운다.
- 이미 쓰지 않는 기능은 옮기지 않는다.
  - "강제탈퇴" 버튼은 원본에서도 동작하지 않았다.
- JSP 관리자 헤더(`adminHeader.jsp`)의 회원·그룹 링크는 새 주소로 바꾼다.

### D. 도구·문서
- 단위 테스트(`AdminMemberServiceTest`)
  - 등급·포인트·전문사용자 검사.
  - 자기 등급 변경 400.
  - 승인·초기화 상태 검사.
  - 그룹 이름·형태·관리자 검사, 기본 그룹 삭제 400, 회원 더하기 검사.
  - 옛 주소 이동.
- 화면 테스트(`AdminMemberPages.test.tsx`).
- 권한 행렬(`write.sh` 45 절)
  - 일반 회원이 새 API·화면에 접근하면 403.
  - 관리자 API의 200·400·404.
  - 응답에 비밀번호 칸이 없는지 확인한다.
  - 기본 그룹 삭제 400, 그룹 회원 다시 넣기를 DB로 확인한다.
  - `/common/download` 시험은 주소가 없어진 것을 확인하도록 바꾼다.
- 브라우저 도구
  - main의 그룹 회원 추가, rest의 승인, account의 비밀번호 초기화를 React 화면으로 바꾼다.
  - 새 단계 `members`를 만든다: 회원 찾기·등급 저장, 그룹 만들기·회원 더하기·빼기·지우기.
- 문서
  - `runtime-architecture.md`, `api-conventions.md`(관리자 API 표), 회귀 표(새 F30).
  - 대장·로드맵, CLAUDE.md·`04_verify/10_test/README.md` 기준선.
- 앞 작업의 `이후 변경`
  - 15: 회원·그룹 API.
  - 42: 관리자 메뉴의 회원·그룹.
  - 그 밖에 옛 회원·그룹 화면이나 엑셀을 바꾼 작업이 있으면 같이 적는다.

## 완료 기준
- 관리자가 React 화면에서 옛 회원·그룹 기능(강제탈퇴 제외)을 모두 쓸 수 있다.
- 옛 주소는 새 화면으로 이동한다.
- 일반 회원은 새 화면과 API에서 403을 받는다.
- 응답에 도메인 객체와 비밀번호 칸이 없다.
- 기본 그룹은 지울 수 없다. 그룹 회원 행이 겹치지 않는다.
- 엑셀 일괄 등록 코드·양식·POI가 없다.
- 검증 결과:
  - B4 실패 0.
  - 권한 행렬 `!!` 0.
  - 브라우저 전 단계 FAIL 0.

## 회귀 범위
- B1·B2·B3·B4, S1·S4.
- F11·F12·F16(권한), F28(관리자 화면), 새 F30(관리자 회원·그룹).
- F17·F26·F27(가입·승인·비밀번호 초기화 뒤 강제 변경): 브라우저 join·main·rest·account.
- F23(그룹 공개 공간의 권한: 그룹 회원 변경이 공간 접근에 쓰인다).
- F13(트랜잭션 누수).
- 배포하지 않는다.

## 실행 체크리스트
- [x] A 서버 API
- [x] B 화면
- [x] C 지우기
- [x] D 도구
- [x] 검증
- [x] 기록·커밋·푸시

## 메모
- "강제탈퇴"는 원본에서도 처리기가 비어 있어 옮기지 않았다(회원 탈퇴는 본인이 내 정보 화면에서).
- JSP 관리자 헤더의 회원·그룹 링크는 옛 주소 그대로 두었다(이동한다). 헤더는 46·9-5에서 JSP와 함께 지운다.
