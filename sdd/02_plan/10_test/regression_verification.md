# 회귀 검증 기준 (Regression Baseline)

작업할 때마다 이 목록에서 영향받는 범위를 골라 02_plan, 03_build, 04_verify에 기록한다.
공통 컴포넌트(인터셉터, 데코레이터 JSP, Spring 공통 설정, 공통 서비스)를 건드리면 범위를 넓힌다.

## 1. 빌드·기동 (모든 작업 필수)
| ID | 항목 | 방법 |
|---|---|---|
| B1 | 전체 빌드 (Maven 컴파일·WAR 패키징) | `04_verify/10_test/README.md`의 B1 (`mvn package`) |
| B2 | Spring 컨텍스트 기동 | 같은 문서의 B2 (`docker compose --profile app`). Root context, `applicationContext`, `rest` 서블릿 초기화 로그 확인 |
| B3 | 금지 참조 0건 | 작업별로 지정한 grep 패턴. **검색 범위는 `src`(main·test 모두), `frontend/src`(2026-11-24 R-019), `docker`, `pom.xml`. `src/test`를 빠뜨리지 않는다** |
| B4 | 단위 테스트 | 같은 문서의 B4 (`mvn test`). 기준선(같은 문서의 판정 기준)보다 나빠지지 않아야 함. 코드를 지우거나 시그니처를 바꾸는 작업에서는 필수 |

## 2. 공통 화면 셸
| ID | 항목 | 관련 파일 |
|---|---|---|
| S1 | 로그인 사용자 공통 레이아웃 (default 데코레이터) | `WEB-INF/views/decorators/default.jsp`, `common/include/*` |
| S2 | 게스트 레이아웃 | `WEB-INF/views/decorators/guest.jsp` |
| S3 | 공통 footer와 헤더 메뉴(하위 메뉴는 `/menu/headerMenu` AJAX) | `common/include/default_footer.jsp`, `default_header.jsp` (2026-11-22까지는 하단 알림 바였으나 알림 제거로 항목을 바꿈) |
| S4 | 브라우저 콘솔 JS 에러 없음 | 공통 JS |

## 3. 기능
| ID | 항목 | 진입점 |
|---|---|---|
| F1 | 로그인·로그아웃 | `/login`. 로그아웃은 POST `/logout`(2026-11-23 R-026, 화면은 `GliderWiki.logout()`), 로그아웃 뒤 remember-me 쿠키도 없음 |
| F2 | 위키 작성·수정·조회 | `WikiController`. 2026-11-25(R-016 31)부터 새 문서 작성과 마크다운 문서의 보기·수정은 React(F19), JSP는 옛 형식 문서의 보기·수정. 32부터 하위 글 작성과 마크다운 문서의 리비전 기록도 React |
| F3 | 공감·즐겨찾기·인맥 추가 | `POST /api/wikis/{idx}/agree`(2026-11-23 R-022에서 DWR 대체), `/space/addFavorite`, `POST /user/addfriend`(2026-11-23 R-026에서 GET → POST) |
| F4 | 공간 가입·초대 | `/space/joinRequest`, `/space/inviteRequest` |
| F5 | 내 정보 화면 | `/user/profile`, `/user/action`, `/user/favorite`, `/user/connection`, `/user/myspace` (2026-11-22까지는 알림 목록이었으나 알림 제거로 항목을 바꿈. 2026-11-24 R-019: `/user/favorite`은 React `/app/favorites`로 이동, F18) |
| F6 | 파일 업로드 | `/tempupload`(옛 편집기), `/api/uploads`(React, F19). 원본 시험 코드 `/upload`는 2026-11-25 R-049에서 지움(404가 정상) |
| F7 | 관리자 시스템관리(접근 제어) | `/admin/filter` (2026-11-23: 메일 설정·테스트 메일은 R-033에서 제거. `/admin/mail`은 404가 정상. 정보관리 메뉴(패치·확장 기능·라이선스)와 `/service/*`는 R-042에서 제거, 404가 정상) |
| F8 | 초기 관리자 자동 생성 (2026-11-23 R-023에서 웹 인스톨러를 대체. `/admin/install`은 404가 정상) | `InitialAdminCreator`: 사용자가 없는 DB + `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD` → 1번 관리자 생성 → 로그인 |
| F9 | 회원 가입과 관리자 승인 | `/registUser` → 승인 대기 로그인 거부 → 관리자 회원 상세(`GET /api/admin/users/{idx}`, 2026-11-23 R-022에서 DWR 대체) → `POST /admin/user/approve`(기본 그룹 가입, R-038) → 로그인 (2026-11-23 R-033에서 가입 인증 링크를 대체) |
| F10 | 로그에 비밀번호 정보가 남지 않음 | 시나리오 실행 중 쌓인 앱 로그 (2026-11-23 추가, `runtime-architecture.md` "로그 규칙") |
| F11 | REST API 공통 동작 (2026-11-23 R-022) | 비로그인 `/api/**` 401 JSON, 권한 없음 403 JSON, 회원 정보에 비밀번호·키 없음 (`01_planning/05_api/api-conventions.md`) |
| F12 | 접근 제어 기본 거부 (2026-11-23 R-036) | 목록에 없는 경로는 비로그인에서 로그인 화면으로, 관리자 경로(`/admin/**`)는 일반 사용자에게 403(POST도 500 아님), 비로그인은 로그인·가입·아이디 찾기만 200(R-041: 메인·공간·위키·업로드 파일도 로그인 화면으로), 로그인 후 원래 주소로 이동 (`04_verify/09_security/16-default-deny.md`의 역할별 경로 표) |
| F13 | 트랜잭션 누수 없음 (2026-11-23 R-040) | 실패하는 요청(본문 없는 `POST /wiki/new`, 현재 비밀번호 오입력) 뒤 `information_schema.innodb_trx` 0건, 앱 로그에 `트랜잭션 누수` ERROR 없음, 이어서 저장한 데이터가 재시작 뒤에도 남음 |
| F14 | 사용자 입력 출력 이스케이프 (2026-11-23 R-025) | 닉네임·위키 제목·공간 이름 등에 `'"<i>X</i>`를 넣고 화면을 열면 `&lt;i&gt;`로 나가고 `<i>` 태그 0, JS 문자열 안은 `'` 형태, `&amp;lt;` 같은 이중 변환 없음 (`04_verify/09_security/19-xss-minimum.md`의 화면 목록) |
| F15 | CSRF 보호 (2026-11-23 R-026) | 토큰 없는·틀린 POST 403(`/api/**`는 `CSRF_INVALID`), 토큰을 붙이면 성공, GET으로 상태를 바꾸던 5곳과 GET `/logout`은 실행 안 됨(2026-11-24 R-044부터 405·400, `/logout`은 404). 화면 JS의 폼·AJAX·업로드는 `sdd/99_toolchain/browser/`로 확인(403·토큰 없음 0). `04_verify/10_test/README.md`의 F15 |
| F16 | 공간 권한 (2026-11-23 R-043) | 비공개 공간에서 권한 없는 회원은 보기·쓰기 403, 조회만 있는 회원은 위키 작성·수정 403, 남의 글·댓글·템플릿·공간 설정 변경 403, 목록(대시보드·검색·더 보기·태그)에 비공개 제목 없음. `sdd/99_toolchain/permission/all.sh <백업>`(변경 행렬 `OK` 38·`!!` 0) |
| F17 | 계정·비밀번호 (2026-11-24 R-018·R-034) | 비밀번호 저장 값이 BCrypt(`{bcrypt}`), `WE_USER_KEY` 없음, 이메일이 아닌 아이디 가입·로그인, 허용하지 않는 아이디 거부, 관리자 비밀번호 초기화(일반 회원 403) → 임시 비밀번호 로그인 뒤 `/user/password` 외 막힘 → 변경, 위조한 자동 로그인 쿠키 거부, 로그에 비밀번호 값 없음. `04_verify/10_test/README.md` "계정·비밀번호 확인", 화면은 `99_toolchain/browser` account |
| F18 | React 화면 (2026-11-24 R-019) | 빌드에 화면 포함(WAR `app/`), 비로그인 `/app/**` → 로그인 → 원래 주소, `/user/favorite` → `/app/favorites`, 시작 파일 no-cache·자산 1년 캐시·SiteMesh 없음, `/api/me`·`/api/me/favorites`(camelCase, 권한 잃은 공간 제외), React 삭제의 CSRF, 비밀번호 변경 필요 회원 차단, Vite 개발 서버. `04_verify/10_test/README.md` "React 화면 확인", 화면은 `99_toolchain/browser` react |
| F19 | 마크다운 위키 (2026-11-25 R-016) | (32) 첨부(저장 전 올린 사람만·저장 뒤 조회 권한, 남의 임시 첨부 400, HTML 첨부는 내려받기), 템플릿(옛 편집기 목록과 분리), 하위 글(글타래·순서·깊이), 리비전 목록·비교·되돌리기와 옛 리비전 주소 이동, HTML 저장(Mermaid SVG·이미지 data URI). (31) React 보기·작성·수정 화면: CodeMirror 입력·툴바, 미리보기, Mermaid SVG, 댓글·즐겨찾기·조회수, 옛 주소 이동, 잠금 문서 403, 다른 탭 저장 뒤 409 안내. (30) 렌더링(GFM·알림 블록·각주·Mermaid 코드 블록)과 새니타이저(XSS 입력 제거), 원문 그대로 저장(md5), 파생 데이터(제목·링크·각주·태그), 수정 리비전·백업 형식·409 충돌, 401·CSRF·400·404, 옛 형식 문서는 옛 편집기 그대로·마크다운 API 거부, 권한 행렬의 마크다운 API. `sdd/99_toolchain/markdown/api.sh`, `permission/all.sh`, `browser/run.sh markdown` |
| F20 | 옛 위키 문서 변환기 (2026-11-25 R-017) | `converter/`: 단위 테스트(태그별 변환·이스케이프·표·목록·각주·그래프·앱 렌더러로 그린 결과), V5 미만 DB에서 멈춤, 옛 저장 경로로 만든 위키·리비전·템플릿의 `report`(DB 그대로)·`convert`(형식·원문 백업·조회 API html·옛 주소 이동)·다시 `convert`(0건)·`restore`(원문 md5)·고친 문서는 되돌리지 않음, V5 스키마. 렌더러·새니타이저(`MarkdownRenderer`·`MarkdownHtmlPolicy`)나 그 의존성을 바꿀 때, 옛 저장 경로를 바꿀 때. `sdd/99_toolchain/converter/run.sh build`, `check.sh` |
| F21 | 위키 목록 화면·원본 홍보 자료 삭제 (2026-11-25 R-019 9-1·R-049) | React 내 위키(`/app/my/wikis`)·검색(`/app/search`, 제목+본문, LIKE 특수 문자 그대로)·키워드(`/app/tags`, 지금 리비전 기준)·템플릿(`/app/templates`) 화면과 API, 옛 주소 8개 이동(`/wiki/mywiki`, `/search?qry=`, `/space/tag`·`/space/tag/{태그}`, `/template`·`/template/list`·`/template/view/{idx}`), 지운 시험 주소 7개 404, 화면에 원본 홍보 문구·플러그인·DB 홍보 메뉴 없음(V6). `sdd/99_toolchain/wikilist/api.sh`, 브라우저 `lists` 단계. 공간 권한은 F16(`permission/lists.sh`) |
| F22 | 공간 보기 화면 (2026-11-25 R-019 9-2) | React 공간 목록(`/app/spaces`, 전체·가입한·개설한)·메인(`/app/spaces/{idx}`, 위키 트리를 글타래로 묶어 맨 위 문서 10개 단위)·정보(`/app/spaces/{idx}/info`)와 API, 옛 주소 5개(`/space`, `/space/entryList`, `/space/openList`, `/space/main/{idx}`, `/space/{idx}`) 이동, 공간 즐겨찾기, 볼 권한이 없는 공간의 403 안내와 가입 신청(409·404 경우), 권한 없는 회원에게 비공개 공간 이름·위키 제목 없음. 확인: 브라우저 `spaces` 단계, 권한 행렬(F16) 35 절·목록 실측 |
| F23 | 공간 관리 화면·그룹 공개 공간의 회원 권한 (2026-11-25 R-019 9-2·R-043) | React 공간 만들기(`/app/spaces/new`, 등급 3)·설정(`/app/spaces/{idx}/settings`, 권한 3종·로고)·가입 관리(`/app/spaces/{idx}/members`, 승인·거절·초대)와 API, 옛 주소 3개(`/space/form`, `/space/{idx}/form`, `/space/joinManage/{idx}`) 이동, 그룹 공개 공간에서 승인한 회원·초대를 수락한 회원이 봄, 초대 수락이 요청의 공간 번호를 믿지 않음, 로고는 실제 그림만. 확인: 브라우저 `spacemanage` 단계, 권한 행렬(F16) 36 절 |
| F24 | 공간 게시판 화면 (2026-11-25 R-019 9-2·R-043) | React 게시판 목록(`/app/spaces/{idx}/board`, 10건 쪽)·보기(본문·제목·댓글은 글자, 조회수는 `POST …/views`)·쓰기·수정·삭제·댓글과 API, 옛 주소 4개(`/space/{idx}/board`, `…/form`, `…/{글}`, `…/{글}/form`) 이동. 글쓰기는 조회 권한, 남의 글·댓글 수정·삭제 403(개설자·등급 9는 됨), 다른 공간 경로·지운 글·다른 글의 댓글 404, 작성자 이름은 세션 닉네임(요청 값 무시). 위키 보기 댓글도 같은 컴포넌트. 확인: 브라우저 `board` 단계, 권한 행렬(F16) 38 줄 |
| F25 | 대시보드 화면 (2026-11-25 R-019 9-3·R-043) | React 대시보드(`/app/dashboard`, `/app` 첫 화면, 로그인 뒤 `/dashboard` → 이동): 상자 7개(최근 위키·최근 공간·전체 위키와 수·최근 공지사항·최근 업데이트·랭킹 3종·키워드), 5건씩 더 보기·접기, 위키·공간 즐겨찾기 별, 회원 이름의 인맥 추가. 권한 없는 회원의 대시보드에 비공개 공간의 위키·공간·글이 없음(목록 실측). 확인: 브라우저 `dashboard` 단계, 권한 행렬(F16) 대시보드 행·목록 실측 |
| F26 | 내 정보 화면 (2026-11-25 R-019 9-3·R-034) | React 프로필(`/app/my/profile`: 이름·닉네임·사이트, 사진, 탈퇴)·비밀번호(`/app/my/password`)·공간 가입/초대(`/app/my/spaces`)·내 인맥(`/app/my/friends`)과 API, 옛 주소 5개 이동(활동 내역은 내 위키로). 회원 번호를 받지 않아 남의 프로필을 고칠 수 없음, 남의 닉네임 409, 사진은 그림만. 비밀번호 강제 변경 중에는 React 변경 화면·`GET /api/me`·`POST /api/me/password`만 열림(F17). 확인: 브라우저 `myinfo`·`account` 단계, 권한 행렬(F16) 40 절 |
| F27 | 로그인·가입 화면 (2026-11-26 R-019 9-3·R-041) | 비로그인 `/`·`/index` → React 로그인(`/app/login`, 통계·아이디 저장·자동 로그인·아이디 찾기 창), 다른 `/app/**`·`/api/**`는 로그인 필요(화면 파일 `/app/assets/**`만 공개), 로그인 실패 `error=bad`·승인 대기 `error=disabled` 안내, 실패 이동은 앱 안의 경로만, 로그인 뒤 저장된 요청·대시보드, 로그인한 채 `/app/login` → 대시보드. 가입(`/app/join`, `POST /api/account/join`): 서버가 길이·중복(409) 검사, 승인 대기로 저장, 옛 가입 주소 없음(`/join`은 이동). 확인: 브라우저 `join` 단계, 권한 행렬(F16) 41 절 |
| F28 | 관리자 첫 화면·콘텐츠 (2026-11-26 R-019 9-4) | React 관리자(`/app/admin`: 수·방문·최근 공간·위키, `spaces` 공간 찾기·수정·관리자 바꾸기·삭제, `wikis` 위키 찾기·상태·관리자 삭제, `keywords` 키워드 더 보기·삭제, `posts` 게시글 찾기·본문(글자로)), 옛 주소 5개 이동, 관리자 로그인은 `/app/login`. 일반 회원은 `/app/admin/**`·`/api/admin/**` 403, 응답에 본문·IP 칸 없음. 확인: 브라우저 `admin` 단계, 권한 행렬(F16) 42 절 |
| F44 | 위키 이동 (2026-12-08 R-066, 65. 그룹 관리자 2026-12-09 R-067, 66) | 처음 쓴 사람(또는 등급 9)이 보기 화면 "이동" 창에서 공간·부모(또는 맨 위)를 골라 옮기면 하위 글이 원래 모양대로 함께 가고 원래 공간 트리에서 사라짐, 댓글·태그·리비전·위키 즐겨찾기(공간 번호)가 따라감, 맨 위로 옮기면 새 묶음의 맨 위. 남의 글은 버튼 없음·403, 옮길 공간에 수정 권한이 없으면 403, 자기 하위 글 아래·지금 자리 400. 등급 3 그룹 관리자는 관리하는 그룹 공간의 남의 글을 옮기고(버튼 보임), 그룹 공간 밖의 남의 글·옮긴 뒤 되돌리기·그룹을 지운 뒤에는 403. 위키 트리·글타래 저장·공간 권한·그룹·이동 API를 바꿀 때 | `99_toolchain/browser/run.sh wikimove`(DB 백업 뒤), 단위 테스트(`WikiMoveServiceTest`), 화면 테스트(`WikiPages.test.tsx` 이동) |
| F45 | 그룹 권한의 사용 여부 (2026-12-09 R-068, 67) | 그룹 공개 공간에서 그룹 회원은 보기·쓰기 가능하고 공간 목록·검색에 나옴. 관리자가 회원을 그룹에서 빼면 보기·쓰기 403이고 목록·검색에서 빠짐, 다시 넣으면 돌아옴. 그룹을 지우면 403이고 공간 정보의 구성원·설정의 고른 그룹에 지운 그룹이 없음. 공간 권한 판정·목록 조각(`viewableSpace`)·그룹 관리를 바꿀 때 | `99_toolchain/browser/run.sh groupaccess`(DB 백업 뒤) |
| F46 | 표 붙여 넣기 (2026-12-09 R-069, 68) | 위키 작성 화면에 엑셀 탭 텍스트(그림 함께)를 붙여 넣으면 업로드 없이 마크다운 표(칸 안 `\|`·`<br>`)가 되고 미리보기에 표, Ctrl+Z 한 번에 원문, HTML 표만 → 표·표 밖 글이 섞이면 그대로, 일반 글·한 줄 탭 글·코드 블록 안은 그대로, 그림만 붙여 넣으면 업로드. 편집기 붙여 넣기·첨부 업로드를 바꿀 때 | `99_toolchain/browser/run.sh tablepaste`(그림 업로드가 임시 첨부를 남기므로 DB 백업 뒤), 화면 테스트(`tablePaste.test.ts`) |
| F47 | 코드 강조 (2026-12-09 R-070, 69) | 보기 화면에서 Java·SQL 코드 블록 강조(키워드 색), 언어 이름, `diff` 줄 배경(+ 초록·- 빨강·@@ 파랑), 언어 없는 블록은 글자 그대로(HTML 글자도 글자), 코드 블록마다 복사 버튼(http에서 "복사됨"), HTML 저장 파일에 강조·색 CSS가 남고 버튼은 없음. 본문 표시·코드 블록 렌더링·내보내기를 바꿀 때 | `99_toolchain/browser/run.sh codehighlight`(위키를 하나 만들므로 DB 백업 뒤), 화면 테스트(`highlight.test.ts`, `MarkdownView.test.tsx`, `exportHtml.test.ts`) |
| F48 | 다크 모드 (2026-12-09 R-071, 70) | PC 설정이 어두운 브라우저로 로그인하면 처음부터 어둡게(바탕·헤더 색, 버튼 "밝게 보기"), 버튼으로 밝게 고르면 새로 열어도 밝게, 위키 보기의 표 머리글·코드 강조·diff·복사 버튼 어두운 색과 Mermaid 흰 바탕, 인쇄 사건 동안 밝게·끝나면 어둡게, HTML 저장은 밝은 색, 로그인 화면은 어둡게 저장해도 밝게. 헤더·본문 CSS·색 모드 설정을 바꿀 때 | `99_toolchain/browser/run.sh darkmode`(위키를 하나 만들므로 DB 백업 뒤), 화면 테스트(`layout/ColorScheme.test.tsx`) |
| F49 | 계층 전환 응답 비교 (2026-12-15 R-091, 88. 89에서 68건 더해 84건) | 서비스·데이터 계층을 표준 구조(SVC·BIZ·DEM·DQM)로 옮긴 기능의 조회 API 응답(상태 코드·본문)이 옮기기 전과 같음(관리자·회원). 옮기는 작업마다 `urls.txt`에 그 기능의 조회 주소를 더한다. 이름 규칙·의존 방향은 B4의 `LayeringRuleTest` | `99_toolchain/layering/snapshot.sh`(GET만, DB를 바꾸지 않음. 옛 코드가 떠 있을 때 먼저 저장) |
| F43 | 위키 임시 저장·접기 버튼·태그 자동완성·이미지 크게 보기 (2026-12-08 R-062~R-065, 64) | 작성·수정 중 내용이 이 브라우저에 임시 저장되고 다시 열면 불러오기·버리기 안내(수정은 리비전이 바뀌었으면 덮어쓰기 경고), 저장·취소·로그아웃하면 지움, 다른 회원 것은 안 보임. 툴바 "접기"가 `<details>` 틀을 넣고 미리보기·보기에서 접힘. 태그 칸이 기존 태그를 문서 수와 함께 제안하고 대소문자만 다르면 기존 표기. 본문 이미지(링크 아닌 것)를 누르면 창에 맞춘 크기로 크게 보고 원본·확대·축소·Esc. 편집 화면·본문 표시·태그·로그아웃을 바꿀 때 | `99_toolchain/browser/run.sh persona64`(DB 백업 뒤), 화면 테스트(`WikiPages.test.tsx`·`MarkdownView.test.tsx`), 단위 테스트(`wikiDraft.test.ts`·`markdownCommands.test.ts`) |
| F42 | 로그인 안내 자리 고정 (2026-11-27 R-058, 60) | 안내 없음·승인 대기(`error=disabled`)·틀림(`error=bad`)에서 로그인 버튼 자리가 같고 회색 상자 안(창 1280·800), 안내가 두 줄 자리 안에 다 보임, 입력하면 입력 안내가 지워짐. 로그인 화면 배치·안내 문구를 바꿀 때 | `99_toolchain/browser/run.sh loginlayout`(DB를 바꾸지 않음)·`join`, 화면 테스트(`GuestPages.test.tsx`) |
| F41 | 다이어그램 크게 보기 (2026-11-27 R-057, 59) | 본문의 그린 그림마다 크게 보기 버튼(그림을 가리지 않음), 버튼·그림 누르기 → 전체 화면 창에 창 너비로 맞춘 복제 그림, 확대·축소·맞춤, Esc 닫기, 수정 화면 미리보기에서도 됨, HTML 저장 파일·인쇄에 버튼 없음. Mermaid 그리기·본문 표시·HTML 저장을 바꿀 때 | `99_toolchain/browser/run.sh editorview`(시험 데이터 55 뒤)·`markdown`(HTML 저장 `zoomButton:false`), 화면 테스트(`MarkdownView.test.tsx`·`exportHtml.test.ts`) |
| F40 | 위키 편집기 보기 방식과 미리보기 높이 (2026-11-27 R-056, 58) | 다이어그램이 많은 문서의 수정 화면에서 미리보기가 안에서 스크롤되고 화면이 길어지지 않음, 분할 보기에서 두 칸의 아래 끝이 같음, 보기 방식(분할 보기·편집만·미리보기만)이 바뀌고 다시 열어도 유지, 편집만이면 미리보기 요청 없음, 전체 화면에도 같은 선택. 분할 보기에서 미리보기가 편집기 커서 줄의 제목을 커서와 같은 높이에 보여 주고(뒤쪽·앞쪽), 미리보기를 직접 스크롤하면 멈췄다가 편집기 줄을 누르면 다시 따라감(2026-12-07 R-061, 63). 편집기·미리보기 화면을 바꿀 때 | `99_toolchain/browser/run.sh editorview`(시험 데이터 55 뒤), 화면 테스트(`WikiPages.test.tsx` 넓은 화면), 단위 테스트(`previewFollow.test.ts`) |
| F39 | 목록 페이지 나눔과 한 번에 볼 개수 (2026-11-27 R-055, 56) | 처음은 모든 목록 20건, 페이지 번호 맨 오른쪽에 개수 선택(10·20·50·100), 바꾸면 첫 페이지부터 그 개수, 마지막으로 고른 값 하나를 다른 목록·다시 연 화면이 이어 씀(57), 위키 트리·게시판은 API `size`(없거나 정한 값 밖은 20), 10건 이하 목록에는 번호·선택 없음. 목록 화면을 바꿀 때 | `99_toolchain/browser/run.sh paging`(시험 데이터 54 뒤), 화면 테스트(`ListPager.test.tsx`·목록·게시판·공간), `SpaceBoardTest`·`WikiTreeTest` |
| F38 | 원본 이름을 metanet으로 (2026-11-26 R-032, 53) | 보안·예외 클래스 이름 변경 뒤 로그인·로그아웃·승인 대기 로그인·접근 거부(화면 403·API 403·CSRF)·권한 식(`leastLevel`)·화면 오류 처리가 그대로, V13 뒤 기본 공간·그룹 설명이 metanet 문구, 옛 형식 값(`GLIDER`)·변환기는 그대로 | 권한 행렬, 브라우저 전 단계, `prod/smoke.sh`, 변환기 빌드, DB 조회 |
| F37 | 쓰지 않는 테이블 삭제 (2026-11-26 R-029, 52) | V12 뒤 13개 테이블이 없음, 알림 3개·`we_glider_backup`은 남음, 빈 DB에서도 V12 적용, 마크다운 위키 수정·리비전 되돌리기가 그대로(차트 정리 쿼리 삭제) | `information_schema` 조회, `99_toolchain/prod/smoke.sh`(빈 DB), `browser/run.sh markdown`·권한 행렬 |
| F36 | 운영 이미지와 시크릿 (2026-11-26 R-020·R-028, 51) | 운영 이미지(JRE 11, 루트 아님, `/app`에 WAR만, WAR에 개발 시드·옛 키 없음), 시크릿이 없거나 비거나 짧으면 기동 거부(값은 로그에 없음), 빈 DB에 Flyway V1~최신·초기 관리자 하나, 로그인·`/api/me`, 화면 파일·오류 화면·CSRF, 업로드가 볼륨에, 컨테이너 재생성 뒤 데이터 유지 | `99_toolchain/prod/smoke.sh` |
| F35 | 옛 화면 구조의 헤더·메뉴·로그인 (2026-11-26 R-052, 50) | 관리자 주 메뉴·하위 메뉴 이름과 순서가 옛 JSP 화면과 같음(V11), 파란 2단 헤더·말풍선 펼침·둘째 줄(닉네임·관리자·로그아웃), 일반 회원에게 등급 3 메뉴(공간생성하기·내가개설한공간)·관리자 링크 없음, 로그인 화면 옛 배치(아이디 찾기·가입 링크, 통계) | `99_toolchain/browser/look.sh`(옛 화면과 같은 크기 그림·메뉴 판정), `browser/run.sh system`·`react`·`join`, 화면 테스트 |
| F34 | 외장 Tomcat 배포와 화면 파일 위치 (2026-11-26 R-015·R-019 9-5, 49) | WAR에 `WEB-INF/classes/app/index.html`이 있고 WAR 루트 `app/`·JSP가 없음. 외장 Tomcat 9(`webapps/ROOT.war`)에서 헬스 200, 로그인 화면·화면 파일 200(1년 캐시), 비로그인 다른 화면 302, 로그인 → 대시보드·`/api/me` 200, 오류 화면 HTML 404·403, 없는 API JSON 404, CSRF 403, `WEB-INF` 직접 열기 404, ERROR·SEVERE 로그 0. 내장 Tomcat(`java -jar`)은 기존 시나리오 전부 | `99_toolchain/war/external-tomcat.sh`, 권한 행렬·브라우저 도구 전 단계 |
| F33 | JSP·SiteMesh·jQuery 제거와 오류 화면 (2026-11-26 R-019·R-044 9-5, 48) | 오류 화면 `/error`: 화면 요청은 HTML(상태·제목·안내 문구, JSP 흔적 없음), `/api/**`는 없는 주소도 JSON 404, 화면 요청의 요청 값 오류 400·권한 없음 403(GET·POST 같음), 비로그인의 없는 주소 302·없는 화면 파일 404. 옛 정적 파일(`/resource/glider`·`/resource/libs`·`/resource/data`)과 옛 JSON 주소(`/menu/**`·`/common/userinfo`·`/user/viewProfile`·`/user/addfriend`·`/space/checkSearchSpaceInfo`·`/api/authority/wiki`·`/tempupload`·`/registUpload`)는 404(405). React 기본 그림(프로필·공간 로고)이 화면 빌드에서 보임 | `99_toolchain/permission/write.sh` 48 절·`read.sh`·`lists.sh`, `browser/run.sh` 전 단계(옛 JS 단계는 fetch·React 버튼으로) |
| F32 | 옛 위키 화면·파서 제거와 옛 형식 문서 (2026-11-26 R-019 9-5, 47) | 옛 주소(`/wiki/{idx}`·`pdf`·`fullscreen`·`edit`·`new`·`editor`·`engine`·`diff`, `/template/list` 등)는 React로 이동(302), 옛 저장 경로·내보내기·`/wikiPreviewTag`·`/exp/pdf`는 404. 옛 형식 문서: 조회 API는 `source`만(HTML 없음), React 보기는 변환 안내·원문(글자), 볼 권한만으로 수정 403, 수정 권한으로 저장하면 형식 MARKDOWN·백업은 GLIDER, 옛 형식 리비전 되돌리기 400 | `99_toolchain/permission/write.sh` 47 절·`read.sh`, `browser/run.sh legacy GWIKI=…`(main·rest의 옛 주소 이동) |
| F31 | 헤더 메뉴·메뉴 관리·접근 제어 (2026-11-26 R-019 9-4, 46) | React 헤더 주 메뉴가 메뉴 데이터로 그려짐(V9 기본: 대시보드·공간·위키·내 정보, 하위 펼침, 등급별·숨김 반영, 안전하지 않은 주소는 링크 아님), `/app/admin/menus`(맨 위·하위 만들기·고치기·숨기기·지우기, `javascript:`·`//` 주소 400, 하위가 있으면 삭제 400), `/app/admin/access`(형식·중복 409·자기 주소 400, 풀기는 사용 안 함), 차단 판정은 접속 주소만(`X-Forwarded-For` 위장 무시), 옛 주소 `/admin/menu`·`/admin/filter` 이동, 일반 회원 403 | `99_toolchain/permission/write.sh` 46 절, `browser/run.sh system`(main의 접근 제어·로그아웃), `AccessControlServiceTest`(필터 판정) |
| F30 | 관리자 회원·그룹 (2026-11-26 R-019 9-4, 45) | React `/app/admin/users`(찾기·등급·전문사용자·포인트 저장, 자기 등급 잠김, 승인 대기 → 승인(기본 그룹), 비밀번호 초기화 → 임시 비밀번호 한 번), `/app/admin/groups`(만들기·고치기·지우기, 기본 그룹은 못 지움, 그룹 회원 넣기·빼기·다시 넣기에 행이 겹치지 않음), 옛 주소 `/admin/user`·`/admin/group` 이동, 일반 회원 403, 응답에 비밀번호 칸 없음, 엑셀 일괄 등록·`/common/download` 404 | `99_toolchain/permission/write.sh` 45 절, `browser/run.sh members`(그리고 rest의 승인·account의 초기화) |
| F29 | 위키 삭제·삭제 이력 (2026-11-26 R-051, 44에서 삭제 플래그 칸을 없앰) | 공간 수정 권한 + (등급 3·8·9 또는 처음 쓴 사람)만 삭제(남의 글·볼 권한만 403), 하위 글이 있으면 확인 창 안내·하위 글은 남음, 지운 행은 남고 `WE_USE_YN='N'`·보호 코드 9·지운 회원·시각(`WE_DEL_YN` 칸은 없음), 지운 문서는 보기(404)·목록·검색·트리에서 빠짐, 관리자 "삭제된 위키" 이력. 확인: 브라우저 `wikidelete` 단계, 권한 행렬(F16) 43 절 |

## 4. 데이터
| ID | 항목 |
|---|---|
| D1 | MyBatis 매퍼 XML의 쿼리 ID와 DAO 호출이 서로 맞는지 |
| D2 | 스키마 변경 여부 (변경했다면 Flyway `db/migration/V<N>__*.sql`을 추가하고 이미 적용한 V 파일은 고치지 않음. 기존 DB 재기동과 빈 DB 기동을 모두 확인. `01_planning/04_data/schema-management.md`, 2026-11-24 R-039) |

## 현재 자동화 수준
- B1, B2, B4는 앱 컨테이너 이미지(Maven 포함)로 재현할 수 있다. B2는 `docker compose --profile app`으로 DB가 연결된 상태에서 확인한다.
- F1~F5, S1~S3는 `04_verify/10_test/README.md`의 curl 시나리오로 반복 확인할 수 있다(반자동).
- 공간 권한(F16)은 `sdd/99_toolchain/permission/`의 curl 권한 행렬로 확인한다(2026-11-23 R-043, 시험 데이터를 만들고 백업으로 되돌림).
- 화면 JS가 보내는 요청(폼 제출·AJAX·업로드, F1·F2·F3·F5·F6·F7·F9·F15 일부)은 `sdd/99_toolchain/browser/`의 Playwright 스크립트로 확인할 수 있다(2026-11-23 R-026, 개발 DB를 바꾸므로 백업 후 실행).
- React 화면(F18)은 Vitest 단위 테스트(B4에 포함)와 `99_toolchain/browser`의 react 단계로 확인한다(2026-11-24 R-019).
- 그 밖의 S·F 항목에는 자동화 테스트가 없다. 수동 확인이 필요하며, 하지 못한 부분은 남은 위험으로 기록한다.
