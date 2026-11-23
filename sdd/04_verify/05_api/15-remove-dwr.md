# 15. DWR 제거, REST API 규칙 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-022 |
| 계획 | `02_plan/05_api/15-remove-dwr.md` |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 변경 전 상태 (2026-11-23)
- 비로그인으로 `POST /dwr/call/plaincall/CommonService.getWeUserList.dwr` → `handleCallback`에 모든 회원의 `we_user_id`, `we_user_pwd`(암호문), `we_user_key`가 들어 있었다(결과 확인만 하고 값은 기록하지 않음).

## 1차 (2026-11-23): 공통 기반, 사용자 화면
| ID | 방법 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target package` | ✅ BUILD SUCCESS, 16건 실패 0 |
| B2 | `docker compose restart app` | ✅ 기동 오류 없음, 첫 화면 200 |
| B3 | `src/main`·`src/test`에서 `findUserIdDWR`·`cancelJoinToSpaceDWR`·`delFavoriteDWR`·서비스의 `delRelationDWR(`, 화면에서 `LoginService.`·`UserActionService.`·`CommonService.`·`spaceService.`·`WikiFunctionService.` 호출, 해당 `/dwr/interface/*.js` | ✅ 0건(주석 처리된 옛 호출 한 줄 제외) |
| F11 비로그인 | `GET /api/users`, `DELETE /api/friends/1` | ✅ 401 `{"error":{"code":"UNAUTHORIZED",...}}` |
| 노출 차단 | 비로그인 DWR `CommonService.getWeUserList` | ✅ 302(로그인 화면). 로그인해도 이 서비스는 DWR에서 빠짐 |
| 아이디 찾기 | `POST /api/account/find-id` 맞는 값 / 틀린 비밀번호 / 빈 닉네임 | ✅ `rtnResult:1`과 가린 아이디 / `rtnResult:0` / 400 |
| 회원 목록 | `GET /api/users` | ✅ 번호·아이디·닉네임·이름·가입일만, `pwd`·`key` 0건 |
| 그룹·공간 권한 | `GET /api/groups`, `/api/spaces/1/authority/groups`, `/authority/users` | ✅ 목록 |
| 위키 버튼 | 테스트 사용자의 위키에 관리자 공감 2번, 작성자 공감, 신고 | ✅ `1`, `-1`(이미 공감), `-3`(본인 글), 신고 접수 문장 |
| 위키 권한 | 일반 사용자 잠금·삭제 / 관리자 잠금 / `revision` 없는 삭제 / 관리자 삭제 | ✅ 403·403 / 잠금(`we_wiki_protect=2`) / 400 / `flag:success`, `we_use_yn=N` |
| 인맥 | 추가(숫자 문자열 `"1"`), 다시 추가, 빈 본문, JSON 아님, 삭제 | ✅ 등록 / 이미 등록 / 400 / 400 / `1`, `we_use_yn=N` |
| 즐겨찾기 | 공간 즐겨찾기 추가 후 `DELETE /api/favorites/SPACE/1`, 잘못된 종류 | ✅ `1` / 400 |
| 공간 가입 | 테스트 사용자가 가입 신청 → 관리자가 그 건을 취소 시도 / 사용자가 잘못된 상태 / 사용자가 취소 | ✅ `처리할 수 없는 요청` / 같음 / `rtnResult:1`, 상태 `CANCEL` |
| 오류 형식 | 없는 경로 `/api/nothing`, `GET /api/friends` | ✅ 404(Tomcat 화면), 405 JSON |
| 화면 | 로그인 후 `/`, `/user/myspace`, `/user/action`, `/user/connection`, `/user/favorite`, `/wiki/{idx}`, `/space/main/1`, `/space/form`, `/space/1/form`, `/dashboard` | ✅ 모두 200, `/dwr/` 0건, 쓰는 화면만 `tas-api.js` 포함 |
| 스크립트 | `node --check`(`tas-api.js`, `spaceService.js`, `jquery-search-user.js`), 렌더링한 화면 8개의 인라인 스크립트를 `vm.Script`로 파싱 | ✅ 오류 0 |
| F1·F2·F4 | 로그인, 위키 등록(관리자)·수정(사용자), 공간 가입 신청·초대 | ✅ 위키 `SUCCESS` 두 번, 초대 `SUCCESS`. 가입 신청은 이미 신청 기록이 있어 0(중복 검사, 기존 동작) |
| F3 | 공감 API, `/space/addFavorite`, `/user/addfriend` | ✅ `{"data":1}`, `1`, `SUCCESS` |
| F5·F7 | 내 정보 화면 5개, 관리자 화면 7개 | ✅ 모두 200. 관리자 DWR(`AdminMenuService.getWeMenuTypeDWR`)은 로그인 후 그대로 동작 |
| F10 | 시나리오 중 앱 로그에서 `taswiki1234`·`WE_USER_KEY`·`WE_USER_PWD`·`[###SQL` | ✅ 0건 (일부러 보낸 잘못된 JSON은 INFO로 남음) |
| D1 | 매퍼 변경 없음 | ✅ |
| 줄바꿈 | CR 수 = LF 수 | ✅ |

시험 데이터: 개발 DB에 시험 위키(`r022test` 삭제 상태, `r022view`, `f2test`), 인맥·즐겨찾기·가입 신청 행이 남았다(개발 DB, 지워도 됨).

## 남은 위험 (1차 기준)
- **관리자 DWR은 아직 열려 있다.** 로그인만 하면 일반 사용자도 관리자 DWR 메서드를 부를 수 있다(DWR은 요청 본문의 서비스 이름으로 호출해서 URL로 막을 수 없다). `AdminGroupService.getWeUserList`·`getWeAdminList`는 여전히 `WeUser`를 통째로 돌려준다 → 2차에서 바로 전환한다.
- 화면의 버튼 동작은 HTTP 요청과 화면 HTML·스크립트 문법으로만 확인했다. 브라우저로 눌러 보지 않았다.
- 레이어 스크립트가 닉네임·이름을 이스케이프 없이 HTML에 넣는다(R-025).
- API에 CSRF 토큰이 없다(R-026). 다만 JSON 본문의 POST·PUT과 DELETE는 다른 사이트의 페이지가 보내려면 브라우저의 사전 확인(CORS)을 거쳐야 해서 단순 폼 위조로는 보낼 수 없다. 기존의 폼 POST 경로는 여전히 위조에 취약하다.
- 아이디 찾기는 비밀번호를 맞혀 보는 데 쓸 수 있다(기존 기능 그대로, 시도 횟수 제한 없음).
