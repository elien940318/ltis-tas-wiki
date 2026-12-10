# 35. 공간 보기 화면 React 전환 (9단계 9-2, 1/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-2 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `34-wiki-list-screens`(9-1), `29-react-foundation`(React 기반), `23-space-permission`(공간 권한 서비스) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/02_screen/35-space-view-screens.md` |
| 검증 기록 | `04_verify/02_screen/35-space-view-screens.md` |
| 이후 변경 | `36-space-manage-screens`(그룹 공개 공간도 회원 권한 행 인정(`SpaceView.granted`·`members`), 메인의 공간 설정·가입 관리·목록의 만들기 버튼을 React로, 브라우저 `spaces` 단계의 시험 공간을 새 만들기 API로), `38-space-board-screens`(메인의 게시판 버튼을 React 게시판으로), `56-list-paging`(공간 목록을 화면에서 20건씩 나눔, 위키 트리 API에 `size`(10·20·50·100)와 개수 선택), `57-page-size-global`(위키 트리 처음 값 20, 모든 목록이 마지막으로 고른 개수 하나를 씀), `80-wiki-tree-collapse`(위키 트리의 하위 문서를 처음에 접고 단추로 한 단계씩 펼침) |

## 사용자 결정 (2026-11-25, 9-2 시작 때)
- 공간 게시판: **React로 옮긴다**(목록·보기·쓰기·수정·삭제·댓글)
- 가입 신청·사용자 초대·가입 관리: **React로 옮긴다**
- 공간 메인: **위키 문서 트리**를 보여 주고, **최근 10건 단위로 페이지를 나눈다**. 옛 메인의 최근 업데이트·최근 업로드 자료 상자는 옮기지 않는다
- 공간 만들기·수정: 권한 3종(전체·그룹·구성원)과 로고 업로드를 **그대로 옮긴다**
- 작업량 때문에 9-2를 셋으로 나눈다: **35 공간 보기(이 작업)** → 36 공간 관리(만들기·수정·권한·로고·초대·가입 관리) → 37 게시판

## 범위
### A. 새 API (`/api/**`, camelCase 전용 VO, 회원 번호는 세션)
새 매퍼 `SpaceView.xml`, DAO `SpaceViewDao`, 서비스 `SpaceViewService`, 컨트롤러 `SpaceApiController`.
- `GET /api/spaces?scope=all|joined|owned`: 공간 목록. `all` 볼 수 있는 공간(`SpaceManage.viewableSpace`), `owned` 내가 관리자(`we_admin_idx`)인 공간, `joined` 볼 수 있고 내가 관리자가 아니며 회원·그룹 권한 행으로 들어간 공간. 다른 값은 400. 항목: `spaceIdx, name, viewPrivacy, editPrivacy, adminNick, createdAt, wikiCount, favorited`. 옛 쿼리는 `all`에서 관리자이거나 수정 권한만 있는 공간이 빠지고(UNION ALL로 같은 공간이 두 번 나오기도 함), 위키 수를 지운 위키까지 셌다(`openList`)
- `GET /api/spaces/{공간}`: 공간 정보(조회 권한). `spaceIdx, name, description(원문), exposed, viewPrivacy, editPrivacy, adminIdx, adminNick, logoUrl, viewMembers, editMembers([{type: GROUP|USER, name}]), canEdit, canManage, favorited, joinStatus(NONE|REQUESTED|MEMBER), canRequestJoin`. 옛 쿼리는 설명의 줄바꿈을 `<br />`로 바꿔 JSP가 이스케이프한 글자 `<br />`가 화면에 보였다
- `GET /api/spaces/{공간}/wiki-tree?page=N`(조회 권한): 사용 중인 위키를 상하위 관계로 묶고 **맨 위 문서 단위로 10개씩** 나눈다. 상하위는 옛 게시판 답글 방식으로 저장되어 있다(`we_wiki_parent_idx` = 글타래 번호 = 맨 위 문서 번호, `we_wiki_order_idx` = 글타래 안 순서, `we_wiki_depth_idx` = 깊이). 글타래별로 순서대로 놓고 앞에 나온 더 얕은 가장 가까운 문서 아래에 붙인다. 맨 위 문서가 지워진 글타래는 가장 얕은 문서들이 맨 위가 된다. 맨 위 묶음 순서는 묶음(맨 위 문서와 그 아래 문서) 안에서 가장 최근에 바뀐 날이 최근인 것부터. 응답: `{page, pageSize: 10, totalRoots, totalPages, items: [{wikiIdx, title, format, authorNick, updatedAt, commentCount, children: [...]}]}`. 페이지가 범위를 넘으면 빈 `items`
- `POST /api/spaces/{공간}/favorite`(조회 권한): 공간 즐겨찾기 추가. 지우기는 기존 `DELETE /api/favorites/SPACE/{공간}`
- `POST /api/spaces/{공간}/join-requests`: 가입 신청. **조회 권한을 요구하지 않는다**: 권한이 없어 공간 메인이 403일 때 신청하는 것이 쓰임새다(응답에 공간 내용은 없다). 사용 중인 공간이 아니면 404, 조회·수정이 모두 전체 공개(`ALLGROUP`)이거나 관리자·이미 권한 행이 있는 회원이면 409, 같은 공간에 가입 신청·초대 기록이 이미 있으면 409(옛 규칙과 같음)

### B. React 화면 (`frontend/`)
- `/app/spaces`(`?scope=joined|owned`): 공간 목록 탭(전체·가입한 공간·개설한 공간), 공개 범위 배지, 즐겨찾기 별, "공간 만들기"(36 전까지 JSP `/space/form`)
- `/app/spaces/:spaceIdx`: 공간 메인. 로고·이름·설명, 위키 트리(Mantine `Pagination`, 10개 단위), 동작(새 위키 `canEdit`, 공간 정보, 게시판(37 전까지 JSP), 공간 설정·가입 관리(`canManage`, 36 전까지 JSP), 즐겨찾기, 가입 신청 `canRequestJoin`). 위키 링크는 화면 안 보기(`/app/wikis/{번호}`)
- 공간 메인이 403이면 "볼 권한이 없습니다"와 가입 신청 버튼(신청 결과를 알림으로)
- `/app/spaces/:spaceIdx/info`: 공간 정보(관리자, 공개 범위, 볼 수 있는·수정할 수 있는 그룹·회원, 로고)
- 공통 레이아웃 메뉴에 "공간" 추가. React 화면 안의 공간 링크(위키 목록 묶음 제목, 즐겨찾기, 위키 보기·작성 화면의 공간 메인 이동)를 새 주소로

### C. 옛 주소 이동 (메뉴 `we_menu`·JSP 링크·위키 저장 뒤 이동 주소가 옛 주소를 쓴다)
| 옛 주소 | 새 주소 |
|---|---|
| `GET /space` | `/app/spaces` |
| `GET /space/entryList` | `/app/spaces?scope=joined` |
| `GET /space/openList` | `/app/spaces?scope=owned` |
| `GET /space/main/{공간}` | `/app/spaces/{공간}` |
| `GET /space/{공간}` | `/app/spaces/{공간}/info` |

옛 JSP `space/list.jsp`·`main.jsp`·`show.jsp`, 태그 `tags/space/spacelist.tag`·`updatedlist.tag`(다른 데서 쓰지 않으면), `/space/joinRequest`와 화면 JS의 그 처리, 옛 메인만 쓰던 서비스·쿼리(다른 데서 쓰지 않으면)를 지운다. **남기는 것**: `/space/addFavorite`·`/space/checkSearchSpaceInfo`(대시보드 JSP, 9-3), 공간 만들기·수정·가입 관리(36), 게시판(37). 공간 만들기 저장 뒤 이동(`redirect:/space/openList`)은 이동 규칙으로 새 화면에 간다.

### D. 도구·문서
- `99_toolchain/permission`: `read.sh`의 공간 메인·정보 행을 새 API로(`/api/spaces/2`, `/api/spaces/2/wiki-tree`), `lists.sh`의 `/space`·`/space/entryList`·`/space/openList`를 `/api/spaces?scope=…`로, 가입 신청 행(`write.sh`)
- `99_toolchain/browser`: 새 단계 `spaces`(목록 탭·즐겨찾기, 메인 트리·페이지 이동, 정보, 403 화면의 가입 신청, 옛 주소 이동)
- 문서: `runtime-architecture.md`(React 화면 목록), `api-conventions.md`(새 API), `regression_verification.md`, 대장·로드맵

## 제외
- 공간 만들기·수정·로고·권한 지정·초대·가입 관리(36), 게시판과 공간 메인의 게시판 링크 대상(37). 그때까지 버튼은 JSP 화면을 연다
- 받은 초대·내 가입 신청 목록(`/user/myspace`, 9-3)
- 공간 메인에 옛 JSP 헤더의 공간 메뉴(메뉴 종류 `T`: 위키생성하기·공간정보조회 등)는 React 화면의 버튼으로 대신한다. `we_menu` 행은 JSP 화면이 남아 있는 동안 그대로

## 가정
- 공간의 위키 수는 수천 건 이하라 트리는 공간의 사용 중인 위키를 모두 읽어 서버에서 묶는다(쿼리 1번 + 댓글 수)
- 개발 DB에는 공간 1개(전체 공개)와 위키 0건뿐이라 트리·페이지·권한 검증용 공간·위키는 검증 도구가 만든다

## 완료 기준
- `mvn test` 실패 0(자바: 트리 묶기·정렬·페이지·고아 문서, 목록 범위 값 검사 / 화면: 목록 탭·즐겨찾기, 메인 트리·페이지, 403과 가입 신청, 정보)
- 권한 없는 회원에게 비공개 공간의 이름·설명·위키 제목이 새 API 어디에도 없다(`lists.sh`·`read.sh`), 가입 신청 응답에도 공간 내용이 없다
- 옛 주소 5개가 새 화면으로 이동
- 브라우저 `spaces` 단계와 기존 단계 통과, 콘솔 오류 0
- `build_index.py --check`

## 체크리스트
- [x] 1. 서버: 새 API·매퍼, 옛 주소 이동, 옛 화면 삭제, 단위 테스트
- [x] 2. 화면: 목록·메인·정보, 레이아웃 메뉴, 링크, 화면 테스트
- [x] 3. 도구(권한 행렬·브라우저)
- [x] 4. 리뷰·검증
- [x] 5. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 새 API·화면, 컨트롤러 메서드·JSP 삭제 |
| B3 | 지운 JSP·태그·주소 참조 0 |
| S1·S3·S4 | 공통 헤더 메뉴(공간 메뉴가 옛 주소 → 이동), 콘솔 오류 |
| F2·F19 | 위키 저장 뒤 공간 메인 이동(옛 편집기 `/space/main/…` → 이동), 새 위키 작성 진입 |
| F11·F12·F15·F16 | 새 API 401·JSON·CSRF·공간 권한 |
| F18 | React 화면 이동·로그인 복귀 |
| F21 | 9-1 목록 화면의 공간 링크 |
| F22(새) | 공간 보기 화면 |

## 현재 메모
- 2026-11-25: 시작. 조사 결과 옛 전체 공간 목록은 내가 관리자이거나 수정 권한만 있는 공간을 빠뜨리고 같은 공간을 두 번 낼 수 있음, 공간 설명의 줄바꿈이 `<br />` 글자로 보임, 옛 가입 신청은 공간 메인(조회 권한 필요)에만 버튼이 있어 볼 수 없는 사람이 신청할 길이 없었음
- 2026-11-25: 구현 중 확인: 위키 상하위 저장은 직계 부모가 아니라 글타래(`we_wiki_parent_idx` = 맨 위 문서 번호, 순서, 깊이)라 트리를 그 방식으로 다시 짰다(범위 A 반영)
- 2026-11-25: 구현·검증 완료. 검증에서 찾아 고친 것: 403 화면에서 가입 신청 뒤 정보를 다시 읽어 안내가 사라짐. 옛 공간 만들기의 구성원 빈 값 NPE, 그룹 공개 공간의 가입 승인은 36에서 다룬다
