# 34. 위키 목록 화면 React 전환과 원본 홍보 자료 제거 (9단계 9-1) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-049, R-045, R-043 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `32-markdown-wiki-extras`, `31-markdown-wiki-screens`, `29-react-foundation` |
| 계획 | `02_plan/02_screen/34-wiki-list-screens.md` |
| 검증 | `04_verify/02_screen/34-wiki-list-screens.md` |
| 날짜 | 2026-11-25 |
| 이후 변경 | `35-space-view-screens`(목록 화면의 공간 이름 링크를 React 공간 메인으로, 권한 행렬 목록 실측의 옛 공간 목록 행을 새 API로), `40-my-info-screens`(활동 내역 `/user/action`을 내 위키로 이동), `46-admin-system-screens`(헤더 메뉴를 메뉴 데이터로, V9로 기본 메뉴를 React 주소로), `47-legacy-wiki-removal`(즐겨찾기 위키 링크를 React로, 옛 위키 화면 삭제), `56-list-paging`(내 위키·검색·키워드·템플릿 목록을 화면에서 20건씩 나누고 개수 선택), `58-editor-view-modes`(새 템플릿 미리보기 높이 고정), `81-template-edit`(템플릿 수정 화면 `/app/templates/:idx/edit`, 목록·보기의 수정 단추, 새 템플릿 화면을 수정과 같이 씀) |

## 결과 요약
내 위키 목록·위키 검색·키워드·템플릿(목록·보기·작성) 화면을 React로 옮기고, 옛 주소 8개는 새 화면으로 이동시켰다. 여러 공간을 가로지르는 새 목록 API는 모두 공간 권한 조각을 넣었다(옛 내 위키·태그 구름 쿼리는 넣지 않았다. 검증에서 아직 JSP인 대시보드 태그 구름과 `/user/action`이 옛 쿼리로 새는 것을 찾아 함께 고쳤다). 검색은 제목+본문, 키워드는 지금 리비전의 태그 기준이다. 원본 홍보 자료(하단·비로그인 헤더 팝업과 외부 링크, 첫 화면 About, 시스템 홍보 메뉴, 저작권 줄, 홍보 메타 태그)와 시험용 주소 6개를 지웠다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `sql/WikiList.xml`(새), `mybatis-config.xml` | `WikiList.myWikis`·`search`·`tags`·`tagWikis`. 공통 열 조각(`itemColumns`: 위키·공간·작성자 닉네임·형식·조회·공감·날짜 문자열, 사용 중인 위키·공간, `SpaceManage.viewableSpace`). 검색은 `WE_WIKI_TITLE LIKE ? OR WE_WIKI_TEXT LIKE ?`, 제목에 있는 것 먼저. 태그는 `we_wiki_tag.we_wiki_revision = we_wiki.we_wiki_revision`·`we_use_yn='Y'` |
| `web/wiki/list/WikiListDao`·`WikiListService`(새) | 검색어·태그 검사(앞뒤 공백 빼고 1~100자, 아니면 400), LIKE 패턴(`\`·`%`·`_` 앞에 `\`), 최대 건수 + 1을 읽어 `truncated`(검색·태그 200, 키워드 100) |
| `web/wiki/list/LegacyRedirects`(새) | 옛 검색·태그 주소 → `/app/search?q=`·`/app/tags?tag=`(UTF-8 퍼센트 인코딩, 공백 `%20`, 빈 값은 값 없는 화면) |
| `api/WikiListApiController`(새), `api/WikiListItemVo`·`TagCountVo`(새) | `GET /api/me/wikis`, `/api/search/wikis?q=`, `/api/tags`, `/api/tags/wikis?tag=`. 회원 번호는 세션(`@LoginUser`) |
| `sql/MarkdownWiki.xml` | 템플릿 목록에 `createdAt` |
| `WikiController` | `GET /wiki/mywiki` → `/app/my/wikis`. `/wiki/list/{spaceIdx}` 삭제, 쓰지 않게 된 `userActionService` 필드·import 삭제 |
| `MainController` | `GET /search` → `LegacyRedirects.search(qry)` (옛 검색 화면 본문 삭제). 대시보드 태그 구름은 `WikiListService.tags`(지금 리비전, 볼 수 있는 공간, 많은 순 50개)로 만든다(검증에서 찾음: 옛 `TagService.getTagList`는 공간 권한을 보지 않음). `tagService` 필드 삭제 |
| `sql/MemberManage.xml` | `getMyWikiLogAction`(`/user/action`)에 `<bind name="viewerIdx" value="weUserIdx"/>` + `SpaceManage.viewableSpace`(검증에서 찾음: 권한을 잃은 공간의 내 글이 보였음) |
| `WEB-INF/tags/common/taglist.tag` | 대시보드 태그 구름 링크 `/space/tag/{태그}`(인코딩 없음) → `<c:url value="/app/tags"><c:param name="tag"/>` |
| `spring/security/applicationContext-web-security.xml` | 지운 `/sysinfo`·`/list`의 등급 9 규칙 삭제(검증에서 찾음: 남아 있어 비관리자에게 404 대신 403) |
| `TagController` | `/space/tag` → `/app/tags`, `/space/tag/{tagName}` → `LegacyRedirects.tag` (옛 태그 구름 화면 본문·권한 거르기 삭제) |
| `TemplateController` | `GET /template`·`/template/list`·`/template/view/{idx}` → React. 옛 저장·삭제·불러오기(`POST /template/new/save`, `POST /template/delete/{idx}`, `GET /template/call/{idx}`)는 남김(옛 편집기·F20·권한 행렬) |
| `CommonController` | `/list`, `/sysinfo`, `/upload`, `/syntax`, `/calendar` 삭제(남은 것: `/common/userinfo`, `/user/viewProfile`), 쓰지 않게 된 필드·import 삭제 |
| `SystemConst`, `config.properties` | 쓰이지 않던 원본 도메인 `SERVER_DOMAIN`·`we.domain`(gliderwiki.org) 삭제 |
| `CommonServiceImpl` | 옛 HTML 내보내기의 문서 제목 → TAS Wiki |
| `db/migration/V6__remove_promo_menus.sql`(새) | 시스템 메뉴(종류 `S`) 중 홍보 메뉴 7개를 종류·이름으로 삭제 |
| JSP 삭제 10개 | `wiki/mywiki.jsp`, `wiki/list.jsp`, `searchWiki.jsp`, `tag/Tag.jsp`, `wiki/template/list.jsp`·`view.jsp`·`tempform.jsp`, `list.jsp`, `sysinfo.jsp`, `temp/syntax.jsp` |

## B. 원본 홍보 자료 (JSP·정적 파일, R-049)
| 파일 | 내용 |
|---|---|
| `common/include/default_footer.jsp` | GLiDER Wiki 소개·사용메뉴얼(외부)·라이센스 정책·기술지원 및 교육 링크, 저작권 줄, 팝업 플러그인 스크립트·함수 삭제("홈으로"와 jQuery는 남김) |
| `common/include/default_header.jsp` | 로고 TAS Wiki, 팝업 플러그인 스크립트와 `#aboutWiki`·`#licensePolicy`·`#support` 이벤트 삭제 |
| `common/include/guest_header.jsp`·`guest_footer.jsp` | 로고 TAS Wiki, 홍보 메뉴 3개 삭제(로그인 사용자의 "둘러보기"만), 저작권 줄 삭제 |
| `index.jsp`(로그인 화면) | About GLiDER Wiki 상자의 문단 5개(외부 링크) → 제목 "TAS Wiki"만, 팝업 플러그인·함수 삭제 |
| `admin/include/adminFooter.jsp`·`adminHeader.jsp`, `admin/adminLogin.jsp` | 주석 처리된 홍보 메뉴·저작권 줄 삭제, 제목·로고 TAS Wiki(관리자) |
| `decorators/default.jsp`, `main/dashboard.jsp` | 원본 홍보 메타 태그(Subject·Title·Author·Publisher·Distribution·Copyright·robots·og:site_name·og:image(gliderwiki.org)) 삭제, 제목 TAS Wiki |
| `decorators/guest.jsp`, `error/*.jsp`(4), `wiki/fullscreen.jsp`, `user/login/Login.jsp`, `revision/diffList.jsp`, `wiki/show.jsp`(인쇄 제목) | 원본 이름 → TAS Wiki |
| `resource/libs/plugin/jquery-about-glider.js`·`jquery-glider-license.js`·`jquery-glider-support.js` | 삭제 |

남긴 것: 소스 파일의 라이선스 헤더·`LICENSE`, 태그 라이브러리 URI(`http://www.gliderwiki.org/gftags`, 서버 안에서만 쓰는 이름), JS 객체 `GliderWiki`·자원 경로 `/resource/glider/`, 클래스·DB 이름(R-032).

## C. 화면 (`frontend/src`)
| 파일 | 내용 |
|---|---|
| `api/lists.ts`(새) | `useMyWikis`·`useSearch`(빈 검색어는 부르지 않음)·`useTags`·`useTagWikis`, 공간별 묶기 `groupBySpace` |
| `api/wiki.ts` | `TemplateSummary.createdAt`, `TemplateDetail`, `useTemplate` |
| `components/WikiGroups.tsx`(새) | 공간별 위키 목록(공간 제목은 JSP 공간 메인 링크, 위키는 화면 안 `/wikis/{idx}`, 옛 형식 배지). 모두 글자로 출력 |
| `pages/MyWikisPage.tsx`(새) | `/my/wikis` |
| `pages/SearchPage.tsx`(새) | `/search?q=`: 검색 폼(주소의 검색어가 바뀌면 입력 칸도), 결과 수·더 있음 안내 |
| `pages/TagsPage.tsx`(새) | `/tags`, `/tags?tag=`: 키워드 배지(문서 수), 고른 키워드의 위키 |
| `pages/TemplatesPage.tsx`(새) | `/templates` 목록(지울 수 있는 것만 삭제 버튼, 확인 창, 목록만 다시 읽음), `/templates/:idx` 보기(본문은 `POST /api/markdown/render`의 html을 `MarkdownView`로) |
| `pages/TemplateNewPage.tsx`(새, 지연 로딩) | `/templates/new`: 이름 + CodeMirror 편집기 + 미리보기, 저장 → 보기, 떠날 때 경고 |
| `layout/AppLayout.tsx` | 메뉴(대시보드·내 위키·키워드·템플릿·내 즐겨찾기·관리자), 헤더 검색창 |
| `App.tsx` | 라우트 6개 |
| `pages/ListPages.test.tsx`(새) | 7건: 내 위키 묶기·글자 출력·링크, 검색(주소·헤더 검색창·더 있음), 빈 검색어, 키워드(특수 문자 인코딩), 템플릿 삭제(CSRF 헤더), 템플릿 보기(서버 html), 새 템플릿 저장 |

## D. 테스트·도구
| 파일 | 내용 |
|---|---|
| `src/test/.../web/wiki/list/WikiListServiceTest`(새) | 4건: 검색어 1~100자, LIKE 이스케이프, 결과 자르기, 옛 주소 인코딩(중괄호·`+`·`/`·한글·공백) |
| `99_toolchain/wikilist/api.sh`·`README.md`(새) | F21: 옛 주소 이동, 지운 주소 404, 새 API 401·검색·내 위키·키워드·템플릿 작성일, 홍보 문구·플러그인·DB 홍보 메뉴 없음 |
| `99_toolchain/permission/lists.sh`·`all.sh`·`read.sh` | 목록 실측을 새 API로, 비공개 공간의 마크다운 위키·태그를 만들고 작성자를 stranger로(권한을 잃은 내 글), 지운 `/wiki/list/2` 행 삭제 |
| `99_toolchain/browser/csrf-check.js` | `lists` 단계 추가, `main`의 옛 템플릿 화면 시나리오 삭제, 옛 문서 번호는 `/api/me/wikis`로 찾음 |
| `99_toolchain/markdown/api.sh` | 옛 템플릿 목록 화면 확인 → 이동 확인 |
| `99_toolchain/converter/check.sh` | Flyway 확인을 "최신 버전 = 5"에서 "V5 행 적용"으로(V6 추가로 실패) |

## E. 문서
- `01_planning`: 요구사항 대장(R-049 등록, R-019·R-045 진행 내용), `runtime-architecture.md`(React 화면 표, 목록 API, 지운 주소·홍보 자료, 구축 때 변환 필수), `api-conventions.md`(새 API 4개, 템플릿 작성일), `schema-management.md`(V6)
- `02_plan`: 로드맵(9단계 진행 현황, 7장 결정), `regression_verification.md`(F21, F6에서 `/upload` 제외)
- `converter/README.md`(구축 때 변환 필수), `99_toolchain/browser`·`permission` README

## 회귀 범위
계획과 같다(B1·B2·B3·B4, S1~S4, F1·F2·F5·F6·F11·F12·F15·F16·F18·F19·F20, 새 F21).
