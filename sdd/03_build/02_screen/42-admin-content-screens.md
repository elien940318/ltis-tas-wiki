# 42. 관리자 기반·콘텐츠 화면 React 전환 (9단계 9-4, 1/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043, R-049 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `41-login-join-screens`, `36-space-manage-screens`, `15-remove-dwr` |
| 계획 | `02_plan/02_screen/42-admin-content-screens.md` |
| 검증 | `04_verify/02_screen/42-admin-content-screens.md` |
| 날짜 | 2026-11-26 |
| 이후 변경 | `43-author-wiki-delete`(관리자 삭제가 삭제 플래그를 남김, 위키 관리의 삭제된 위키), `45-admin-member-screens`(관리자 메뉴의 회원·그룹을 React 화면으로), `46-admin-system-screens`(관리자 메뉴·접근 제어 React, 관리자 JSP·헤더 삭제), `56-list-paging`(관리자 공간·위키·게시글 목록을 화면에서 20건씩 나누고 개수 선택) |

## 결과 요약
관리자 첫 화면과 콘텐츠 관리 4개(공간·위키·키워드·게시판)를 React(`/app/admin/**`)로 옮겼다. 옛 주소 5개는 새 화면으로 이동하고, 관리자 전용 로그인 화면은 일반 로그인(`/app/login`)으로 합쳤다(사용자 결정). 관리자 콘텐츠 API는 도메인 객체 배열 대신 화면에 필요한 칸만 내는 응답으로 다시 만들었다. 회원·그룹(43)과 메뉴·접근 제어(44)는 아직 JSP다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `sql/AdminContent.xml`(새), `mybatis-config.xml` | 수(회원(탈퇴 제외)·공간·위키·태그·그룹), 공간 목록(최근 30일·이름·관리자, 200건)·이름 목록·상세, 위키 목록(최근 30일·작성자·제목·본문·공간 이름·공간·보호 코드, 200건), 키워드(쪽), 게시글 목록(공간·작성자·제목·본문)·본문, 위키 있는지, 관리자로 고를 회원 |
| `admin/content/AdminContentDao`·`AdminContentService`(새, `@Transactional`) | 조회는 새 쿼리, 변경은 옛 서비스(`updateSpaceByAdmin`·`deleteSpaceInfo`·`arrayDeleteWiki`·`updateWikiStatus`·`deleteKeyword`). 공간 수정 검사(이름 1~100자, 설명 800자, 있는 회원, 노출 Y·N), 없는 공간·위키 404, 보호 코드 허용 목록(0·1·2·3·4·6·7·8·9), 키워드 20개씩(한 개 더 읽어 `hasMore`). 옛 공간 삭제는 트랜잭션 없이 두 번 고쳤다 → 이 서비스의 트랜잭션 안에서 |
| `api/admin/AdminContentApiController` | 새 `GET /api/admin/overview`·`/api/admin/posts`·`/posts/{글}`, 다시 만든 `GET /api/admin/spaces`(목록·`scope=all`)·`/spaces/{공간}`·`/wikis`·`/keywords?page=`, 변경 API는 `{message}` 응답. 메뉴 API는 44까지 그대로 |
| `admin/AdminController`·`ContentController` | 이동만: `/admin/index` → `/app/admin`, `/admin/wikiadminlogin` → `/app/login`, `/admin/space`·`wiki`·`keyword`·`board` → `/app/admin/…`(JSP 관리자 헤더가 쓴다). `/admin/preview/{위키}`·`/admin/board/preview` 삭제 |
| 옛 서비스·DAO·쿼리 삭제 | `AdminSpaceService`의 `getSpaceListMonth`·`getSpaceSearchList`·`getSpaceDetailInfo`·`getBbsSearchList`(DAO의 `getWikiListInSpace` 포함), `AdminWikiService`의 `getWikiSearchList`·`getWikiDetailInfo`·`getWikiListMonth`, `AdminKeywordService`의 `getKeywordList`·`getMoreKeyword`와 `AdminManage.xml` 쿼리 9개 |
| 보안 | `applicationContext-web-security.xml`: `/admin/wikiadminlogin` 비로그인 허용 삭제, `/app/admin`·`/app/admin/**` 등급 9. `applicationContext-common-security.xml`: 성공·로그아웃 처리기의 이동 주소 파라미터(`spring-security-redirect`) 삭제(쓰던 관리자 로그인 화면이 없어짐) |
| JSP | `admin/include/adminHeader.jsp`: 로고 → `/app/admin`, 로그아웃은 일반 로그아웃. `common/include/jsconstants.jspf`: 보안 단계가 막은 오류 화면처럼 `loginUser`가 없으면 비로그인으로(전에는 `isGuest = ;` 스크립트 오류, 검증에서 찾음). `wiki.js` 로그아웃 주석 |
| JSP 삭제 | `admin/adminIndex.jsp`, `admin/adminLogin.jsp`, `admin/contents/spaceMgr.jsp`·`wikiMgr.jsp`·`keywordMgr.jsp`·`boardMgr.jsp` |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/admin.ts`(새) | 조회 훅(첫 화면, 공간 목록·상세·이름, 위키 목록, 키워드 더 보기 `useInfiniteQuery`, 게시글 목록·본문), 변경 뒤 관리자 조회를 다시 읽음(지운 공간의 상세는 빼고), 보호 코드 이름 |
| `src/pages/AdminPages.tsx`(새) | 관리자 레이아웃(하위 메뉴 + 아직 JSP인 회원·그룹·접근 제어 링크, 관리자가 아니면 안내만), 첫 화면(수 6개·최근 공간·위키), 공간(이름 찾기·관리 창: 이름·설명·관리자(`UserPicker`, 마지막 한 명)·노출, 공간 위키 목록, 삭제 확인), 위키(작성자·제목·내용·공간·상태 찾기, 줄마다 상태 바꾸기, 골라 관리자 삭제 확인), 키워드(더 보기·삭제 확인), 게시판(공간 고르기·찾기·본문 창(글자로)·게시판 링크) |
| `src/App.tsx`, `src/layout/AppLayout.tsx` | 라우트 `admin`(하위 5개), 헤더 "관리자" → `/app/admin` |
| `src/pages/AdminPages.test.tsx`(새) | 화면 테스트 6개: 관리자 아님, 첫 화면(이름은 글자로), 공간 찾기·저장 본문·삭제, 위키 상태 필터·상태 바꾸기·선택 삭제, 키워드 더 보기·삭제, 게시판 공간 찾기·본문 글자 |

## C. 단위 테스트 (`src/test`)
- `admin/content/AdminContentServiceTest`(5): 공간 수정 값 검사(400·404, 저장 이름 공백 제거), 조건이 없을 때 최근 30일·모르는 보호 코드 400, 위키 상태(400·404)·여러 개 삭제, 키워드 쪽 나누기·`hasMore`, 옛 관리자 주소 6개 이동

## D. 도구·문서
- `99_toolchain/browser/csrf-check.js`: 새 단계 `admin`(API로 공간·위키·글 → 일반 회원 `/app/admin`·관리자 API 403 → 첫 화면·헤더 링크 → 공간 찾기·이름 저장 → 위키 상태·삭제 → 키워드 삭제 → 게시판 본문(글자로) → 공간 삭제). main의 관리자 로그인 화면 단계를 JSP 관리자 화면 로그아웃 → 옛 관리자 로그인 주소 → 일반 로그인 → `/app/admin`으로. README
- `99_toolchain/permission/write.sh` 42 절(일반 회원 관리자 API·화면 403 10개, 관리자 API 200·400·404, 옛 주소, 응답 칸 확인)
- `01_planning`: `runtime-architecture.md`(React 화면 표, `/app/admin` 보안, 로그인 이동 파라미터), `api-conventions.md`(관리자 API 표), `regression_verification.md`(F28), 대장·로드맵, CLAUDE.md·`04_verify/10_test/README.md` 기준선, `sdd/README.md`
- 앞 작업 `이후 변경`: 15(관리자 콘텐츠 API), 41(관리자 로그인 화면·이동 파라미터)

## 메모
- 옛 위키 관리 화면의 "신고위키조회"·"삭제위키조회" 버튼은 처리기가 없었다. 상태 필터(신고 등)로 대신했고 지운 위키 목록·되살리기는 만들지 않았다
- 위키 상태 변경은 옛 서비스(자체 ORM `updateEntity`)를 그대로 쓴다(`WE_WIKI_FORMAT`은 엔티티에 없어 덮어쓰지 않는다)
