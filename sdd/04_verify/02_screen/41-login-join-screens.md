# 41. 로그인·가입 화면 React 전환 (9단계 9-3, 3/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-041, R-034, R-036 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/41-login-join-screens.md` |
| 구현 | `03_build/02_screen/41-login-join-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F5·F11·F12·F16, F15·F17, F18·F21~F26, 새 F27). 사용자 DB를 `backup41.sql`로 백업하고 시험은 `seed35.sql`(시드 상태)에서, 끝나고 `backup41.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 131, Failures: 0, Errors: 0, Skipped: 0`(125 + `AccountServiceTest` 6), 화면 `Test Files  14 passed (14)`·`Tests  79 passed (79)`(74 + `GuestPages.test` 5), `BUILD SUCCESS`. PC `npm run typecheck` 오류 없음 |
| B1·B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 32.276 seconds`, `/actuator/health` 200 |
| B3 | `src/main`·`src/test`에서 지운 주소·메서드·쿼리·JSP·스크립트 grep(`registUser`(옛 주소)·`checkUesrId`·`checkUesrNick`·`getHomeWikiList`·`getMyWikiCount`·`getMyPeopleCount`·`getToMePeopleCount`·`jquery-search-user`·`search_user`·`guest_header`·`guest_footer`·`decorators/guest`·`user/login/join`·`user/login/Login`·`views/index`) | ✅ 0건(가입 저장 메서드 `LoginService.registUser`와 그 호출, 설명 주석만) |
| F16·F11·F12·F27 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 146, `!!` 0(40의 124 + 41 절 22). 비로그인: `OK guest 기대 302 실제 302 첫 화면 /`, `/app/login`·`/app/join`·`/app/assets/index-….js` 200, `/app/dashboard` 302, `/api/me`·`/api/dashboard` 401, `/api/account/home` 200, `/registUser`·`/checkUesrId` 302(지움, 로그인 필요), `/join` 302. 가입: `OK guest 기대 200 실제 200 가입 API`, 같은 아이디(대소문자 다름)·남의 닉네임 409, 닉네임 31자·비밀번호 5자·허용 문자 아님 400. 아이디 찾기: `{"data":{"maskedId":"u***@taswiki.local"}}`, 비밀번호 틀림·없는 닉네임 모두 404. 실패 이동 `이동: http://localhost:8080/app/login?error=bad`(바깥 주소를 넣음). `OK viewer 기대 302 … 로그인한 채 /app/login`. DB `41 가입 r041.user@taswiki.test 승인=N 이름=r041 비밀번호 BCrypt=1 프로필 행=1 / r041 회원 수=1` |
| F27·F15 화면 | 시드 DB에서 `run.sh join` | ✅ 8단계 `OK`, `합계 7, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. `통계 "방문 (전체 / 오늘) 4 / 4 …", /app/dashboard → /app/login`, `join: 200`, 같은 닉네임 `join: 409` → 안내, 승인 전 로그인 → `error=disabled` 안내, 틀린 비밀번호 → `error=bad` 안내, 바깥 실패 이동 `이동: /app/login?error=bad`, `find-id: 200 {"data":{"maskedId":"u***@taswiki.local"}}`, 로그인 → 대시보드, 로그인한 채 `/app/login` → 대시보드 |
| F17·계정 흐름 | 시드 DB에서 `join` → `main` → `rest WIKI=23 NEWUSER=5` → `account NEWUSER=5` | ✅ OK 8·10·9·5, 모두 FAIL 0, "403 또는 토큰 없음 0". main: 옛 스크립트를 넣은 React 화면에서 `wiki/new: 200`, 옛 편집기 `JSP 하단 링크 ["홈으로..."]`(홍보 문구 없음). rest: `로그아웃 뒤 /dashboard → /app/login`, `토큰 바뀜: true, 예전 화면의 AJAX: 404`. account: `/dashboard → /app/my/password, /api/me/profile 403, /api/dashboard 403`, `password: 200`, 새 비밀번호로 React 로그인 |
| F18·F21~F26·S1·S3·S4 | 시드 DB에서 `spaces` → `react` → `markdown`, `lists`·`dashboard`·`board`·`spacemanage`·`myinfo`(각각 시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. `OK`·요청 수 spaces 10·19, react 7·5(`비로그인 → /app/login` → 로그인 뒤 `/app/favorites`), markdown 15·33, lists 8·7, dashboard 7·16, board 8·13, spacemanage 7·7, myinfo 6·11 |
| 콘솔 오류 | 위 단계 | 남은 것은 rest의 1건뿐: 단계가 일부러 보내는 `POST /api/wikis/1/agree` 404 |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup41.sql` 복원 | ✅ 공간 3, 회원 3 |

### 고친 것 (검증에서 찾음)
- **방문 수를 세지 않음(옛 버그)**: curl 확인에서 통계 API가 방문 `0 / 0`이었다. `VisitCounter`는 집계 파일이 있을 때만 셌고, 그 파일은 옛 설치기가 만들었다(R-023에서 지움) → 파일이 없으면 0부터 세고 만든다. 뒤 시험에서 `totalVisits":1`, 브라우저 `4 / 4`
- 단위 테스트: `new PasswordService()`는 인코더가 없어 NPE → 테스트용 생성자에 BCrypt 인코더를 넣음. 자바 문자열의 역슬래시 이스케이프(컴파일 오류)

## 남은 위험
- 비로그인도 모든 React 화면의 JS(API 주소 등)를 받을 수 있다(사용자 결정). 데이터·비밀 값은 없고 API는 로그인이 필요하다.
- 관리자 로그인 화면(JSP)의 성공 이동 파라미터는 Spring Security 처리 그대로다(9-4에서 화면과 함께 본다). 로그인 폼은 CSRF 토큰이 필요해 다른 사이트가 보낼 수 없다.
- 방문 집계는 옛 방식(세션마다 한 번, 파일, 동시 요청 보호 없음).
- 시험이 올린 사진·로고 파일이 데이터 폴더에 남아 있다(40과 같음).
- 배포하지 않음.
