# 기능 지도 (어느 기능을 고치려면 어느 파일을 보는가)

최종 갱신: 2026-12-24 (R-096 메뉴별 위키 트리 `02_plan/02_screen/96-semu-menu-tree.md`. R-092 매퍼 XML 위치 `02_plan/03_architecture/92-layering-packages.md`. R-091 서비스 계층을 SVC·BIZ로 `02_plan/03_architecture/90-layering-service-svc-biz.md`: 서비스 칸. 데이터 계층을 매퍼로 `02_plan/03_architecture/89-layering-data-mappers.md`: DAO·매퍼 칸. 표준 계층 구조 시범 `88-layering-foundation.md`: 대시보드. R-090 마크다운 활용 안내 `02_plan/02_screen/87-markdown-guide.md`. R-077 위키 잠금 삭제 `02_plan/01_feature/76-remove-wiki-lock.md`. R-076 `02_plan/02_screen/75-dev-login-accounts.md`, 처음 R-072 `02_plan/03_architecture/71-code-map.md`)

- 기능마다 화면부터 DB까지 거쳐 가는 파일을 적는다. 클래스 하나하나의 설명과 상태(`옛 구조`·`지울 후보`)는 자동 생성 목록 `code-index.md`를 본다.
- 표기
  - 화면은 `frontend/src` 아래 경로, API는 주소(`/api/...`)와 컨트롤러, 서비스는 클래스 이름, 매퍼는 `@Mapper` 인터페이스 이름이다(SQL은 resources의 인터페이스와 같은 경로·같은 이름 XML, 92. 89~91에는 `sql/<이름>.xml`). 테이블 이름 `WeXxxDEM`은 그 테이블의 등록·수정·삭제, 업무 이름 `XxxDQM`은 조회다. 자체 ORM(`EntityService`)으로 쓰는 테이블은 "자체 ORM"으로 적는다.
  - 서비스 칸은 표준 계층(R-091, 규칙은 `application-layering.md`)으로 적는다: 컨트롤러가 부르는 `XxxSVC` → 업무 로직 `XxxBIZ`(트랜잭션을 여는 구현 `XxxSVCImpl`은 같은 패키지에 있다). `→` 뒤의 BIZ는 앞 BIZ가 부르는 것이다. 이름이 `…Service`인 것은 공통 서비스다(90).
  - 권한의 "조회·수정·관리"는 공간 권한(`SpacePermissionService`), 숫자는 회원 등급(1·3·8·9, `runtime-architecture.md` "회원 등급")이다.
- 기능을 더하거나 경로를 바꾸면 이 표를 같이 고친다. 이 문서는 "지금 상태"다.

## 계정·회원

| 기능 | 화면 | API | 서비스 | 매퍼(DEM·DQM) | 테이블 | 권한 |
|---|---|---|---|---|---|---|
| 로그인·로그아웃·자동 로그인 | `pages/GuestPages.tsx`(LoginPage), `layout/AppLayout.tsx`(로그아웃) | 폼 `POST /user/login`, `POST /logout`(Spring Security, `applicationContext-web-security.xml`) | `MetanetAuthenticationProvider`, `UserIdPasswordAuthenticationService`, `MetanetUserDetailService`(→ `LoginSVC` → `LoginBIZ`), `PasswordService`, `RememberMeKey`, 성공·실패·로그아웃 처리기 | `LoginDQM`, `WeUserDEM` | `WE_USER`, `WE_PROFILE` | 비로그인 |
| 가입·아이디 찾기·로그인 화면 통계 | `pages/GuestPages.tsx`(JoinPage), `api/account.ts` | `/api/account/join`·`find-id`·`home`(`AccountApiController`) | `AccountSVC` → `AccountBIZ`, `DevLoginAccounts`(개발용 시험 계정 목록, R-076), `PasswordService`, `MainBIZ`(통계), `VisitCounter` | `AccountDQM`, 자체 ORM(가입, `LoginService.registUser`) | `WE_USER`, `WE_PROFILE` | 비로그인 |
| 비밀번호 변경·초기화 뒤 변경 강제 | `pages/MyInfoPages.tsx`(MyPasswordPage) | `/api/me/password`(`MyInfoApiController`) | `MyInfoSVC` → `MyInfoBIZ`, `LoginBIZ`, `PasswordService`, `PasswordChangeRequiredInterceptor` | `LoginDQM`, `WeUserDEM`(`updatePassword`) | `WE_USER` | 본인 |
| 내 정보(프로필·사진·탈퇴·공간 가입·인맥) | `pages/MyInfoPages.tsx`, `api/myinfo.ts` | `/api/me/profile`·`photo`·`away`·`space-joins`·`friends`(`MyInfoApiController`) | `MyInfoSVC` → `MyInfoBIZ`, `UserProfileBIZ`(탈퇴), `FileUploader`, `UploadedImage` | `MyInfoDQM`, `WeUserDEM`·`WeProfileDEM`·`WeAddFriendDEM` | `WE_PROFILE`, `WE_USER`, `WE_ADD_FRIEND`, `WE_SPACE_JOIN` | 본인 |
| 내 그룹(그룹 관리자의 그룹 회원 관리, 82) | `pages/MyInfoPages.tsx`(`MyGroupsPage`), `api/myinfo.ts` | `/api/me/groups/**`(`MyGroupApiController`) | `MyGroupSVC` → `MyGroupBIZ` → `AdminMemberBIZ`(그룹 회원 목록·넣기·빼기) | `AdminMemberDQM`(`ownedGroups`), `WeGroupUserDEM` | `WE_GROUP_INFO`, `WE_GROUP_USER` | 그 그룹의 그룹 관리자, 등급 3 이상 |
| 인맥 추가·삭제 | `components/UserNameMenu.tsx`, `pages/MyInfoPages.tsx` | `/api/friends`(`UserApiController`) | `MyInfoSVC` → `MyInfoBIZ`, `CommonSVC` → `CommonBIZ` | `MyInfoDQM`, `WeAddFriendDEM` | `WE_ADD_FRIEND` | 본인 |
| 헤더(내 정보 요약·메뉴) | `layout/AppLayout.tsx`, `api/me.ts`, `api/menus.ts` | `/api/me`(`MeApiController`), `/api/menus`(`MenuApiController`) | `MenuManageSVC` → `MenuManageBIZ` | `AdminSystemDQM` | `WE_MENU` | 로그인(메뉴는 접근 레벨 ≤ 등급) |
| 다크 모드 | `App.tsx`, `theme.ts`, `layout/AppLayout.tsx`, `layout/app.css`, `markdown/markdown.css` | — | — | — | — (브라우저 `localStorage`) | 로그인 화면은 밝게 고정 |
| 마크다운 활용 안내(87) | `layout/AppLayout.tsx`(아랫줄 "마크다운 활용"), `components/MarkdownGuide.tsx`(오른쪽 안내 창, 모달 아님) | — | — | — | — (내용은 화면 코드에 고정) | 로그인 |

## 대시보드·즐겨찾기·목록

| 기능 | 화면 | API | 서비스 | 매퍼(DEM·DQM) | 테이블 | 권한 |
|---|---|---|---|---|---|---|
| 대시보드 | `pages/DashboardPage.tsx`, `api/dashboard.ts` | `/api/dashboard`·`/{section}`(`DashboardApiController`) | `DashboardSVC` → `DashboardBIZ` | `DashboardDQM` | `WE_WIKI`, `WE_SPACE`, `WE_BBS`, `WE_FAVORITE`, `WE_PROFILE`, `WE_WIKI_AGREE` | 로그인(볼 수 있는 공간만, `viewableSpace`) |
| 메뉴별 위키 트리(대시보드 상자) | `components/SemuMenuTree.tsx`, `api/semuMenus.ts` | `GET /api/semu-menus`·`PUT /api/semu-menus/{menuId}/wiki`(`SemuMenuApiController`) | `SemuMenuSVC` → `SemuMenuBIZ` | `SemuMenuDQM`, `WeSemuMenuDEM`, `WeSemuMenuWikiDEM` | `WE_SEMU_MENU`, `WE_SEMU_MENU_WIKI`, `WE_WIKI`, `WE_SPACE` | 로그인(누구나 연결 저장, 연결 위키는 볼 수 있는 것만 보이고 저장도 조회 권한 필요) |
| 즐겨찾기 목록 | `pages/FavoritesPage.tsx`, `api/me.ts` | `/api/me/favorites`(`MeApiController`) | `UserFavorSVC` → `UserFavorBIZ` | `UserFavorDQM` | `WE_FAVORITE` | 본인(볼 수 있는 공간만) |
| 즐겨찾기 추가·삭제 | `pages/WikiViewPage.tsx`, `pages/SpaceMainPage.tsx`, 목록의 별 | `/api/wikis/{idx}/favorite`(`WikiPageApiController`), `/api/spaces/{idx}/favorite`(`SpaceApiController`), `DELETE /api/favorites/{type}/{idx}`(`UserApiController`) | `WikiSVC` → `WikiBIZ`, `CommonSVC` → `CommonBIZ` | `WeFavoriteDEM` | `WE_FAVORITE` | 조회 |
| 내 위키·검색·키워드 | `pages/MyWikisPage.tsx`, `SearchPage.tsx`, `TagsPage.tsx`, `components/WikiGroups.tsx`, `api/lists.ts` | `/api/me/wikis`, `/api/search/wikis`, `/api/tags`, `/api/tags/wikis`(`WikiListApiController`) | `WikiListSVC` → `WikiListBIZ` | `WikiListDQM` | `WE_WIKI`, `WE_WIKI_TAG`, `WE_SPACE` | 로그인(볼 수 있는 공간만) |

## 공간

| 기능 | 화면 | API | 서비스 | 매퍼(DEM·DQM) | 테이블 | 권한 |
|---|---|---|---|---|---|---|
| **공간 권한 판정(공통)** | (공간 화면 모두) | (공간에 딸린 API 모두) | `SpacePermissionService`(`requireView`·`requireEdit`·`requireManage`, `spaceOfWiki` 등) | `SpaceDQM`(`checkGroupIntoMe`·`checkUserIntoMe`), `SpaceViewDQM`(`granted`), 목록 조각 `CommonSQL.viewableSpace`(`web/common/biz/dao/CommonSQL.xml`) | `WE_SPACE`, `WE_SPACE_GROUP`, `WE_SPACE_USER`, `WE_GROUP_INFO`, `WE_GROUP_USER` | 관리: 9·개설자 / 수정·조회: 공개 범위와 권한 행(사용 중 그룹·그룹 회원만, R-068) |
| 공간 목록·메인(위키 트리)·정보 | `pages/SpacesPage.tsx`, `SpaceMainPage.tsx`, `SpaceInfoPage.tsx`, `api/spaces.ts` | `/api/spaces`, `/api/spaces/{idx}`, `/wiki-tree`(`SpaceApiController`) | `SpaceViewSVC` → `SpaceViewBIZ`, `WikiTree` | `SpaceViewDQM` | `WE_SPACE`, `WE_SPACE_GROUP`, `WE_SPACE_USER`, `WE_SPACE_IMAGE`, `WE_WIKI` | 조회 |
| 공간 만들기·설정·로고 | `pages/SpaceFormPage.tsx`, `api/spaceSettings.ts`, `components/UserPicker.tsx` | `POST /api/spaces`, `/api/spaces/{idx}/settings`·`logo`, `/api/space-members/*`(`SpaceSettingsApiController`) | `SpaceSettingsSVC` → `SpaceSettingsBIZ`, `UploadedImage` | `SpaceSettingsDQM`, `WeSpaceDEM`·`WeSpaceGroupDEM`·`WeSpaceUserDEM`·`WeSpaceImageDEM` | `WE_SPACE`, `WE_SPACE_GROUP`, `WE_SPACE_USER`, `WE_SPACE_IMAGE` | 만들기 3 이상, 설정 관리 |
| 가입 신청·초대·승인 | `pages/SpaceMainPage.tsx`(신청), `SpaceMembersPage.tsx`(관리), `MyInfoPages.tsx`(내 가입) | `/api/spaces/{idx}/join-requests`(`SpaceApiController`), `/api/spaces/{idx}/joins`(`SpaceSettingsApiController`), `/api/space-joins/{idx}`(`UserApiController`) | `SpaceViewSVC` → `SpaceViewBIZ`, `SpaceSettingsSVC` → `SpaceSettingsBIZ`, `UserActionSVC` → `UserActionBIZ` | `SpaceSettingsDQM`, `SpaceViewDQM`, `WeSpaceJoinDEM`, 자체 ORM(신청·수락) | `WE_SPACE_JOIN`, `WE_SPACE_USER` | 신청·수락 본인, 승인·초대 관리 |
| 공간 게시판(글·댓글) | `pages/BoardPages.tsx`, `api/board.ts`, `components/CommentThread.tsx` | `/api/spaces/{idx}/posts/**`(`SpaceBoardApiController`) | `SpaceBoardSVC` → `SpaceBoardBIZ`, `PostForm` | `SpaceBoardDQM`, `WeBbsDEM`·`WeBbsCommentDEM` | `WE_BBS`, `WE_BBS_COMMENT` | 읽기·쓰기 조회, 고치기·지우기 작성자·개설자·9 |

## 위키

| 기능 | 화면 | API | 서비스 | 매퍼(DEM·DQM) | 테이블 | 권한 |
|---|---|---|---|---|---|---|
| 위키 보기(렌더링·코드 강조·다이어그램·크게 보기) | `pages/WikiViewPage.tsx`, `markdown/MarkdownView.tsx`·`highlight.ts`·`mermaid.ts`·`DiagramZoom.tsx`, `api/wiki.ts` | `GET /api/wikis/{idx}`(`MarkdownWikiApiController`), `/views`(`WikiPageApiController`) | `MarkdownWikiSVC` → `MarkdownWikiBIZ`, `MarkdownRenderer`·`MarkdownHtmlPolicy`(새니타이저) | `MarkdownWikiDQM` | `WE_WIKI`, `WE_WIKI_TAG`, `WE_PROFILE` | 조회 |
| 위키 작성·수정(편집기·미리보기·임시 저장·표 붙여 넣기) | `pages/WikiEditPage.tsx`, `markdown/MarkdownEditor.tsx`·`markdownCommands.ts`·`tablePaste.ts`·`wikiDraft.ts`·`previewFollow.ts` | `POST /api/spaces/{idx}/wikis`, `PUT /api/wikis/{idx}`, `POST /api/markdown/render`(`MarkdownWikiApiController`) | `MarkdownWikiSVC` → `MarkdownWikiBIZ`, `WikiDraft`, `MarkdownRenderer` | `MarkdownWikiDQM`, `WeWikiDEM`, `WeWikiBakDEM`(리비전 백업), `WeWikiTagDEM`·`WeWikiFileDEM`·`WeWikiLinkDEM`·`WeWikiNoteDEM`·`WeWikiSummaryDEM`·`WeWikiLogDEM`(파생 데이터) | `WE_WIKI`, `WE_WIKI_BAK`, `WE_WIKI_TAG`, `WE_WIKI_FILE`, `WE_WIKI_LINK`·`NOTE`·`SUMMARY` | 수정 |
| 하위 글 | `pages/WikiViewPage.tsx`(하위 글 쓰기) → 작성 화면 | `POST /api/spaces/{idx}/wikis`(`parentIdx`) | `MarkdownWikiSVC` → `MarkdownWikiBIZ` | `MarkdownWikiDQM`(글타래 잠금·순서), `WeWikiDEM` | `WE_WIKI`(글타래 `WE_WIKI_PARENT_IDX`·순서·깊이) | 수정 |
| 리비전 기록·비교·되돌리기 | `pages/WikiRevisionsPage.tsx`, `markdown/lineDiff.ts` | `/api/wikis/{idx}/revisions`·`/{rev}`·`/restore` | `MarkdownWikiSVC` → `MarkdownWikiBIZ` | `MarkdownWikiDQM`, `WeWikiDEM`·`WeWikiBakDEM` | `WE_WIKI_BAK`, `WE_WIKI` | 보기 조회, 되돌리기 수정 |
| 첨부(올리기·내려받기·지우기) | `pages/WikiEditPage.tsx`(끌어 놓기·붙여 넣기), `pages/WikiViewPage.tsx`(첨부 목록) | `/api/uploads`, `/api/files/{저장 이름}`, `/api/wikis/{idx}/files`(`WikiFileApiController`) | `MarkdownFileSVC` → `MarkdownFileBIZ`, `FileUploader` | `MarkdownWikiDQM`, `WeFileDEM`·`WeWikiFileDEM` | `WE_FILE`(저장 전), `WE_WIKI_FILE` | 저장 전 올린 사람, 저장 뒤 조회, 지우기 수정 |
| 댓글 | `components/CommentThread.tsx`, `api/comments.ts` | `/api/wikis/{idx}/comments/**`(`WikiPageApiController`) | `WikiCommentSVC` → `WikiCommentBIZ` | `MarkdownWikiDQM`, 자체 ORM(쓰기·고치기) | `WE_WIKI_COMMENT` | 쓰기 조회, 고치기·지우기 작성자·개설자·9 |
| 공감·신고 | `pages/WikiViewPage.tsx` | `/api/wikis/{idx}/agree`·`report`(`WikiApiController`) | `WikiFunctionSVC` → `WikiFunctionBIZ` | `WeWikiAgreeDEM`, `WeProfileDEM`(포인트) | `WE_WIKI_AGREE`, `WE_WIKI`, `WE_PROFILE` | 조회 (잠금은 R-077에서 지움) |
| 삭제 | `pages/WikiViewPage.tsx` | `DELETE /api/wikis/{idx}`(`WikiApiController`) | `WikiDeleteSVC` → `WikiDeleteBIZ`, `AdminWikiBIZ` | `WikiDeleteDQM`, `WeWikiDEM` | `WE_WIKI`(`WE_USE_YN='N'`, 보호 9, `WE_DEL_USER`·`WE_DEL_DATE`) | 수정 + (처음 쓴 사람 또는 3·8·9) |
| 이동 | `components/WikiMoveDialog.tsx` | `/api/wikis/{idx}/move/**`(`WikiMoveApiController`) | `WikiMoveSVC` → `WikiMoveBIZ` | `WikiMoveDQM`, `WeWikiDEM`·`WeFavoriteDEM`·`WeAlarmInfoDEM` | `WE_WIKI`, `WE_FAVORITE`, `WE_ALARM_INFO` | 양쪽 공간 수정 + (처음 쓴 사람, 9, 관리하는 그룹 공간의 3·8) |
| HTML 저장·인쇄(PDF) | `pages/WikiViewPage.tsx`, `markdown/exportHtml.ts` | (서버 없음. 그림만 `/api/files`) | — | — | — | 조회 |
| 템플릿 | `pages/TemplatesPage.tsx`, `TemplateNewPage.tsx`(새 템플릿·수정 81), 작성 화면의 템플릿 불러오기 | `/api/markdown/templates/**`(`MarkdownTemplateApiController`) | `MarkdownTemplateSVC` → `MarkdownTemplateBIZ` | `MarkdownWikiDQM`, `WeTemplateDEM` | `WE_TEMPLATE` | 로그인, 고치기·지우기 작성자·9 |

## 관리자 (`/app/admin/**`·`/api/admin/**`, 등급 9)

| 기능 | 화면 | API | 서비스 | 매퍼(DEM·DQM) | 테이블 |
|---|---|---|---|---|---|
| 첫 화면·공간·위키·키워드·게시판 | `pages/AdminPages.tsx`, `api/admin.ts` | `/api/admin/overview`·`spaces`·`wikis`·`keywords`·`posts`(`AdminContentApiController`) | `AdminContentSVC` → `AdminContentBIZ`(+ `AdminSpaceBIZ`·`AdminKeywordBIZ`·`AdminWikiBIZ`·`MainBIZ`) | `AdminContentDQM`, `WeSpaceDEM`·`WeWikiDEM`·`WeWikiTagDEM` | `WE_SPACE`, `WE_WIKI`, `WE_WIKI_TAG`, `WE_BBS`, `WE_BBS_COMMENT` |
| 회원(승인·등급·비밀번호 초기화)·그룹 | `pages/AdminMemberPages.tsx`, `api/adminMembers.ts` | `/api/admin/users/**`·`groups/**`(`AdminUserApiController`) | `AdminMemberSVC` → `AdminMemberBIZ`, `PasswordService` | `AdminMemberDQM`, `WeUserDEM`·`WeProfileDEM`·`WeGroupInfoDEM`·`WeGroupUserDEM` | `WE_USER`, `WE_PROFILE`, `WE_GROUP_INFO`, `WE_GROUP_USER` |
| 헤더 메뉴·접근 제어(IP 차단) | `pages/AdminSystemPages.tsx`, `api/adminSystem.ts` | `/api/admin/menus/**`·`access/**`(`AdminSystemApiController`) | `MenuManageSVC` → `MenuManageBIZ`, `AccessControlSVC` → `AccessControlBIZ`, `RestrictIpService` → `IPRestrictFilter` | `AdminSystemDQM`, `WeMenuDEM`·`WeAccessDEM` | `WE_MENU`, `WE_ACCESS` |

## 공통·시스템

| 기능 | 파일 |
|---|---|
| 시작·Boot 설정 | `TasWikiApplication`, `TasWikiWebConfig`, `src/main/resources/application.yml`, XML 설정 `src/main/resources/spring/**` |
| 보안(경로별 권한·CSRF·로그인 필요) | `src/main/resources/spring/security/applicationContext-web-security.xml`, `web.system.security` 패키지, 화면 쪽 `api/client.ts`(CSRF 헤더, 401·`PASSWORD_CHANGE_REQUIRED` 이동) |
| 오류 화면·오류 응답 | `ErrorPageController`(`/error`), `MetanetHandlerExceptionResolver`, `MetanetAccessDeniedHandler`(403), `ApiAwareAuthenticationEntryPoint`(401), `ApiException`·`ApiResponses`, 화면 `components/QueryError.tsx`·`pages/NotFoundPage.tsx` |
| React 화면 내려 주기 | `FrontendController`(`/app/**` → `index.html`), `TasWikiWebConfig`(화면 파일 `/app/assets/**`) |
| 업로드 파일 위치 | `TasWikiPaths`(데이터 폴더 `TASWIKI_DATA_DIR`, Docker 볼륨 `app-data`), `TasWikiWebConfig`(`/resource/real/**` 등) |
| DB 스키마 | Flyway `src/main/resources/db/migration/V*.sql`, 자바 마이그레이션 `install.migration.V2__bcrypt_passwords`, 규칙 `01_planning/04_data/schema-management.md` |
| 처음 관리자·운영 설정 검사 | `InitialAdminCreator`, `ProdConfigCheck`(prod 프로필 필수 값) |
| 트랜잭션 안전망 | `TransactionLeakGuardFilter`, `TransactionUtil` |
| 옛 주소 이동(옛 메뉴·북마크용) | `admin.*Controller`, `LoginController`, `MainController`, `SpaceController`, `BoardController`, `MyInfoController`, `TagController`, `TemplateController`, `WikiController`, `LegacyRedirects` |
| 옛 문서 변환기(별도 jar) | `converter/`(앱의 `MarkdownRenderer`·`MarkdownHtmlPolicy`·`RenderedMarkdown`·`MarkdownTooLongException` 소스를 함께 컴파일) |
