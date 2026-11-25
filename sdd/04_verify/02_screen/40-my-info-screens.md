# 40. 내 정보 화면 React 전환 (9단계 9-3, 2/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043, R-034 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/40-my-info-screens.md` |
| 구현 | `03_build/02_screen/40-my-info-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F5·F11·F12·F15·F16·F17·F18·F21·F23·F25, 새 F26). 사용자 DB를 `backup40.sql`로 백업하고 시험은 `seed35.sql`(시드 상태)에서, 끝나고 `backup40.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 125, Failures: 0, Errors: 0, Skipped: 0`(117 + `MyInfoServiceTest` 7 + 인터셉터 1), 화면 `Test Files  13 passed (13)`·`Tests  74 passed (74)`(69 + `MyInfoPages.test` 5), `BUILD SUCCESS`. PC `npm run typecheck` 오류 없음 |
| B1·B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 28.534 seconds`, `/actuator/health` 200 |
| B3 | `src/main`·`src/test`에서 지운 주소·메서드·쿼리·JSP grep(`getMyWikiLogAction`·`getSpaceInfoByIdx`·`getUserSpaceJoinList`·`getMyConnection`·`getGroupList`·`profileUpload`·`updateUserProfile`(사용자 쪽)·`/user/awayUser`·`user/profile/`·`user/myinfo/`·`client/employees`·`/api/users`·`/api/groups`·`addUserFriend`) | ✅ 0건(설명 주석, 관리자 쪽 같은 이름 메서드, 필터 단위 테스트의 주소 문자열, `tas-api.js` 사용법 주석만) |
| F16·F11·F12 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 124, `!!` 0(39의 117 + 40 절 7). `OK viewer 기대 200 실제 200 프로필 저장 API(본문에 남의 회원 번호)`, `OK viewer 기대 409 … (남의 닉네임)`, `OK viewer 기대 400 … (닉네임 공백)`, `OK viewer 기대 400 실제 400 사진 API(그림이 아님)`, `OK viewer 기대 200 실제 200 사진 API {"data":{"photoUrl":"/resource/real/profile/3/…`, `OK viewer 기대 400 … 비밀번호 API(현재 비밀번호 틀림)`, `OK viewer 기대 400 … 탈퇴 API(비밀번호 틀림)`, DB `40 회원2 닉네임=사용자(그대로여야 함) / 회원3 닉네임=r040viewernick 사진=/profile/3/…`. 조회 행렬 `내 정보 API /api/me/profile … 200 200 200 200 200`, 옛 주소 2개 302. 목록 실측 `/api/me/profile stranger[] viewer[]`, `/api/me/friends stranger[] viewer[]`, `/api/me/space-joins stranger[ 1 r043비공개공간,]`(stranger 자신이 그 공간에 보낸 가입 신청 = 신청한 공간 이름, 옛 화면과 같음) |
| F26·F15 화면 | 시드 DB에서 `run.sh myinfo` | ✅ 6단계 `OK`, `합계 11, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. 프로필 `PUT 200`·헤더 닉네임 반영, 사진 `POST 200`(새 주소 `/resource/real/profile/2/…`), 초대 수락 `PUT 200` → 공간 보기, 인맥 나도 추가 `POST` → 삭제 `DELETE`, `/user/action` → `/app/my/wikis`. 1차 실행에서 인맥 단계가 실패해 **지운 인맥을 다시 추가할 수 없는 옛 버그**를 찾아 고친 뒤(아래) 다시 실행한 결과 |
| F17·계정 흐름 | 시드 DB에서 `join` → `main` → `rest WIKI=23 NEWUSER=5` → `account NEWUSER=5` | ✅ OK 1·10·9·5, 모두 FAIL 0, "403 또는 토큰 없음 0". account: `/dashboard → /app/my/password, /api/me/profile 403, /api/dashboard 403`(강제 변경 중에는 변경 화면과 그 API만), `password: 200` → 대시보드 → React 로그아웃 → 새 비밀번호 로그인. main: JSP 레이아웃 메뉴의 `POST /user/addfriend` 200 |
| F25·F24·F23·F22·F21·S1·S3·S4·F18 | 시드 DB에서 `dashboard`, `board`, `spacemanage`(각각 시드), `spaces` → `react` → `markdown`, `lists`(시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. `OK`·요청 수 dashboard 7·16, board 8·13, spacemanage 7·7, spaces 10·19, react 7·5, markdown 15·32, lists 8·7 |
| 콘솔 오류 | 위 단계 | 남은 것은 rest의 1건뿐: 단계가 일부러 보내는 `POST /api/wikis/1/agree` 404("예전 화면의 AJAX: 404") |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup40.sql` 복원 | ✅ 공간 3, 회원 3 |

### 고친 것 (검증에서 찾음)
- **지운 인맥을 다시 추가할 수 없음(옛 버그)**: 옛 추가 로직(`WikiFunctionService.addUserFriend`)은 지운 관계 행(`WE_USE_YN='N'`)이 있으면 "이미 등록"이라며 아무것도 하지 않았다. 시드 DB에 회원 2→1의 지운 행이 있어 브라우저 단계가 실패했다 → `MyInfoService.addFriend`로 옮겨 지운 행은 다시 켠다(포인트는 처음 추가할 때만), 대상이 없거나 탈퇴한 회원이면 404. 단위 테스트 `인맥_추가는_지운_관계를_다시_켠다`
- 도구: 로그인 뒤 화면·`/user/profile`이 React라 jQuery가 필요한 단계를 로그인한 첫 화면(`/index`)에서, main의 인맥 추가는 JSP 레이아웃 메뉴가 쓰는 `POST /user/addfriend`로, account는 비밀번호 변경 뒤 바로 화면을 옮겨 응답 본문을 읽지 않게, 일부러 부른 API의 403을 오류에서 뺌

## 남은 위험
- 사진을 바꾸면 이전 파일은 데이터 폴더에 남는다(지우지 않음). 시험이 올린 사진 파일(`/data/real/profile/2`, `/3`)도 남아 있다(되돌린 DB는 가리키지 않음).
- 회원 2번(개발 DB)의 예전 사진 파일은 여전히 없다(사진을 새로 올리면 해결).
- 첫 화면(`/`, `/index`)과 로그인·가입은 JSP(41).
- 배포하지 않음.
