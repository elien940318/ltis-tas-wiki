# 35. 공간 보기 화면 React 전환 (9단계 9-2, 1/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `34-wiki-list-screens`, `29-react-foundation`, `23-space-permission` |
| 계획 | `02_plan/02_screen/35-space-view-screens.md` |
| 검증 | `04_verify/02_screen/35-space-view-screens.md` |
| 이후 변경 | `36-space-manage-screens`(그룹 공개 공간도 회원 권한 행 인정(`SpaceView.granted`·`members`), 메인의 공간 설정·가입 관리·목록의 만들기 버튼을 React로, 브라우저 `spaces` 단계의 시험 공간을 새 만들기 API로), `38-space-board-screens`(메인의 게시판 버튼을 React 게시판으로), `56-list-paging`(공간 목록을 화면에서 20건씩 나눔, 위키 트리 API에 `size`(10·20·50·100)와 개수 선택), `57-page-size-global`(위키 트리 처음 값 20, 모든 목록이 마지막으로 고른 개수 하나를 씀), `80-wiki-tree-collapse`(위키 트리의 하위 문서를 처음에 접고 단추로 한 단계씩 펼침) |
| 날짜 | 2026-11-25 |

## 결과 요약
공간 목록(전체·가입한·개설한)·공간 메인·공간 정보를 React로 옮기고 옛 주소 5개를 새 화면으로 이동시켰다. 공간 메인은 위키를 글타래로 묶은 트리를 맨 위 문서 10개 단위로 보여 준다(사용자 결정). 볼 권한이 없는 공간을 열면 403 안내와 가입 신청 버튼이 나온다(옛 화면은 볼 수 있는 사람에게만 신청 버튼이 있었다). 옛 메인·목록·정보 JSP와 그 화면만 쓰던 서비스·쿼리·화면 JS를 지웠다. 공간 설정·가입 관리·초대(36), 게시판(37)은 JSP 그대로이고 React 메인의 버튼이 연다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `sql/SpaceView.xml`(새), `mybatis-config.xml` | `SpaceView.spaces`(범위 `all`·`owned`·`joined`, `SpaceManage.viewableSpace`, 위키 수는 사용 중인 위키만, 즐겨찾기 여부), `space`(공간 하나, 로고는 이미지 행이 없어도 되게 하위 쿼리), `members`(공개 범위에 맞는 그룹·회원 이름), `joinState`(권한 행 여부 `granted` 조각 + 가장 최근 가입 신청·초대 기록), `wikiTreeRows`(사용 중인 위키의 글타래 번호·순서·깊이·댓글 수) |
| `web/space/view/WikiTree`(새) | 글타래(`we_wiki_parent_idx` = 맨 위 문서 번호)별로 순서(`we_wiki_order_idx`)대로 놓고 앞의 더 얕은 문서 아래에 붙인다(스택). 맨 위 문서가 지워진 글타래는 가장 얕은 문서들이 맨 위. 맨 위 묶음은 묶음 안 최근 변경 순(같으면 번호 큰 것부터), 10개 단위 페이지(넘친 페이지는 빈 목록) |
| `web/space/view/SpaceViewDao`·`SpaceViewService`(새) | 범위 값 검사(비면 `all`, 다른 값 400), 공간 정보(설명은 원문, 로고 주소 `/resource/real…` 또는 null), 가입 상태 `JoinInfo`(관리자·등급 9·권한 행 → `MEMBER`, 신청·초대 대기 → `REQUESTED`·`INVITED`, 끝난 기록 → `ENDED`, 없음 → `NONE`. 신청은 `NONE`이고 전체 공개가 아닐 때만), 가입 신청 저장(`WeSpaceJoin` REQUEST/REQUEST, 신청자 기록) |
| `api/SpaceApiController`(새), `api/SpaceListItemVo`·`WikiTreeNodeVo`(새) | `GET /api/spaces?scope=`, `GET /api/spaces/{idx}`(`requireView`, `canEdit`·`canManage`·`joinStatus`·`canRequestJoin`), `GET /api/spaces/{idx}/wiki-tree?page=`(`requireView`), `POST /api/spaces/{idx}/favorite`(`requireView`), `POST /api/spaces/{idx}/join-requests`(조회 권한 없이). 회원 번호는 세션. 트리 VO의 글타래 값은 `@JsonIgnore` |
| `SpaceController` | `GET /space`·`/space/entryList`·`/space/openList`·`/space/main/{idx}`·`/space/{idx}` → `/app/spaces…`로 이동. `/space/joinRequest` 삭제, 쓰지 않게 된 필드(`wikiService`·`boardService`)·import 삭제 |
| `SpaceService`·`SpaceDao`·`SpaceManage.xml` | 옛 목록(`getAllSpaceList`·`getAllSpaceListByAdmin`·`getMySpaceList`·`getMyEntryList`), 옛 메인의 최근 업데이트(공간 몫 `getUpdatedList`)·최근 업로드(`getRecentFile`), 옛 가입 신청(`joinRequest`·`checkDuplicateJoinUser`) 삭제. 대시보드가 쓰는 `MainManage.getUpdatedList`는 남김 |
| `WikiService`·`WikiServiceImpl`·`WikiDao`·`WikiDaoImpl`·`WikiManage.xml` | 옛 공간 메인 트리 `getWikiList` 삭제 |
| `BoardService`·`BoardDao` | 옛 메인의 최근 게시글 `getRecentList` 삭제(쿼리 `BoardManage.getList`는 게시판 목록이 씀) |
| `WEB-INF/views/space/list.jsp`·`main.jsp`·`show.jsp` | 삭제. 태그 `spacelist.tag`·`updatedlist.tag`는 대시보드가 써서 남김 |
| `resource/glider/space/spaceService.js` | 옛 메인·정보·목록의 `GliderWiki.Space.Show`·`List`와 최근 업데이트 함수 삭제(공간 만들기·수정의 `Write`와 권한 목록 콜백은 36까지 남김) |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/spaces.ts`(새) | 타입, `useSpaces`·`useSpace`·`useWikiTree`(페이지를 넘기는 동안 앞 페이지 유지)·`useToggleSpaceFavorite`(목록·정보·내 즐겨찾기 다시 읽기)·`useJoinRequest`(정보를 읽은 화면에서만 다시 읽음: 403 화면에서 다시 읽으면 데이터 없는 쿼리가 '불러오는 중'으로 돌아가 안내가 사라진다, 검증에서 찾음) |
| `src/pages/SpacesPage.tsx`(새) | 탭(전체·가입한·개설한, `?scope=`), 표(이름·공개 범위 배지·관리자·위키 수·만든 날·즐겨찾기 별), "공간 만들기"(JSP `/space/form`) |
| `src/pages/SpaceMainPage.tsx`(새) | 로고(없거나 못 읽으면 기본 그림)·이름·설명(글자로, 줄바꿈 유지)·즐겨찾기, 동작 버튼(새 위키 `canEdit`, 공간 정보, 게시판 JSP, 공간 설정·가입 관리 `canManage` JSP, 가입 신청·대기 표시), 위키 트리(중첩 목록, 댓글 수·옛 형식 배지, Mantine `Pagination`), 403이면 볼 권한 없음 안내와 가입 신청 |
| `src/pages/SpaceInfoPage.tsx`(새) | 관리자, 대시보드 공개, 볼 수 있는·고칠 수 있는 사람(전체 또는 그룹·회원 배지) |
| `src/App.tsx`, `src/layout/AppLayout.tsx` | 라우트 3개, 메뉴 "공간" |
| `src/components/WikiGroups.tsx`, `src/pages/FavoritesPage.tsx`, `WikiViewPage.tsx`, `WikiEditPage.tsx` | 공간 링크·이동을 새 주소로(화면 안 이동, 즐겨찾기·삭제 뒤 이동은 `/app/spaces/{idx}`) |
| `src/pages/SpacePages.test.tsx`(새), `FavoritesPage.test.tsx`·`ListPages.test.tsx` | 화면 테스트 8개(목록 탭·즐겨찾기, 메인 트리·페이지·권한별 버튼·가입 신청 실패 알림·대기 표시, 403 가입 신청과 정보를 다시 읽지 않음, 정보), 공간 링크 기대값 변경 |

## C. 단위 테스트 (`src/test`)
- `web/space/view/WikiTreeTest`(6): 글타래 순서·깊이로 묶기, 글타래별 묶음과 최근 변경 순, 맨 위 문서가 지워진 글타래, 글타래 번호가 없을 때, 10개 단위 페이지(하위 문서는 세지 않음, 넘친 페이지 빈 목록, 0 이하 → 1페이지), 빈 공간
- `web/space/view/SpaceViewServiceTest`(8): 범위 값, 로고 주소, 가입 상태 판단(신청 가능, 전체 공개, 구성원, 대기·초대·끝난 기록), 권한 값 읽기, 옛 주소 5개 이동

## D. 도구·문서
- `99_toolchain/permission`: `read.sh` 공간 메인·정보 행 → `/api/spaces/2`·`/api/spaces/2/wiki-tree`·옛 메인 이동(302), `write.sh` 35 절(공간 즐겨찾기 403·200, 가입 신청 409 4가지·404·볼 권한 없이 200·두 번째 409와 DB 확인, setup의 신청 행을 잠시 옮겨 놓고 되돌림), `lists.sh` 옛 공간 목록 3개 → `/api/spaces?scope=…`와 공간 정보·트리 API
- `99_toolchain/browser`: 새 단계 `spaces`(관리자가 옛 공간 만들기 POST로 비공개 공간, API로 공간 1에 맨 위 11개 + 하위 1개(1초 넘게 뒤) → 관리자 메인의 관리 버튼, 회원: `/space` → 목록 탭, 즐겨찾기 별 추가·해제, 트리 10개·2페이지, 트리 → 보기 → 공간 링크, `/space/1` → 정보, 옛 목록 주소 → 탭, 볼 수 없는 공간 403 → 가입 신청)
- `01_planning`: `runtime-architecture.md`(React 화면 3행, 공간 보기 구성·글타래 저장 방식), `api-conventions.md`(API 5개), 요구사항 대장(9-2 결정, 35)

## 메모
- 위키의 상하위 저장은 직계 부모가 아니라 옛 게시판 답글 방식(글타래 번호·순서·깊이)이다. 처음에 직계 부모로 보고 짠 트리를 실제 저장 코드(`MarkdownWikiService.placeChild`, `setSelfParent`)를 확인하고 글타래 방식으로 다시 짰다.
- 옛 공간 만들기(`POST /space/create`)는 구성원 목록(`we_view_data`·`we_edit_data`)을 비워 보내면 NPE(`Splitter.split(null)`)가 난다. 화면 폼은 늘 값을 보내서 드러나지 않았다. 36에서 공간 만들기를 옮길 때 정리한다.
- 가입을 승인하면 회원 권한 행(`we_space_user`, 조회)을 넣는데, 공개 범위가 그룹(`GROUP`)인 공간에서는 회원 행을 보지 않아 승인해도 볼 수 없다(옛 동작). 36에서 가입 관리를 옮길 때 정한다.
