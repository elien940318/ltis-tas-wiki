# 23. 공간 권한의 서버 검사 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-043 |
| 계획 | `02_plan/09_security/23-space-permission.md` |
| 검증 | `04_verify/09_security/23-space-permission.md` |
| 이후 변경 | `24-spring-boot`(R-044 화면 오류 응답: GET 외 화면 요청의 레이아웃 없는 응답을 권한 거부·대상 없음에서 모든 예외로, 감싼 예외의 상태 코드), `27-bcrypt-account`(권한 행렬 시드 `setup.sql`에서 `WE_USER_KEY` 제거, 시드 SQL에 V2 스키마 변경), `29-react-foundation`(즐겨찾기 조회 `MemberManage.getMyFavorite*`에 `viewableSpace` 조각, 권한 행렬 `all.sh`에 권한 없는 회원의 즐겨찾기·`lists.sh`에 `/api/me/favorites`), `34-wiki-list-screens`(키워드·검색·내 위키 목록을 공간 권한 조각을 넣은 새 API로 옮김, `/user/action` 쿼리(`getMyWikiLogAction`)와 대시보드 태그 구름에도 공간 권한, 권한 행렬 `lists.sh`·`all.sh`·`read.sh`), `35-space-view-screens`(옛 공간 메인·정보·목록과 가입 신청 주소를 React와 새 API로, 권한 행렬의 그 행을 새 API로), `36-space-manage-screens`(그룹 공개 공간도 회원 권한 행 인정, 옛 공간 설정·가입 관리 주소를 새 API로, 권한 행렬의 그 행을 새 API로), `38-space-board-screens`(게시판 경로의 권한 검사를 새 API `SpaceBoardApiController`로, 옛 `BoardController`는 주소 이동만), `39-dashboard-screen`(대시보드 쿼리·`/moreitem`을 새 `Dashboard.xml`·API로, 최근 공지사항도 `viewableSpace`), `45-admin-member-screens`(`/common/download` 삭제), `47-legacy-wiki-removal`(옛 위키 화면·저장 경로의 권한 검사 대상이 없어짐, 옛 주소는 이동만), `48-jsp-sitemesh-removal`(옛 확인 주소 `/api/authority/wiki`·`/space/checkSearchSpaceInfo` 삭제, 403 화면은 `/error`), `67-inactive-group-access`(그룹 행은 사용 중인 그룹의 사용 중인 그룹 회원만 인정, R-068), `76-remove-wiki-lock`(잠금 API와 그 권한 검사 삭제, R-077) |
| 구현일 | 2026-11-23 |

## 판정 (새로 추가)
| 파일 | 내용 |
|---|---|
| `web/space/service/SpacePermissionService` | `canView`·`canEdit`·`canManage`, `requireView`·`requireEdit`·`requireManage`(실패하면 403), 대상의 공간 찾기(`spaceOfWiki`, `spaceOfBoard`, `wikiOfFile`), `requireBoardInSpace`(경로의 공간과 글의 공간이 다르면 404), `requireOwnTempFile`(임시 첨부는 올린 사람), `requireManageJoin`(가입 신청 행의 공간 관리), `canViewSpace`(목록 거르기용). 번호가 `null`이면 조회 전에 404(자체 ORM은 값이 있는 필드로만 조건을 만들어 아무 행이나 돌아올 수 있다) |
| `framework/exception/SpaceAccessDeniedException` | 403. 화면 뷰는 `/error/ERROR403`(`/space/**`는 오류 처리기 설정의 `/error/space`) |
| `GliderwikiHandlerExceptionResolver` | `/api/**`: `SpaceAccessDeniedException` → 403 `FORBIDDEN`, `ResourceNotFoundException` → 404 `NOT_FOUND`(전에는 500). 화면 경로의 GET이 아닌 요청에서 두 예외는 레이아웃 없이 `sendError`(오류 화면을 그리면 레이아웃의 `c:import`가 POST로 불려 500). 권한 거부 로그는 스택 없이 한 줄 |
| `exception.xml` | `exception.space_access_denied.message` |
| 테스트 `SpacePermissionServiceTest` | 9건: 공개 공간, 지정 회원(조회만·수정), 지정 그룹, 수정하면 조회도, 개설자·등급 9(회원 1번은 관리자 아님), 403, 없는 공간·번호 없음 404 |
| 삭제 `AuthorityCheckService`, `SpaceService.checkSearchSpaceInfo` | 회원 1번을 관리자로 보던 판정, 화면이 보낸 공개 설정 값을 믿던 판정 |

## 경로별 적용
| 컨트롤러 | 조회 | 수정 | 관리·작성자 |
|---|---|---|---|
| `SpaceController` | 공간 메인·정보, 즐겨찾기(위키 즐겨찾기는 위키의 실제 공간) | — | 설정 화면·저장(`PUT /space/create`), 권한 회원·그룹 삭제, 초대, 가입 관리·승인·거절(신청 행의 공간·회원과 요청 값이 같아야 함) |
| `BoardController` | 목록, 보기, 글쓰기 화면·저장, 댓글 쓰기·조회 (보기·댓글은 경로의 공간과 글의 공간 일치 확인) | — | 글 수정 화면·저장, 글 삭제, 댓글 수정·삭제: 작성자·개설자·등급 9 (전에는 수정·삭제에 작성자 확인이 없었고, 댓글 삭제는 화면이 보낸 회원 번호로 판정했다) |
| `WikiController` | 보기·PDF 화면, 전체 화면, 목록, 댓글 쓰기·조회, 첨부 내려받기, 즐겨찾기, HTML·PDF 내보내기 | 작성·하위 위키·수정 화면, 저장 3종(새 위키: 폼의 공간, 수정: 위키의 실제 공간으로 덮어씀, 하위 위키: 부모 위키의 공간으로 덮어씀), 첨부 삭제(임시 첨부는 올린 사람) | 댓글 수정·삭제: 작성자·개설자·등급 9 |
| `EngineController` | 리비전 목록·비교 | 리비전 되돌리기 | — |
| `FileExportController` | `/exp/pdf/{idx}` | — | — |
| `WikiApiController` | 공감, 신고 | 잠금·삭제(기존 등급 확인에 더해) | 권한 회원·그룹 목록 |
| `AuthorityCheckController` | — | "위키생성하기" 메뉴 확인(`/api/authority/wiki`)이 새 판정 사용 | — |
| `TemplateController` | — | — | 템플릿 삭제: 작성자·등급 9 |
| `MainController` | `/moreitem`: 회원 번호를 요청 값(`userIdx`) 대신 로그인 세션에서 | — | — |
| `CommonInfoController` | — | — | `/common/download`: 보안 설정에서 등급 9, 파일 이름의 `..`·`/`·`\` 거부 |

## 목록
- `SpaceManage.xml`의 SQL 조각 `SpaceManage.viewableSpace`: `viewerIdx`가 볼 수 있는 공간인지(`canView`와 같은 기준). `<include>`의 `spaceCol` 속성으로 공간 번호 컬럼을 넘긴다. `viewerIdx`가 없으면 `ALLGROUP` 공간만 남는다.
- 적용: 대시보드 위키 목록(`MainManage.getWikiList`), 최근 업데이트(`getUpdatedList`, 대시보드·공간 메인·더 보기), 많이 즐겨찾은 위키(`getFavorList`), 공감 많은 위키(`getAgreeList`), 검색(`CommonManage.getWikiSearchList`). DAO·서비스에 `viewerIdx` 인자를 더하고 호출부(`MainController`, `SpaceController`)가 로그인 회원 번호를 넘긴다.
- 태그 결과(`TagController`): 위키 행의 공간으로 거르고, 공간 목록은 남은 위키에서 만든다.
- 공간 목록·가입한 공간·공지는 원래 공개 설정으로 걸러서 바꾸지 않았다(실측).

## 도구·문서
- `99_toolchain/permission/`(새로 추가): 권한 행렬 curl 스크립트와 시험 데이터
- `runtime-architecture.md` "공간 권한" 절, `CLAUDE.md` 꼭 지킬 것, 회귀 기준 F16

## 바꾸지 않은 것
- 공간 설정 화면의 보안 설정 규칙(`/space/*/form` 등급 3 이상, R-036)
- 위키 보호 상태(`we_wiki_protect`)의 의미
- 태그 이름 구름(태그 단어는 모두에게 보임), 태그가 저장될 때 `N`으로 남아 태그 화면이 비는 기존 문제
- 화면 메뉴의 표시 여부(서버가 막으므로 메뉴가 보여도 403)
