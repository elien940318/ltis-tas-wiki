# 42. 관리자 기반·콘텐츠 화면 React 전환 (9단계 9-4, 1/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043, R-049 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/42-admin-content-screens.md` |
| 구현 | `03_build/02_screen/42-admin-content-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F11·F12·F16, F15, F7·F9·F17, F18·F21~F27, 새 F28). 사용자 DB를 `backup42.sql`로 백업하고 시험은 `seed35.sql`(시드 상태)에서, 끝나고 `backup42.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 136, Failures: 0, Errors: 0, Skipped: 0`(131 + `AdminContentServiceTest` 5), 화면 `Test Files  15 passed (15)`·`Tests  85 passed (85)`(79 + `AdminPages.test` 6), `BUILD SUCCESS`. PC `npm run typecheck` 오류 없음 |
| B1·B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 29.461 seconds`, `/actuator/health` 200 |
| B3 | `src/main`·`src/test`에서 지운 메서드·쿼리·JSP·주소 grep(`getSpaceListMonth`·`getSpaceSearchList`·`getBbsSearchList`·`getWikiListMonth`·`getMoreKeyword`·`getWikiListInSpace`·`AdminManage.getSpaceDetailInfo`·`getWikiSearchList`·`getWikiDetailInfo`·`getKeywordList`·`admin/adminIndex`·`admin/adminLogin`·`admin/contents/`·`/admin/preview`·`board/preview`·`startRow`) | ✅ 0건(관계없는 공용 클래스의 같은 이름 변수 `startRow`만) |
| F16·F11·F12·F28 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 172, `!!` 0(41의 146 + 42 절 26). `OK owner 기대 403 실제 403 일반 회원 /api/admin/overview`(관리자 API 6개·`/app/admin`·`/app/admin/spaces`·공간 수정·위키 삭제 모두 403), `OK admin 기대 200 … 첫 화면 API {"data":{"counts":{"users":6,"spaces":2,"wikis":4,"tags":1,…`, 공간 상세 200·없는 공간 404, 공간 수정 노출 값 틀림·없는 회원 400, 위키 목록 모르는 상태 400, 위키 상태 모르는 상태 400·없는 위키 404, 키워드·게시판·게시글 200, `/app/admin` 200, `/admin/index` 302, 비로그인 `/admin/wikiadminlogin` 302. 응답 칸 `위키 목록 칸: agree authorNick createdAt … wikiIdx`, `본문·IP 칸 없음: 0` |
| F28 화면 | 시드 DB에서 `run.sh admin` | ✅ 8단계 `OK`, `합계 11, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. `/app/admin 403, /api/admin/overview 403`(일반 회원), `통계 "방문 (전체 / 오늘) 32 / 32 회원 2 그룹 1 공간 2 위키 2 태그 1", 헤더 관리자 링크 /app/admin`, 공간 `PUT 200`, 위키 `상태 PUT 200, 삭제 DELETE 200`, 키워드 `DELETE 200`, 게시판 `본문 "<b>r042</b> 본문"`(글자로), 공간 삭제 `DELETE 200` → 목록에서 사라짐. 1차 실행에서 콘솔 오류 2건을 찾아 고친 뒤(아래) 다시 실행한 결과 |
| F17·F9·F7·계정 흐름 | 시드 DB에서 `join` → `main` → `rest WIKI=23 NEWUSER=5` → `account NEWUSER=5`(jsconstants 수정 뒤 다시) | ✅ OK 8·10·9·5, 모두 FAIL 0, "403 또는 토큰 없음 0". main: JSP 관리자 화면 로그아웃 → 로그인 화면, 옛 관리자 로그인 주소 → `/app/login` → 로그인 → `이동: /app/admin` |
| F18·F21~F27·S1·S3·S4 | 시드 DB에서 `spaces` → `react` → `markdown`, `lists`·`dashboard`·`board`·`spacemanage`·`myinfo`(각각 시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. `OK`·요청 수 spaces 10·19, react 7·5, markdown 15·33, lists 8·7, dashboard 7·16, board 8·12, spacemanage 7·7, myinfo 6·11 |
| 콘솔 오류 | 위 단계 | 남은 것은 rest의 1건뿐: 단계가 일부러 보내는 `POST /api/wikis/1/agree` 404 |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup42.sql` 복원 | ✅ 공간 3, 회원 3 |

### 고친 것 (검증에서 찾음)
- **오류 화면의 스크립트 오류(옛 문제)**: 일반 회원이 `/app/admin`(또는 `/admin/**`)을 열면 보안 단계가 막아 403 오류 화면(JSP 공통 레이아웃)이 나오는데, 이때는 `loginUser`가 없어 `GliderWiki.LoginUser.isGuest = ;`가 되어 `pageerror: Unexpected token ';'`가 났다 → `jsconstants.jspf`가 `loginUser`가 없으면 비로그인으로 본다
- 공간을 지우면 열린 관리 창이 지운 공간의 상세를 다시 읽어 404가 났다 → 공간 삭제 뒤에는 그 공간의 상세를 다시 읽지 않는다
- 삭제 스크립트(작업 도구)가 `Object[]` 반환형을 찾지 못했다 → 고쳐 다시 실행(저장소 밖)

## 남은 위험
- 회원·그룹(43), 메뉴·접근 제어(44) 화면은 아직 JSP다. 그 헤더의 콘텐츠 메뉴는 이동 주소를 탄다
- 지운 위키 목록·되살리기 기능은 없다(옛 화면도 버튼만 있었다)
- 시험이 올린 사진·로고 파일이 데이터 폴더에 남아 있다(40과 같음)
- 배포하지 않음
