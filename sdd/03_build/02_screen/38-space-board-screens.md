# 38. 공간 게시판 React 전환 (9단계 9-2, 3/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `35-space-view-screens`, `36-space-manage-screens`, `31-markdown-wiki-screens`, `23-space-permission` |
| 계획 | `02_plan/02_screen/38-space-board-screens.md` |
| 검증 | `04_verify/02_screen/38-space-board-screens.md` |
| 날짜 | 2026-11-25 |
| 이후 변경 | `56-list-paging`(게시판 API에 `size`(10·20·50·100)와 개수 선택), `57-page-size-global`(게시판 처음 값 20, 모든 목록이 마지막으로 고른 개수 하나를 씀) |

## 결과 요약
공간 게시판(목록·보기·쓰기·수정·삭제·댓글)을 React로 옮기고 옛 화면 주소 4개를 새 화면으로 이동시켰다. 본문은 일반 글자 그대로, 글쓰기는 공간을 볼 수 있으면 누구나다(사용자 결정). 옛 게시판의 폼·AJAX 주소, JSP 3개, 화면 JS, 서비스·DAO·쿼리를 지웠다. 위키 보기의 댓글 화면을 공용 컴포넌트로 빼서 게시판과 함께 쓴다. 이것으로 9-2(공간)가 끝났다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `sql/SpaceBoard.xml`(새), `mybatis-config.xml` | 목록(최근 글부터, 작성자 이름은 회원 닉네임 → 없으면 저장된 이름, 댓글 수), 개수, 글 하나(**공간 번호와 함께**, 사용 중인 것만), 쓰기(`useGeneratedKeys`)·수정(수정자·수정일)·삭제(사용 `N`)·조회수(+1), 댓글 목록·한 건(그 글의 사용 중인 것)·쓰기·수정·삭제. 수정·삭제·조회수 쿼리도 공간·글 번호를 조건에 넣는다. 매퍼 등록은 `BoardManage.xml` 자리에 |
| `web/space/board/PostForm`(새) | 제목 1~200자(`VARCHAR(200)`), 본문 1~20000자(`TEXT` 안), 댓글 1~1000자(위키 댓글과 같다). 앞뒤 공백만 빼고 원문 저장(R-025) |
| `web/space/board/SpaceBoardDao`·`SpaceBoardService`(새, `@Transactional`) | 쪽(10건, 0 이하 → 1쪽, 넘친 쪽은 빈 목록), 없는 글·다른 공간의 글 → 404(`ApiException.notFound`), 작성자 번호·닉네임은 세션 회원 |
| `api/SpaceBoardApiController`(새) | `GET·POST /api/spaces/{공간}/posts`, `GET·PUT·DELETE …/posts/{글}`, `POST …/posts/{글}/views`, `GET·POST …/posts/{글}/comments`, `PUT·DELETE …/comments/{댓글}`. 모두 로그인 + `requireView`. 글·댓글 수정·삭제는 작성자(세션 번호) 또는 `canManage`, 아니면 403. 보기 응답과 댓글 항목에 `canEdit` |
| `web/space/controller/BoardController` | 옛 화면 주소 4개만 남겨 `/app/spaces/{공간}/board…`로 이동(목록·글쓰기·보기·수정). 쓰기·수정·삭제·댓글 4개·`getComment` 삭제 |
| 삭제 | `BoardService`·`BoardDao`·`BoardManage.xml`, `CommonService`·`CommonServiceImpl.getWeBbsComment`, JSP `space/board/form.jsp`·`list.jsp`·`show.jsp`, `resource/glider/space/boardService.js`. 도메인 `WeBbs`·`WeBbsComment`는 남김(`spaceOfBoard`, 관리자 게시판 관리, 대시보드 쿼리) |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/comments.ts`(새) | 댓글 훅 `useCommentList`·`useCommentActions(base, queryKey, onChanged)`와 `Comment` 타입. 위키·게시판 댓글 API는 모양이 같아 주소만 다르다 |
| `src/components/CommentThread.tsx`(새) | 31의 위키 보기 `Comments`를 옮김(목록·쓰기·수정·삭제 확인, 글자로 출력, `canEdit`일 때만 버튼) |
| `src/api/wiki.ts`, `src/pages/WikiViewPage.tsx` | 위키 댓글 훅과 화면을 위 공용 코드로(동작 같음) |
| `src/api/board.ts`(새) | 타입, `usePosts`(쪽을 넘기는 동안 앞 쪽 유지)·`usePost`, 쓰기·수정·삭제·조회수, 댓글 훅(바뀌면 목록의 댓글 수도 다시 읽음) |
| `src/pages/BoardPages.tsx`(새) | 목록(`?page=`, 제목·댓글 수 배지·작성자·쓴 날·조회, `Pagination`, 글쓰기는 목록을 읽었을 때만), 보기(본문 `pre-wrap` 글자, 조회수 POST 한 번, 수정·삭제는 `canEdit`, 삭제 확인 → 목록), 쓰기·수정(같은 편집 폼, 고칠 수 없으면 안내만) |
| `src/App.tsx`, `src/pages/SpaceMainPage.tsx` | 라우트 4개, 메인의 게시판 버튼을 화면 안 이동으로 |
| `src/pages/BoardPages.test.tsx`(새), `SpacePages.test.tsx` | 화면 테스트 7개(목록 글자 출력·댓글 수·쪽 넘김, 403, 보기 본문 글자·조회수 한 번·댓글 버튼, 남의 글, 댓글 쓰기·삭제 뒤 목록, 쓰기, 수정·고칠 수 없음), 게시판 링크 기대값 |

## C. 단위 테스트 (`src/test`)
- `web/space/board/SpaceBoardTest`(4): 제목·본문 공백·길이(안쪽 줄바꿈 유지, 원문 저장), 댓글 1000자, 쪽 계산, 옛 주소 4개 이동
- `api/SpaceBoardApiControllerTest`(1): 작성자 판정(세션 번호, 숫자 종류 무관, 작성자 없는 옛 글)

## D. 도구·문서
- `99_toolchain/permission`: `all.sh`의 시험 글·댓글을 새 API로, `read.sh` 게시판 행을 API 4개·옛 주소 이동 2개로, `write.sh` 게시판 절(쓰기 403·200·400, 댓글 403·다른 공간 404·이름 위장 무시, 조회수 403·200, 남의 글·댓글 수정·삭제 403, 다른 글 경로 댓글 404, 다른 공간 경로 404, 개설자가 남의 글 수정 200, 자기 글 삭제 200 → 404, DB 확인 2줄)
- `99_toolchain/browser`: `main` 단계의 옛 게시판 폼 줄을 빼고 새 단계 `board`
- `01_planning`: `runtime-architecture.md`(React 화면 행, 게시판 구성), `api-conventions.md`(API 7행), `regression_verification.md`(F24), 요구사항 대장·로드맵

## 메모
- 옛 게시판은 댓글 작성자 이름을 폼 값으로 받았다(남의 이름으로 쓸 수 있음). 새 API는 세션 닉네임만 쓴다. 화면에 그대로 보여 주던 "스팸 방지 키"는 아무것도 막지 않아 없앴다(로그인·CSRF로 충분).
- 옛 댓글 수정은 입력일을 수정한 때로 덮어썼다. 새 수정은 쓴 때를 그대로 둔다(댓글 테이블에 수정일 칸이 없다).
- 검증 중 찾음: 글을 지운 뒤 화면에 붙어 있는 글 쿼리를 `removeQueries`로 지우면 바로 다시 읽어 콘솔에 404가 남았다. 지우지 않고 목록으로만 간다.
