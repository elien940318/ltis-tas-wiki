# 38. 공간 게시판 React 전환 (9단계 9-2, 3/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-2 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `35-space-view-screens`, `36-space-manage-screens`, `31-markdown-wiki-screens`(위키 댓글 API·화면), `23-space-permission` |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/02_screen/38-space-board-screens.md` |
| 검증 기록 | `04_verify/02_screen/38-space-board-screens.md` |
| 이후 변경 | `56-list-paging`(게시판 API에 `size`(10·20·50·100)와 개수 선택), `57-page-size-global`(게시판 처음 값 20, 모든 목록이 마지막으로 고른 개수 하나를 씀) |

## 사용자 결정
- (2026-11-25, 9-2 시작 때) 게시판은 React로 옮긴다
- (2026-11-25, 38 시작 때) 본문은 **일반 글자 그대로**(줄바꿈 유지, 마크다운 아님. 테이블·DB 변경 없음). 글쓰기는 **공간을 볼 수 있으면 누구나**(옛 동작). 수정·삭제는 작성자·공간 개설자·등급 9

## 조사 결과 (옛 동작)
- `BoardController`(`/space/{공간}/board…`): 목록(10건 페이지, 댓글 수), 보기(GET에서 조회수 +1), 쓰기·수정·삭제(폼 POST·PUT, 리다이렉트), 댓글 쓰기(폼)·수정·삭제·한 건 읽기(AJAX). 23에서 권한 검사는 넣었다
- 댓글 작성자 이름을 폼 값(`we_ins_name`)으로 받는다(남의 이름으로 쓸 수 있음). 화면에 그대로 보여 주는 "스팸 방지 키"(`noSpam`=`randomKey`)는 막는 것이 없다
- 첨부 테이블 `WE_BBS_ATTACHMENT`는 쓰는 곳이 없다(이번에도 다루지 않음)
- 다른 곳: 대시보드·헤더 알림의 글 링크(`/space/{공간}/board/{글}`, JSP·`mainService.js`, 9-3), 헤더 메뉴(`default_header.jsp`의 `/space/{공간}/board`), 관리자 게시판 관리(`/admin/board`, 9-4)는 옛 주소 이동으로 그대로 쓴다

## 범위
### A. 새 API (`/api/**`, camelCase, 회원 번호·작성자 이름은 세션)
새 매퍼 `SpaceBoard.xml`, `web/space/board/` DAO·서비스(`@Transactional`), 컨트롤러 `SpaceBoardApiController`. 모두 로그인 + `requireView(공간)`. 글은 경로의 공간 것이고 사용 중이어야 한다(아니면 404), 댓글은 그 글의 사용 중인 것(아니면 404).
- `GET /api/spaces/{공간}/posts?page=` → `{page, pageSize(10), total, totalPages, items:[{postIdx, title, authorIdx, authorNick, createdAt, hitCount, commentCount}]}`(최근 글부터)
- `POST /api/spaces/{공간}/posts` `{title, text}` → `{postIdx}`. 제목 1~200자, 본문 1~20000자(앞뒤 공백 제거)
- `GET /api/spaces/{공간}/posts/{글}` → `{postIdx, spaceIdx, title, text, authorIdx, authorNick, createdAt, updatedAt, hitCount, canEdit}`
- `PUT`·`DELETE /api/spaces/{공간}/posts/{글}`(작성자·공간 관리 권한, 아니면 403). 삭제는 사용 안 함(`N`)
- `POST /api/spaces/{공간}/posts/{글}/views` 조회수 +1(GET에서 상태를 바꾸지 않는다, 위키 `views`와 같게)
- `GET`·`POST /api/spaces/{공간}/posts/{글}/comments`, `PUT`·`DELETE …/comments/{댓글}`: 위키 댓글 API와 같은 모양(`commentIdx, text, authorIdx, authorNick, createdAt, canEdit`, 1000자). 수정·삭제는 작성자·공간 관리 권한

### B. React 화면 (`frontend/`)
- `/app/spaces/:spaceIdx/board` 목록(제목·댓글 수·작성자·날짜·조회, Mantine `Pagination`, 글쓰기)
- `/app/spaces/:spaceIdx/board/new`, `/board/:postIdx/edit` 쓰기·수정(제목·본문)
- `/app/spaces/:spaceIdx/board/:postIdx` 보기(본문 글자, 수정·삭제는 `canEdit`, 댓글)
- 위키 보기의 댓글 UI를 `components/CommentThread`로 빼서 함께 쓴다(댓글 API 모양이 같다)
- 공간 메인의 "게시판" 버튼을 화면 안 이동으로

### C. 옛 주소 이동·삭제
| 옛 주소 | 새 주소 |
|---|---|
| `GET /space/{공간}/board` | `/app/spaces/{공간}/board` |
| `GET /space/{공간}/board/form` | `/app/spaces/{공간}/board/new` |
| `GET /space/{공간}/board/{글}` | `/app/spaces/{공간}/board/{글}` |
| `GET /space/{공간}/board/{글}/form` | `/app/spaces/{공간}/board/{글}/edit` |

지운다: `BoardController`의 나머지(쓰기·수정·삭제·댓글 4개), JSP `space/board/*`, `resource/glider/space/boardService.js`, `BoardService`·`BoardDao`·`BoardManage.xml`(목록 쿼리, 다른 데서 안 씀), `CommonService.getWeBbsComment`. **남긴다**: 도메인 `WeBbs`·`WeBbsComment`(권한 판정 `spaceOfBoard`, 관리자 화면, 대시보드 쿼리)

### D. 도구·문서
- `99_toolchain/permission`: 옛 게시판 행을 새 API로(`all.sh`의 글·댓글 만들기, `read.sh` 조회 행렬, `write.sh` 403·404·200, 댓글 작성자 이름 위장이 안 되는지)
- `99_toolchain/browser`: 옛 게시판 폼을 쓰던 CSRF 확인 줄을 새 화면으로, 새 단계 `board`(글쓰기 → 목록 → 보기·조회수 → 댓글 → 수정 → 다른 회원은 수정 버튼 없음 → 삭제, 옛 주소 이동)
- 문서: `runtime-architecture.md`, `api-conventions.md`, `regression_verification.md`(F24), 대장·로드맵

## 제외
- 첨부(`WE_BBS_ATTACHMENT`), 마크다운 본문, 검색
- 대시보드의 게시판 공지(9-3), 관리자 게시판 관리(9-4)

## 완료 기준
- `mvn test` 실패 0(자바: 입력 검사·쪽 계산·옛 주소 이동 / 화면: 목록·보기·쓰기·댓글)
- 권한 없는 회원 403, 다른 공간 경로·지운 글·다른 글의 댓글 404, 남의 글·댓글 수정 403, 댓글 작성자는 세션 닉네임
- 옛 주소 4개 이동, 지운 주소·JSP·JS 참조 0(B3)
- 브라우저 `board` 단계와 기존 단계 통과, 콘솔 오류 0
- `build_index.py --check`

## 체크리스트
- [x] 1. 서버: 새 API·매퍼, 옛 경로 이동·삭제, 단위 테스트
- [x] 2. 화면: 목록·보기·쓰기, 댓글 컴포넌트, 화면 테스트
- [x] 3. 도구(권한 행렬·브라우저)
- [x] 4. 리뷰·검증
- [x] 5. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 새 API·화면, 컨트롤러·JSP·화면 JS 삭제 |
| B3 | 지운 JSP·주소·JS·메서드 참조 0 |
| S1·S3·S4 | 헤더 메뉴(게시판)·대시보드 글 링크가 옛 주소 → 이동, 콘솔 오류 |
| F11·F12·F15·F16 | 새 API 401·JSON·CSRF, 게시판 권한 행렬 |
| F18·F22·F23 | React 화면, 공간 메인 버튼, 공간 관리 |
| F19 | 위키 댓글(댓글 UI를 공용 컴포넌트로 옮김) |

## 현재 메모
- 2026-11-25: 시작. 조사 결과는 위
- 2026-11-25: 구현·검증 완료. 검증에서 글 삭제 뒤 콘솔 404(쿼리를 지워 다시 읽음)를 찾아 고침. **9-2 완료**
