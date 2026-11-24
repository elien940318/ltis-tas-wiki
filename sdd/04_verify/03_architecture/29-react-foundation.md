# 29. React 프런트엔드 기반 (7단계) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/29-react-foundation.md` |
| 구현 | `03_build/03_architecture/29-react-foundation.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7. PC Node 26.13.1). **배포하지 않음** |
| 날짜 | 2026-11-24 |

회귀 범위는 계획의 "회귀 범위"(B1~B4, S1·S3·S4, F1·F5·F11·F12·F15·F16·F17·F18, D1) 그대로. 시험 전 개발 DB 백업: scratchpad `r019/before.sql`(회원 3·위키 21), 시험마다 이것으로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B1 | 컨테이너 `mvn -DskipTests package` | ❌ → ✅ 1차 `npm ci` 종료 코드 127(`libatomic.so.1: cannot open shared object file`, Node 26) → Dockerfile에 `libatomic1`, 이미지 다시 만듦. 2차 자바 컴파일 오류 `CacheControl.immutable()`(Spring 6 전용) → 뺌. 3차 `added 129 packages in 13s`, `vite v8.3.7 building…`, `✓ built in 1.47s`(JS 456.54 kB·CSS 253.82 kB), `Copying webapp webResources [/tmp/target/frontend-dist]`, `BUILD SUCCESS`(첫 빌드 3분 47초, 플러그인·Node 내려받기 포함) |
| B1 건너뛰기 | `-Dskip.frontend=true clean package` | ❌ → ✅ 처음 `basedir /tmp/target/frontend-dist does not exist`(WAR 플러그인) → 프로필에서 `webResources` 비움. `copy-frontend`·`install-node`·`npm-ci` `Skipping`, `BUILD SUCCESS`, WAR의 `app/` 0개 |
| B4 | 컨테이너 `mvn test` | ✅ 자바 `Tests run: 56, Failures: 0, Errors: 0, Skipped: 0`(51 + `MeApiVoTest` 3 + `FrontendControllerTest` 2), 화면 `Test Files  2 passed (2)`·`Tests  12 passed (12)`, `BUILD SUCCESS`. PC(`C:\` 경로)에서도 12 통과, `tsc --noEmit` exit 0 |
| B2 | 이미지 다시 만든 뒤 `docker compose --profile app up -d app` | ✅ 화면 빌드 포함 재빌드 뒤 `Started TasWikiApplication in 23.616 seconds`, `{"status":"UP"}` |
| B3 | `myinfo/userFavorite`·`userFavorite.jsp`(`src`·`docker`·`pom.xml`·`99_toolchain`), 새 코드의 `getRealPath`, `MyInfoController`의 `WikiFavoriteVo`·`UserFavorService`, `frontend/src`의 `dangerouslySetInnerHTML` | ✅ 0(`getRealPath`는 쓰지 않는다는 주석 1곳). 바꾼 파일 줄바꿈 섞임 0 |
| D1 | 바꾼 매퍼 2개 | ✅ 아래 F18·F16에서 실행(`/api/me/favorites`) |
| F18 화면 제공 | scratchpad `r019/f18.sh`(`04_verify/10_test/README.md` "React 화면 확인"의 확장) | ✅ 아래 표 |
| F16 권한 | `all.sh <시드 SQL>`(stranger의 비공개 공간·위키 즐겨찾기 추가) | ✅ `OK` 38, `!!` 0, `/api/me/favorites  stranger[] viewer[]`, `/user/favorite  stranger[] viewer[]`, `DB를 백업으로 되돌림: 회원 2명, 공간 1개` |
| F16 누수 재현 | 같은 데이터(시드 + `setup.sql` + stranger의 공간 2 즐겨찾기)에서 수정 전·후 쿼리를 SQL로 | ✅ 수정 전 쿼리 `r043비공개공간`, 수정 후(`viewableSpace`, 조회자 5) 0행 → 고친 것이 실제 누수였고 검사가 잡는다 |
| 브라우저 | 시드 상태 DB에서 `run.sh join` → `main` → `rest WIKI=1 NEWUSER=3` → `account NEWUSER=3` → `react` | ✅ join 3·rest 11·account 6·react 5건 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0. main은 1차에서 "인맥 추가"가 `page.goto: net::ERR_ABORTED at …/user/connection`(13건, 아래 메모) → 다시 실행 `addfriend: 200 … 저장되었습니다`, 14건 "403 또는 토큰 없음 0", 콘솔 오류 0 |
| 브라우저 react | 위 react 단계 | ✅ `addFavorite: 200 1`(JSP AJAX) → `/user/favorite`이 `/app/favorites`, `닉네임 사용자, 공간 ["기본공간"]` → `delete: 200 {"data":1}`(`DELETE /api/favorites/SPACE/1 header=true (fetch)`) → 빈 목록 문장 → `/app/no-such-page` 404 화면 → 헤더 링크로 이동 `새로고침 없음 true` → 로그아웃(`POST /logout header=true`) → 비로그인 `/app/favorites` → `/` → 로그인 뒤 `/app/favorites` |
| 개발 서버 | PC `npm run dev`(5173) + Playwright MCP(진단) | ✅ `/app/` 200, 프록시 `/` 200·`/api/me` 401 JSON. 로그인 쿠키로 `/app/favorites` 열림(`GET /api/me`·`/api/me/favorites` 200, 콘솔 오류 0), 삭제 `DELETE /api/favorites/WIKI/7 200` → 다시 조회, 로그아웃 → `localhost:5173/` → 로그인 → `localhost:5173/dashboard`(Host 유지). 증거는 진단용(R-048), 위 브라우저 react 단계가 재실행 가능한 증거 |
| F13·로그 | 시험 뒤 | ✅ `information_schema.innodb_trx` 0, `트랜잭션 누수` 0, 앱 로그 ERROR 0 |
| 되돌리기 | `r019/before.sql`로 복원 | ✅ 회원 3·위키 21·즐겨찾기 Y 2(시험 전과 같음) |

### F18 (`r019/f18.sh`)
| 확인 | 결과 |
|---|---|
| 비로그인 | `GET /app/favorites 302 -> http://localhost:8080/`, `/api/me` `UNAUTHORIZED` 401, `/app/assets/x.js` 302 |
| 저장된 요청 | 비로그인으로 `/app/favorites`를 연 뒤 로그인 → `302 -> http://localhost:8080/app/favorites` |
| 옛 주소 | `GET /user/favorite 302 -> http://localhost:8080/app/favorites` |
| 시작 파일 | `200 text/html;charset=UTF-8`, `Cache-Control: no-cache`, `id="root"` 1, SiteMesh 레이아웃(`name="Subject"`) 0 |
| 자산 | `index-K0F7Kkxc.js 200 application/javascript 456548B`, `Cache-Control: max-age=31536000, public`, CSS 200 `text/css`. 없는 자산 404 |
| 화면 주소 | `/app` 200, `/app/no/such` 200(화면이 404 안내) |
| `/api/me` | user `{"userIdx":2,"userId":"user@taswiki.local","nick":"사용자","grade":1,"admin":false,"passwordChangeRequired":false}`, admin `"grade":9,"admin":true`. 비밀번호 값 없음 |
| `/api/me/favorites` | `{"spaces":[],"wikis":[{"wikiIdx":7,"spaceIdx":1,"title":"r036c","addedAt":"2026-11-23 14:20:32"}]}`. 공간 즐겨찾기 추가 뒤 `spaces:[{"spaceIdx":1,"name":"기본공간",…}]`. (즐겨찾기 행이 있는 위키 3은 삭제된 위키라 원래 조건 `b.we_use_yn='Y'`로 빠짐) |
| CSRF | 토큰 없는 `DELETE` → `CSRF_INVALID` 403, 토큰 있으면 `{"data":1}` 200 → 목록에서 빠짐 |
| 비밀번호 변경 필요 | 플래그 `Y`로 다시 로그인: `/app/favorites 302 -> /user/password`, `/api/me/favorites` `PASSWORD_CHANGE_REQUIRED` 403 (시험 뒤 `N`) |
| 기존 JSP (S1·S3·F5) | `/dashboard`·`/user/profile`·`/user/action`·`/user/connection`·`/user/myspace` 모두 200, SiteMesh 레이아웃 있음 |

### 시험 메모
- 개발 DB(백업 상태)의 회원 2 프로필 사진은 DB에만 있고 데이터 볼륨에 파일이 없다(2026-11-23, 데이터 폴더로 옮기기 전 시험 데이터). 그래서 이 DB로 `/dashboard`를 열면 콘솔 오류(자원 404) 1건이 난다. 처음 react 단계를 이 DB에서 돌렸을 때의 콘솔 오류 1건이 이것이었고(MCP로 요청 확인: `…/thumb/thumb_2026112332114799224778.png => [404]`), 시드 상태 DB에서 다시 돌려 0건. 이번 변경과 관계없다.
- 브라우저 main 단계의 "인맥 추가" 실패는 앞 스텝(템플릿 삭제)이 끝난 뒤 화면이 스스로 이동하는 중에 다음 `page.goto`가 겹친 것이다. 다시 실행하면 통과하고, `/user/connection`은 curl로도 200이다. 도구 README에 적었다.
- 이미지(`docker/app/Dockerfile`)를 바꿨으므로 다른 PC는 `docker compose --profile app build app` 뒤 `up -d`가 필요하다(재시작만 하면 `npm ci`가 127로 실패하고 앱이 뜨지 않는다).

## 남은 위험
- 빌드할 때 nodejs.org·npm 레지스트리에 접속한다. 사내망에서 막히면 미러(`nodeDownloadRoot`, npm `registry`)가 필요하다.
- 앱 재시작마다 화면 빌드(캐시 사용 시 수십 초)가 더해진다. 자바만 고칠 때는 `TASWIKI_SKIP_FRONTEND=true`.
- Windows에서 소문자 드라이브 경로로 Vitest를 실행하면 모든 테스트가 실패한다(PC 개발 때만, 문서에 적음).
- 기존 API(snake_case·배열 응답)는 그대로다. 그 API를 쓰는 화면을 옮길 때 바꾼다.
- 자산(`/app/assets/**`)도 로그인이 필요하다. 로그인 화면은 JSP라 영향이 없지만, 나중에 로그인 화면을 React로 옮기면 비로그인 허용 경로를 정해야 한다.
- 배포하지 않음.
