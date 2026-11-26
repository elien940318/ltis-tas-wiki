# 46. 관리자 시스템 화면(메뉴·접근 제어) React 전환과 메뉴 기반 React 헤더 (9단계 9-4, 3/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-022, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/46-admin-system-screens.md` |
| 구현 | `03_build/02_screen/46-admin-system-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B3·B4, S1·S3·S4, F11·F12·F15·F16, F18, F21~F30, 새 F31, F13. 헤더는 모든 React 화면에 있어서 브라우저 전 단계를 다시 실행했다.
- 사용자 DB는 V9 전에 `backup46pre.sql`로 백업했다.
- 시험용 시드는 이렇게 만들었다: `seed44.sql`을 되돌리고, 앱을 기동해 V9·V10을 적용한 뒤, 그 상태를 `seed46.sql`로 덤프했다. 시험은 이 시드에서 했다.
- 끝나고 `backup46pre.sql`을 되돌린 뒤 앱을 기동해 사용자 DB에 V9·V10을 적용하고 `backup46.sql`로 백업했다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 153, Failures: 0, Errors: 0, Skipped: 0`(145 + 메뉴 5 + 접근 제어 3), 화면 `Test Files  17 passed (17)`·`Tests  94 passed (94)`(89 + 시스템 5), `BUILD SUCCESS`. PC `tsc --noEmit` 오류 없음 |
| B3 | 지운 코드 참조 | ✅ `AdminMenuService`·`WeAccess`·`admin/include`·`admin/system`·`views/admin` 참조 0건. 도구에서 `/admin/filter`는 이동 확인용 한 곳뿐 |
| S1·S3·S4·B2 | 시드 DB에서 앱 재기동 | ✅ `Migrating schema \`glider\` to version "9 - react header menus"`, `"10 - access ip length"`, `Successfully applied 2 migrations to schema \`glider\`, now at version v10`, `Started TasWikiApplication in 21.469 seconds`. 사용자 DB에서도 `now at version v10`. 되돌린 결과는 `공간 3, 회원 3, V10, 헤더 메뉴 M 4` |
| F31·F11·F12·F16 | `bash sdd/99_toolchain/permission/all.sh seed46.sql` | ✅ `OK` 261, `!!` 0(45의 219 + 46 절 42). 판정 줄 원문은 아래에 적는다 |
| F31·F15 화면 | 시드에서 `run.sh system` | ✅ 6단계 `OK`, "403 또는 토큰 없음 0". 판정 줄 원문은 아래에 적는다 |
| F18·F21~F30 | 시드에서 `join` → `main` → `rest` → `account`, `members`·`admin`·`wikidelete`(각각 시드), `spaces` → `react` → `markdown`, `lists`·`dashboard`·`board`·`spacemanage`·`myinfo`(각각 시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". `OK` 수: join 8, main 10, rest 9, account 5, members 6, admin 8, wikidelete 5, spaces 10, react 7, markdown 15, lists 8, dashboard 7, board 8, spacemanage 7, myinfo 6.<br>main은 `/admin/filter → React 화면` 막기 `POST 200`·풀기 `DELETE 200`, React 헤더 로그아웃.<br>react는 헤더 펼침 메뉴 `내 정보 › 즐겨찾기`로 `/app/favorites, 새로고침 없음 true` |
| 콘솔 오류 | 위 단계 | 아래 세 건뿐이다(45와 같다).<br>• rest가 일부러 보내는 `POST /api/wikis/1/agree` 404.<br>• 시드의 회원 2번 프로필 사진 파일이 없어서 나는 404(개발 데이터).<br>• wikidelete가 일부러 확인하는 `GET /api/wikis/23` 404 |
| F13 | 시험 뒤 앱 로그 | ✅ `트랜잭션 누수` 0 |

권한 행렬(F31·F11·F12·F16)의 판정 줄 원문:
- 일반 회원 헤더: `대시보드 공간 전체 공간 키워드 위키 내 위키 템플릿 템플릿 만들기 내 정보 프로필 즐겨찾기 공간 가입·초대 내 인맥`. 등급 3 메뉴는 없다.
- 관리자 헤더: 위에 더해 `공간 만들기 내가 개설한 공간`이 있고, 주소는 모두 `/app/…`이다.
- V9 데이터: `M:대시보드=/app/dashboard(Y,1) | M:공간=(Y,0) | M:위키=(Y,0) | M:내 정보=(Y,0) | C:전체 공간=/app/spaces(Y,0) | C:공간 만들기=/app/spaces/new(Y,3) …| C:활동내역=/user/action(N,1)`.
- 메뉴 검사: `javascript:`·`//` 주소, 모르는 등급, 제목 메뉴 아래 400. 하위 메뉴 주소 없음 400. 하위가 있는 메뉴 삭제 400. `일반 회원 헤더에 r046child: 1` → 숨긴 뒤 `0`. 제목 메뉴 고치기 404.
- 접근 제어: `관리자 접속 주소(서버 판정): 172.18.0.1`, 형식·자기 주소 400, 이미 막음 409, IPv6 200, `막은 IP를 X-Forwarded-For로 보내도 영향 없음` 200, 풀기 200 → 다시 404, `46 접근 제어 행: 203.0.113.7=Y 2001:db8:0:0:0:0:0:1=Y, 203.0.113.7 행 수=1`(다시 더해도 같은 행). 정리는 API로 했다.
- 옛 주소와 지운 경로: `/admin/menu`·`/admin/filter` 302, `/admin/filter/create`·`/api/admin/menus/{메뉴}/children` 404.

브라우저 `system` 단계의 판정 줄 원문:
- `공간 하위 ["전체 공간","공간 만들기","내가 개설한 공간","키워드"], 이동 /app/spaces`.
- 메뉴 만들기 `POST 200, 헤더 메뉴로 이동 /app/tags`, 숨김 `PUT 200, 헤더에 숨긴 메뉴 0`.
- `DELETE 200, 하위가 있는 메뉴 400`.
- 일반 회원 `공간 하위 ["전체 공간","키워드"], 관리자 링크 0, /api/admin/menus 403`.

### 고친 것 (검증에서 찾음)
- **화면 버그**: 비밀번호 변경이 필요한 회원이 변경 화면에서 계속 다시 이동했다. 헤더가 `/api/menus`를 부르면 서버가 403 `PASSWORD_CHANGE_REQUIRED`를 주고, 클라이언트가 변경 화면으로 다시 보내는 일이 반복됐다(account 단계 FAIL 3, 403 콘솔 오류 329건). 변경이 필요한 동안에는 헤더가 메뉴를 부르지 않게 고치고 화면 테스트를 추가했다. 고친 뒤 B4, 앱 재기동, 브라우저 전 단계를 다시 실행했다.
- 브라우저 도구 두 곳.
  - react 단계가 "내 즐겨찾기" 헤더 링크를 눌렀는데, 사용자 결정에 따라 V9에서 "내 정보" 펼침 메뉴로 옮겨졌다. 펼침 메뉴를 쓰도록 바꿨다.
  - system 단계의 선택자 두 곳: `위키 지우기`가 `내 위키 지우기`까지 잡아서 `exact`로 바꿨고, 펼침 메뉴가 열리기를 기다리게 했다.
- 단위 테스트의 기대값 계산 실수 두 곳과 가짜 DAO의 목록 메서드 누락을 고쳤다(첫 실행).

## 남은 위험
- 막은 주소에서 오는 요청을 실제로 막는지는 단위 테스트로만 확인했다(같은 PC라 주소를 바꿀 수 없음).
- 프록시 뒤에서 운영할 때 `TASWIKI_FORWARD_HEADERS=native`를 켜지 않으면 모든 요청이 프록시 주소로 보인다. 그러면 프록시 주소를 막는 순간 모두가 막힌다. 설정 방법은 `local-dev-environment.md`에 적었다.
- `RequestManager.getRemoteAddress`(헤더를 믿는 방식)가 기록용 IP에 아직 남아 있다.
- T·S 메뉴와 JSP 헤더용 코드는 9-5에서 정리한다.
- 배포하지 않았다.
