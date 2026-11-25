# 34. 위키 목록 화면 React 전환과 원본 홍보 자료 제거 (9단계 9-1) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-049, R-045, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/34-wiki-list-screens.md` |
| 구현 | `03_build/02_screen/34-wiki-list-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1~S4, F1·F2·F5·F6·F11·F12·F15·F16·F18·F19·F20, 새 F21) 그대로. 시험 전에 개발 DB를 scratchpad `backup34.sql`(V5)로, 앱을 다시 띄워 V6을 적용한 뒤 `final34.sql`(V6, 회원 3·공간 2)로 백업했다. 개발 DB에 예전 시험 회원(4번 tester1)·공간(2번 r022space2)이 있어 권한 행렬의 전제(회원 1·2, 공간 1만)와 맞지 않으므로, 이 둘(회원 4의 프로필·그룹 소속 포함, 다른 참조 없음)을 지운 `seed34.sql`을 만들어 시나리오마다 이것으로 되돌렸다. 끝나고 `final34.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ 1차(구현 직후) `Tests run: 83, Failures: 0, Errors: 0, Skipped: 0`(79 + `WikiListServiceTest` 4), 화면 `Test Files  8 passed (8)`·`Tests  46 passed (46)`(39 + `ListPages.test` 7), `BUILD SUCCESS`. (첫 실행은 Git Bash가 `-f /src/pom.xml`을 `C:/Program Files/Git/src/pom.xml`로 바꿔 실패 → `MSYS_NO_PATHCONV=1`.) 최종(검증 중 고친 뒤 다시) `Tests run: 83, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  8 passed (8)`·`Tests  46 passed (46)`, `BUILD SUCCESS`. 묶음 크기 `TemplateNewPage-*.js` 2.22kB(편집기는 `WikiEditPage`와 같은 지연 묶음을 씀), `index-*.js` 356.62kB |
| B1·B2 | `docker compose restart app`(`mvn clean package` + 기동) | ✅ `Migrating schema \`glider\` to version "6 - remove promo menus"`, `Successfully applied 1 migration to schema \`glider\`, now at version v6 (execution time 00:00.218s)`, `Started TasWikiApplication in 26.096 seconds`, health 200. 아래 수정 뒤 세 번 더 기동(같은 결과) |
| B3 | 지운 JSP·뷰 이름, 지운 주소 링크, 홍보 플러그인·함수, 화면의 원본 홍보 문구, `getRealPath`, `dangerouslySetInnerHTML` (`src`·`frontend/src`·`docker`·`pom.xml`) | ✅ 걸린 것은 관계없는 변수 이름(`searchWikiList`·`searchWiki`), 주석, 소스 헤더(`@Project : GLider Wiki`)뿐. 태그 라이브러리 URI(`gliderwiki.org/gftags`)·V1 기준선 데이터·참고 SQL은 제외. `getRealPath`는 주석 3곳, `dangerouslySetInnerHTML`은 `markdown/MarkdownView.tsx` 1곳 |
| F21 | `bash sdd/99_toolchain/wikilist/api.sh`(시드 DB) | ❌ → ✅ 1차 `OK` 67, `!!` 4: ① `GET /sysinfo`·`/list` 기대 404 실제 403 — **보안 설정에 이 두 주소의 등급 9 규칙(16-default-deny)이 남아 있었다** → 규칙 삭제(주소가 없으므로). 계획·대장에 "로그인한 누구에게나 보여 줌"이라고 적은 것도 틀려서(관리자 전용이었음) 바로잡음 ② "본문은 내보내지 않음"이 대소문자를 무시해 형식 값 `"MARKDOWN"`에 걸림(스크립트 오류) → `"markdown":`를 대소문자 구분으로 ③ 템플릿 목록의 JSON 키 순서를 가정(스크립트 오류) → 항목별로. 2차 `OK` 72, `!!` 0. 대시보드 태그 구름 링크 검사 2줄을 더해 최종 `OK` 74, `!!` 0. 주요 줄: `OK 내 위키목록 (302 http://localhost:8080/app/my/wikis)`, `OK 검색(한글·공백 인코딩) (302 http://localhost:8080/app/search?q=%ED%9A%8C%EC%9D%98%20%EB%A1%9D)`, `OK 키워드의 위키 (302 http://localhost:8080/app/tags?tag=r034tag)`, `OK GET /sysinfo (404 )`, `OK POST /upload (404)`, `OK 제목에만 있는 말로 찾음(옛 검색은 본문만)`, `OK %는 글자 그대로(100%)`, `OK _는 글자 그대로(r034_ 없음)`, `OK 옛 리비전의 태그는 세지 않음`, `OK 대시보드: GLiDER`, `OK 대시보드 태그 구름 → React 키워드(인코딩, 지금 리비전·볼 수 있는 공간 기준)`, `OK 플러그인 jquery-about-glider.js 없음 (404)`, `OK 시스템 홍보 메뉴 7개 없음(V6) (0)`, `OK V6 적용 (6 1)` |
| F16 | `bash sdd/99_toolchain/permission/all.sh seed34.sql` | ❌ → ✅ 1차 `OK` 84, `!!` 0이지만 `데이터(34): mdwiki=NULL mdtag=0` — 비공개 공간의 마크다운 위키를 만드는 요청의 JSON 본문에 한글("본문")을 명령줄로 넣어 CP949로 넘어감 → ASCII로. 2차 `OK` 84, `!!` 0, `데이터(34): mdwiki=27 mdtag=1`. **목록 실측에서 아직 JSP인 두 화면의 누출을 찾음**: `/dashboard stranger[ 2 r043mdtag,]`(옛 태그 구름 `CommonManage.getTagList`가 공간 권한을 보지 않음), `/user/action stranger[ 1 r043mdwiki, 1 r043비공개공간,]`(`MemberManage.getMyWikiLogAction`, 계획 조사에서 찾은 내 위키 쿼리) → 대시보드 태그 구름은 새 키워드 기준(`WikiListService.tags`)으로, `getMyWikiLogAction`에 `viewableSpace`(`<bind name="viewerIdx">`). 3차 `OK` 84, `!!` 0, stranger 칸이 빈 줄이 아닌 것은 `/api/tags/wikis?tag=r043mdtag stranger[ 1 r043mdtag,]`(요청한 태그를 `query`로 되돌려 준 것, 항목 없음)과 `/user/myspace stranger[ 2 r043비공개공간,]`(본인이 가입 신청한 공간, 기존과 같음)뿐. 새 API: `/api/me/wikis stranger[] viewer[]`, `/api/search/wikis?q=r043 stranger[] viewer[r043editorwiki,r043mdwiki,r043secret,r043비공개공간,]`, `/api/tags stranger[] viewer[r043mdtag,]`. 태그 구름 링크를 바꾼 뒤 다시 실행해 같은 결과 |
| F19 | `bash sdd/99_toolchain/markdown/api.sh`(시드 DB) | ✅ `OK` 119, `!!` 0(33의 120에서 옛 템플릿 목록 화면 확인 2줄을 이동 확인 1줄로: `OK 옛 템플릿 목록 주소 → React(34) (302 http://localhost:8080/app/templates)`) |
| F20 | `bash sdd/99_toolchain/converter/run.sh build`, `check.sh`(시드 DB) | ❌ → ✅ `build exit=0`. 1차 `OK` 46, `!!` 1: `Flyway V5: 기대 [5] 실제 [6]` — 확인 스크립트가 최신 버전을 5로 고정 비교 → V5 행이 적용됐는지로. 2차 `OK` 47, `!!` 0(33과 같은 수). 옛 템플릿 저장(`POST /template/new/save`)·`템플릿이 React 목록에`도 통과 |
| S1~S4·F1·F2·F5·F6·F15·F18 | 시드 DB에서 브라우저 `main` → `react` → `markdown` → `lists` | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". 요청 수 main 13(옛 템플릿 작성·삭제 2건을 lists로 옮김)·react 5·markdown 33·lists 7. 콘솔·페이지 오류 main·react·markdown 0, lists 1차 1건 `user /dashboard console: Failed to load resource: the server responded with a status of 404 ()` — 회원 2번의 예전 시험 프로필 사진(`/resource/real/2/20261123/thumb/…png`, 파일 없음, 브라우저 README에 적힌 기존 상황)으로 확인, 다시 실행 0 |
| F21 화면 | 위 `lists` 단계 | ✅ 8단계 `OK`: `하단 링크 ["홈으로..."]`(홍보 문구 없음), 시험 문서 `200 {"data":{"wikiIdx":26,"revision":1}}`, JSP 헤더 검색창 → `/app/search?q=…` → 보기, React 헤더 검색창 `/app/search?q=%EB%AA%A9%EB%A1%9D%20%ED%99%94%EB%A9%B4, 새로고침 없음 true`, `/wiki/mywiki` → 내 위키, `/app/tags?tag=r034 브라우저`, `templates POST: 200` → 보기(서버가 그린 제목), `templates DELETE: 200` |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0, `innodb_trx` 0. `ERROR` 4건 모두 `GliderwikiHandlerExceptionResolver : null`(권한 행렬 실행마다 1건, `/common/download` 경로 조작 시험, 32 검증과 같은 기존 동작) |
| 되돌리기 | `final34.sql` 복원 → `docker compose restart app` | ✅ 회원 3·공간 2·Flyway 6·시스템 메뉴 2(`둘러보기`, 예전 시험 행 `r022menu2`), `Schema `glider` is up to date. No migration necessary.`, `Started TasWikiApplication in 21.918 seconds`, health 200 |

### 고친 것 (검증에서 찾음)
- **지운 주소의 보안 규칙**: `/sysinfo`·`/list`의 등급 9 규칙이 남아 비관리자에게 404 대신 403. 주소를 지웠으므로 규칙도 지웠다.
- **대시보드 태그 구름과 `/user/action`의 공간 권한**: 새 API는 걸렀지만 아직 JSP인 두 화면이 옛 쿼리를 써서 권한 없는 회원에게 비공개 공간의 태그 이름, 권한을 잃은 공간의 내 글 제목·공간 이름이 보였다(마크다운 저장이 태그를 `Y`로 넣으면서 태그 구름에 드러남). 태그 구름은 키워드 화면과 같은 기준(지금 리비전, 볼 수 있는 공간, 많은 순 50개)으로, 링크는 `/app/tags?tag=`(`c:url`로 인코딩)로 바꾸고, 활동 내역 쿼리에 공간 권한 조각을 넣었다.
- 도구: 변환기 확인의 Flyway 버전 고정, F21 스크립트의 대소문자·키 순서 가정, 권한 행렬의 한글 명령줄 인자.

### 시험 메모
- 새 템플릿 화면의 CodeMirror 입력은 브라우저 `lists` 단계(키보드 입력 → 미리보기 제목)로 보고, 화면 테스트는 편집기를 글상자로 바꿔 흐름만 본다(31·32와 같음).
- 검색은 `LIKE` 전체 탐색이다. 시드 DB 규모에서는 문제없었고 큰 DB의 속도는 재지 않았다.

## 남은 위험
- 옛 `TagService.getTagList`·`createWikiListWithTag`·`createSpaceListWithTag`, `CommonManage.getWikiSearchList`는 이제 쓰는 곳이 없다(9-5에서 옛 코드와 함께 정리).
- 대시보드·`/user/action`·공간 화면 등 다른 JSP 목록은 9-2·9-3에서 옮긴다. 이번에 권한 조각을 넣은 것은 목록 실측에서 드러난 두 곳뿐이다(나머지 목록 실측 행은 stranger 칸이 비어 있음).
- 옛 형식(GLIDER) 문서는 목록에서 "옛 형식" 배지와 함께 보이고, 열면 보기 화면이 JSP로 보낸다. 9-5 전까지 사내 구축 때 변환기를 반드시 돌린다(사용자 결정).
- 배포하지 않음.
