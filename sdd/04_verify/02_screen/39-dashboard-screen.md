# 39. 대시보드 React 전환 (9단계 9-3, 1/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/39-dashboard-screen.md` |
| 구현 | `03_build/02_screen/39-dashboard-screen.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F11·F12·F15·F16·F18·F21·F22·F24, 새 F25). 로그인 뒤 화면이 React가 되어 jQuery를 쓰는 브라우저 단계(join·main·rest·account)도 다시 돌렸다. 사용자 DB를 `backup39.sql`로 백업하고 시험은 `seed35.sql`(시드 상태)에서, 끝나고 `backup39.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 117, Failures: 0, Errors: 0, Skipped: 0`(112 + `DashboardServiceTest` 5), 화면 `Test Files  12 passed (12)`·`Tests  69 passed (69)`(66 + `DashboardPage.test` 3), `BUILD SUCCESS`. PC `npm run typecheck` 오류 없음 |
| B1·B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 23.418 seconds`, `/actuator/health` 200 |
| B3 | `src/main`·`src/test`에서 지운 메서드·쿼리·주소·JSP·태그·JS 이름 grep(`getRecentSpaceList`·`getMyNotiList`·`getUpdatedList`·`getFavorList`·`getAgreeList`·`getUserPointList`·`getAllSpaceCount`·`getAllWikiCount`·`getMoreWikiList`·`MainManage.getWikiList`·`/moreitem`·`/delFavorite`·`space/addFavorite`·`mainService.js`·`common:wikilist`·`common:taglist`·`space:spacelist`·`space:updatedlist`) | ✅ 0건(설명 주석 3줄만) |
| F16·F11·F12 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 117, `!!` 0(38의 118에서 지운 `/space/addFavorite` 줄 1개를 뺌, 같은 확인은 36 절 `OK stranger 기대 403 실제 403 공간 즐겨찾기 API`). 조회 행렬 `대시보드 API /api/dashboard (로그인, 목록은 걸러짐) 200 200 200 200 200`, `대시보드 목록 API 모르는 구간 (400) 400 400 400 400 400`, `옛 대시보드 /dashboard (이동 302) 302 …`. **목록 실측**: `/api/dashboard stranger[] viewer[r043secret,]`, `/api/dashboard/recent-wikis stranger[] viewer[r043editorwiki,r043mdwiki,r043secret,]`, `all-wikis` 같음, `/api/dashboard/spaces stranger[] viewer[r043비공개공간,]`, `/api/dashboard/notices stranger[] viewer[r043secretpost,r043비공개공간,]`, `/api/dashboard/updates stranger[] viewer[r043editorwiki,r043mdwiki,r043private,r043secret,]` |
| F25·F15 화면 | 시드 DB에서 `run.sh dashboard` | ✅ 7단계 `OK`, `합계 16, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. 비공개 공간의 위키·글·공간 이름이 화면 HTML에 없음, 더 보기 `GET …/recent-wikis?page=2`, 위키 별 `POST` → `DELETE`, 인맥 추가 `POST /api/friends` |
| F24·F23·F22·F21·S1·S3·S4·F18 | 시드 DB에서 `board`, `spacemanage`(각각 시드), `spaces` → `main` → `react` → `markdown`, `lists`(시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". `OK`·요청 수 board 8·13, spacemanage 7·7, spaces 10·19, main 11·12, react 7·5, markdown 15·33, lists 8·7. 1차에서 lists의 JSP 하단·헤더 검색창 단계가 로그인 직후 화면(이제 React)에서 실패 → JSP 화면(`/user/profile`)으로 가게 고쳐 다시 실행 |
| 계정 흐름 | 시드 DB에서 `join` → `main` → `rest WIKI=23 NEWUSER=5` → `account NEWUSER=5` | ✅ OK 1·11·9·5, 모두 FAIL 0, "403 또는 토큰 없음 0"(1차 일괄 실행에서 `account`를 `NEWUSER` 없이 돌려 실패한 것은 절차 문제로, 절차대로 다시 실행) |
| 콘솔 오류 | 위 단계 | 남은 것은 모두 알던 것: react·lists·rest의 `/user/profile`·`/app/dashboard`에서 회원 2번 예전 프로필 사진 404(`/user/profile` HTML의 `src` 확인 `/resource/real/2/20261123/thumb/thumb_2026112332114799224778.png 404`, 대시보드 최근 업데이트에도 같은 사진), rest의 1건은 단계가 일부러 보내는 `POST /api/wikis/1/agree` 404("예전 화면의 AJAX: 404") |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup39.sql` 복원 | ✅ 공간 1·2·3, 회원 3명 |

## 남은 위험
- 회원 2번(개발 DB)의 예전 프로필 사진 파일이 없어 대시보드 최근 업데이트·프로필 화면에서 404가 난다(데이터 문제, 40에서 프로필 화면을 옮길 때 다시 본다).
- 첫 화면(`/`, `index.jsp`)의 위키 목록·수 쿼리는 그대로(41).
- 활동포인트 랭킹은 공간과 무관하게 모든 회원(옛 동작).
- 배포하지 않음.
