# 48. JSP·SiteMesh·jQuery·태그 라이브러리 제거와 오류 화면 교체 (9단계 9-5, 2/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-044, R-025, R-036 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/48-jsp-sitemesh-removal.md` |
| 구현 | `03_build/02_screen/48-jsp-sitemesh-removal.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-26 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B3·B4, S4, F11·F12·F15·F16, F13, F18·F19, F20(빌드), F21~F31(React 화면 전부), F32, 새 F33.
- 스키마 변경은 없다(V10 그대로).
- 시험은 시드 `seed46.sql`에서 했다. 끝나고 사용자 DB를 시험 전 백업(`backup48pre.sql`)으로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 150, Failures: 0, Errors: 0, Skipped: 0`(151 − `GliderWikiFunctionsTest` 4 − 예외 처리기 뷰 이름 1 + 오류 화면 4), 화면 `Test Files  17 passed (17)`·`Tests  95 passed (95)`, `BUILD SUCCESS`. PC `tsc --noEmit` 오류 없음 |
| F20(빌드) | `bash sdd/99_toolchain/converter/run.sh build` | ✅ `build exit=0` |
| B3 | 지운 코드 참조 | ✅ 컴파일 성공. `src/main`·`src/test`·`converter/src`·`frontend/src`·`docker`에서 `GlobalRequestAttributesInterceptor`·`GliderWikiFunctions`·`CommonInfoService`·`UserConnectionService`·`resource/glider`·`resource/libs`·`WEB-INF/views`·`json_` 참조는 "48에서 지움"을 적은 주석뿐이다 |
| B1(WAR) | 실행 중인 앱의 `/tmp/target/ltis-tas-wiki.war`를 `jar tf` | ✅ `WEB-INF/views: 0`, `resource/: 0`, `jsp: 0`. `sitemesh`·`jstl`·`jasper`·`taglibs`·`json-lib`·`flexjson`·`ezmorph` jar 없음. 기본 그림 두 개는 4KB 아래라 화면 JS 안의 data URI다 |
| S4·B2 | `docker compose restart app` | ✅ `/actuator/health` 200 |
| F33·F11·F12·F16·F19·F32 | `bash sdd/99_toolchain/permission/all.sh seed46.sql` | ✅ `OK` 290(47의 264 + 48 절 26), `!!` 0. 판정 줄 원문은 아래에 적는다 |
| F15·F18·F21~F31·F32 | 시드에서 `join` → `main` → `rest` → `account`, `legacy`, `system`·`members`·`admin`·`wikidelete`(각각 시드), `spaces` → `react` → `markdown`, `lists`·`dashboard`·`board`·`spacemanage`·`myinfo`(각각 시드) | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". `OK` 수는 47과 같다: join 8, main 8, rest 6, account 5, legacy 3, system 5, members 6, admin 8, wikidelete 5, spaces 10, react 7, markdown 15, lists 8, dashboard 7, board 8, spacemanage 7, myinfo 6. 판정 줄 원문은 아래에 적는다 |
| 콘솔 오류 | 위 단계 | 47과 같은 세 건뿐이다.<br>• rest가 일부러 보내는 `POST /api/wikis/1/agree` 404.<br>• 시드의 프로필 사진 파일 없음 404.<br>• wikidelete가 일부러 확인하는 404 |
| F13 | 시험 뒤 앱 로그 | ✅ `트랜잭션 누수` 0. ERROR 7건은 48 절과 `read.sh`가 일부러 보낸 요청 값 오류 1건(`/space/main/abc`)과 405 6건(`POST /space/checkSearchSpaceInfo`)이다. 감싼 예외를 ERROR로 남기는 것은 전과 같다 |
| 되돌리기 | `backup48pre.sql` 복원 | ✅ `공간 3, 회원 3, V10` |

권한 행렬 48 절(F33)의 판정 줄 원문:
- `OK viewer    기대 404 실제 404  없는 화면 주소 (HTML) <!doctype html><html lang="ko">…`
  - `형식: text/html;charset=UTF-8, 제목: 페이지를 찾을 수 없습니다, JSP 흔적: 0`
- `OK viewer    기대 404 실제 404  없는 API 주소 (JSON)`, `… 없는 API 주소 POST (JSON, 토큰 있음)`
  - `본문: {"error":{"code":"NOT_FOUND","message":"주소가 바뀌었거나 지워졌습니다."}}`
- `OK viewer    기대 400 실제 400  화면 요청의 요청 값 오류 /space/main/abc (HTML)`, `제목: 요청이 올바르지 않습니다`
- `OK viewer    기대 403 실제 403  일반 회원의 관리자 화면 /app/admin (HTML)`, `제목: 권한이 없습니다`
- `OK viewer    기대 403 실제 403  일반 회원의 관리자 API (JSON)`, `… 관리자 API POST (JSON)`
- `OK guest     기대 302 실제 302  비로그인의 없는 주소 (로그인 필요)`
- `OK guest     기대 404 실제 404  비로그인의 없는 화면 파일 /app/assets/r048-none.js (HTML)`, `제목: 페이지를 찾을 수 없습니다`
- 옛 정적 파일 5개(`jquery-1.7.2.js`·`wiki.js`·`common.css`·`default_img.jpg`·`visitCountInfo.dat`) viewer `404`, `visitCountInfo.dat` admin `404`, 비로그인의 옛 jQuery `302`.
- 옛 JSON·화면 주소 GET 6개(`/menu/T`·`/menu/sub/T`·`/menu/headerMenu`·`/common/userinfo`·`/user/viewProfile`·`/tempupload`) `404`, `/api/authority/wiki` `404`(JSON), `POST /registUpload`·`POST /user/addfriend` `404`, `POST /space/checkSearchSpaceInfo` `405`.
- `read.sh`: `옛 메뉴 확인 /api/authority/wiki (지움 404)` 모든 역할 `404`, `옛 조회 확인 /space/checkSearchSpaceInfo (지움 405)` 모든 역할 `405`.
- `lists.sh`: `/api/menus  stranger[] viewer[]`(비공개 이름 없음).

브라우저 도구의 바뀐 단계(판정 줄 원문):
- main `friends: 200 {"data":{"message":"이미 관심인맥으로 등록되어 있습니다."}}`(시드에 이미 있는 인맥, fetch POST `/api/friends`).
- rest `로그아웃 뒤 /dashboard → /app/login`(React 헤더 로그아웃), `토큰 바뀜: true, 예전 화면의 AJAX: 404`(일부러 없는 주소, 403이 아님).
- react `favorite: 200 {"data":{"added":true}}`(fetch POST `/api/spaces/1/favorite`).

### 고친 것 (검증에서 찾음)
- `AuthenticationUtils.java`의 import 한 줄을 Git Bash `sed -i`로 지우다 파일 전체 줄바꿈이 LF로 바뀌었다. 되돌리고 `sed -b`로 다시 지웠다(diff 1줄).
- PC에서 Vitest 전체를 돌릴 때 부하로 2건이 시간 초과였다(`AdminMemberPages`·`SpaceManagePages`). 두 파일만 돌리면 통과했고, 공식 판정인 컨테이너 B4에서는 95건 모두 통과했다.

## 남은 위험
- 감싼 예외(요청 값 오류 400, 405)를 앱 로그에 ERROR와 스택으로 남긴다(전부터 같음). 로그가 시끄러울 수 있다.
- 실행형 JAR 전환(49)이 남았다. WAR 전용 부분(`src/main/webapp/META-INF`, 옛 ERD 파일, `SpringBootServletInitializer`)이 아직 있다.
- 배포하지 않았다.
