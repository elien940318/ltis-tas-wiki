# 18. 비로그인 조회 차단 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-041 |
| 계획 | `02_plan/09_security/18-guest-read-block.md` |
| 검증일 | 2026-11-23 |
| 환경 | 로컬 Docker(앱 + MySQL 5.7). **배포하지 않음** |

## 빌드·기동
| ID | 방법 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | ✅ BUILD SUCCESS, 22건 실패 0 |
| B2 | `docker compose restart app` 두 번 | ✅ 기동 오류 없음 |

## 비로그인 (302는 로그인 화면 `/`로)
시험용 업로드 파일 `resource/real/r041test.txt`, `resource/temp/1234567.html`을 컨테이너에 만들어 확인하고 지웠다.

| 경로 | 결과 |
|---|---|
| `/`, `/index`, `/join`, `/admin/wikiadminlogin` | ✅ 200 |
| `/resource/glider/common/tas-api.js`, `/resource/libs/jquery/jquery-1.7.2.js` | ✅ 200 |
| `POST /api/account/find-id`(없는 정보) | ✅ 200 `rtnResult:-1` |
| `POST /checkUesrId` | ✅ 200 |
| `/index?login_error=true`(로그인 실패 화면) | ✅ 200 |
| `/dashboard`, `/search`, `/syntax`, `/moreitem/recent` | ✅ 302 |
| `/space`, `/space/1`, `/space/main/1`, `/space/tag`, `/space/1/board` | ✅ 302 |
| `/wiki/18`, `/wiki/18/getComment`, `/wiki/list/1`, `/wiki/fullscreen/18`, `/wiki/pdf/18`, `/wiki/diff/18/1/2`, `/wiki/download` | ✅ 302 |
| `/menu/M`, `/menu/headerMenu`, `/user/viewProfile` | ✅ 302 |
| `/resource/real/r041test.txt`, `/resource/temp/1234567.html` | ✅ 302 (전에는 200) |
| `/wiki/getHtmlFile?file_name=1234567.html`, `POST /wiki/htmlDownload` | ✅ 302 (전에는 보안 필터 밖) |
| `/resource/data/user.data.sql`, `/resource/data/visitCountInfo.dat` | ✅ 302 (전에는 200) |
| `GET /api/authority/wiki`, `/api/user/me` | ✅ 401 JSON |
| 첫 화면 | ✅ 위키 링크 0건, "로그인하면 볼 수 있습니다." 2곳, "둘러보기" 0건 |

## 로그인 후 이동
| 시나리오 | 결과 |
|---|---|
| 비로그인 `/wiki/18` → 로그인 | ✅ 302 `/wiki/18` |
| 저장된 요청 없이 첫 화면에서 로그인 | ✅ 302 `/dashboard`(전과 같음) |
| 비로그인 `/space/1` → 비밀번호 오입력 → 다시 로그인 | ✅ 302 `/index?login_error=true` → 302 `/space/1` |
| 로그아웃 뒤 `/dashboard` | ✅ 302 `/` |

## 로그인한 사용자
| 경로 | 사용자 | 관리자 |
|---|---|---|
| `/dashboard`, `/search`, `/syntax`, `/space`, `/space/1`, `/space/main/1`, `/space/1/board`, `/wiki/18`, `/wiki/fullscreen/18`, `/wiki/pdf/18`, `/menu/M`, `/user/viewProfile`, `GET /api/authority/wiki` | ✅ 200 | — |
| `/resource/real/…`, `/resource/temp/…`, `getHtmlFile`(정상 이름) | ✅ 200 | — |
| `POST /wiki/htmlDownload` → 만든 파일 `getHtmlFile` | ✅ `SUCCESS` → 200 | — |
| `getHtmlFile?file_name=../../WEB-INF/web.xml` | ✅ 거부(`FilePermitMsgException`, 오류 화면 404) | — |
| `/resource/data/user.data.sql`, `/admin/index`, `/space/form` | ✅ 403 | ✅ 200 |
| `/user/profile`, `/wiki/new/1`, `/wiki/edit/18`, `/space/1/board/form`, `/wiki/mywiki` | ✅ 200 | — |
| 첫 화면 | ✅ 위키 링크 8건, "둘러보기" 표시 | — |

`/wiki/18/getComment`를 파라미터 없이 부르면 로그인해도 404다(필수 파라미터가 없을 때의 기존 동작).

## 회귀
| ID | 결과 |
|---|---|
| S1·S2 | ✅ 로그인 화면·가입 화면 200, 정적 파일 200 |
| F1 | ✅ 로그인·로그인 실패·로그아웃, 관리자 로그인 화면 |
| F2~F5 | ✅ 위 표(공간·게시판·위키 보기·작성 화면, 내 정보) |
| F6 | ✅ 업로드 파일은 로그인하면 200 |
| F9 | ✅ 가입 화면, 아이디 중복 확인 |
| F11·F12 | ✅ 비로그인 401 JSON, 관리자 경로 403 |
| 그 밖 | ✅ 열린 트랜잭션 0. 앱 로그의 ERROR 4건은 모두 시험 중 일부러 잘못 보낸 요청(없는 필드, 파라미터 누락, 잘못된 파일 이름) |
| 줄바꿈 | ✅ 바뀐 파일의 CR·LF 수가 변경 전과 같은 형태 |

## 남은 위험
- 브라우저로 직접 누르는 확인은 하지 않았다. 확인할 것: 비로그인 첫 화면 모양, 위키 화면에서 로그아웃된 채 이미지가 보이지 않는지, 로그인 후 원래 위키로 돌아가는지.
- **로그인 전에 보려던 주소는 마지막 요청으로 저장된다.** 세션이 끝난 화면에서 AJAX나 이미지 요청이 먼저 막히면 로그인 후 그 주소로 갈 수 있다(예: 이미지 파일). 지금 화면들은 페이지 요청이 먼저 막혀서 문제가 드러나지 않았다. 생기면 Security 5 전환(4단계)에서 저장할 요청을 GET 페이지로 제한한다.
- 내려받은 HTML 파일의 이미지는 서버 주소(`/resource/real/…`)를 가리킨다. 이제 로그인한 브라우저에서만 이미지가 보인다.
- 로그인한 사용자는 비공개 공간의 위키도 주소로 열 수 있는지 등 공간·위키 단위 권한은 이번 범위 밖이다(기존 동작).
- 업체 서버용 `/service/*` 4개는 비로그인으로 열려 있다(R-028).
- 화면의 비로그인 분기 코드는 남아 있다(쓰이지 않음). Vue 전환 때 정리한다.
