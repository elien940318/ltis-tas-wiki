# 38. 공간 게시판 React 전환 (9단계 9-2, 3/3) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/38-space-board-screens.md` |
| 구현 | `03_build/02_screen/38-space-board-screens.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node 26.13.1(플러그인), MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-11-25 |

회귀 범위는 계획의 "회귀 범위"(B1·B2·B3·B4, S1·S3·S4, F11·F12·F15·F16·F18·F19·F22·F23, 새 F24). 개발 DB에 사용자가 만든 공간(3번)이 있어 시험 전에 지금 DB를 `backup38.sql`로 백업했다. 권한 행렬과 브라우저 단계는 35의 `seed35.sql`(시드 상태)로 돌렸고 끝나고 `backup38.sql`로 되돌렸다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 112, Failures: 0, Errors: 0, Skipped: 0`(107 + `SpaceBoardTest` 4 + `SpaceBoardApiControllerTest` 1), 화면 `Test Files  11 passed (11)`·`Tests  66 passed (66)`(59 + `BoardPages.test` 7), `BUILD SUCCESS`. 화면만 고친 뒤 PC에서 `npm run typecheck`(오류 없음)·`vitest run src/pages/BoardPages.test.tsx` `Tests  7 passed (7)` |
| B1·B2 | `docker compose restart app` | ✅ `Started TasWikiApplication in 24.58 seconds`, `/actuator/health` 200 |
| B3 | `src`·`frontend/src`·`docker`·`pom.xml`에서 지운 주소(`board/create`·`delete`·`getComment`, 게시판 `insertComment`·`updateComment`·`deleteComment`)·JSP·`boardService.js`·`BoardManage`·`getWeBbsComment`·`noSpam` grep | ✅ 0건(위키의 같은 이름 주소는 제외) |
| F16·F11·F12 | `bash sdd/99_toolchain/permission/all.sh seed35.sql` | ✅ `OK` 118, `!!` 0(37의 109에서 옛 게시판 시험 9줄을 새 시험 18줄로). 조회 행렬 `게시판 API /api/spaces/2/posts (조회) 403 200 200 200 200`, `게시글 API … 403 200 200 200 200`, `게시글 API 다른 공간 경로 /api/spaces/1/posts/BBS (404) 404 404 404 404 404`, `게시판 댓글 API … 403 200 200 200 200`, 옛 주소 2개 모두 302. 주요 줄: `OK stranger 기대 403 실제 403 게시글 쓰기 API`, `OK viewer 기대 200 실제 200 게시글 쓰기 API {"data":{"postIdx":2}}`, `OK viewer 기대 400 … (제목 공백)`, `OK stranger 기대 404 … 게시판 댓글 API(다른 공간 경로)`, `OK viewer 기대 200 … 게시판 댓글 API(이름 위장 값은 무시)`, `OK viewer 기대 403 … 남의 게시판 댓글 수정 API`·`삭제 API`, `OK owner 기대 404 … 게시판 댓글 수정 API(다른 글 경로) {"error":{"code":"NOT_FOUND","message":"댓글을 찾을 수`, `OK owner 기대 404 … 게시글 API(다른 공간 경로)`, DB 확인 `38 댓글 작성자=3 이름=r043u3`(보낸 `authorNick`·`we_ins_name` 무시), `38 글 1 조회수=1 / 지운 글 N 본문=byowner 수정자=3`(개설자가 남의 글 수정, 작성자가 삭제) |
| F24·F15 화면 | 시드 DB에서 `bash sdd/99_toolchain/browser/run.sh board` | ✅ 8단계 `OK`, `합계 13, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. 요청: 글·댓글 `POST`, 댓글 `PUT`, 글 `PUT`, 조회수 `POST …/views`(화면을 열 때마다 한 번), 글 `DELETE` 모두 200·헤더 토큰. 1차 실행에서 콘솔 404 1건을 찾아 고친 뒤(아래) 다시 실행한 결과 |
| F23·F22·S1·S3·S4·F18·F19 | 시드 DB에서 `spacemanage`(따로 시드), `spaces` → `main` → `react` → `markdown` → `lists` | ✅ 모두 FAIL 0, "403 또는 토큰 없음 0". `OK`·요청 수 spacemanage 7·7, spaces 10·18, main 11·12(옛 게시판 폼 단계를 board로 옮겨 하나 줄어듦), react 7·5, markdown 15·33(위키 댓글은 공용 컴포넌트), lists 8·7. 콘솔 오류는 spaces 1·main 3·lists 1건, 모두 `/dashboard`의 회원 2번 예전 프로필 사진: 대시보드 HTML의 `src` 확인 `/resource/real/2/20261123/thumb/thumb_2026112332114799224778.png 404`(36과 같음) |
| F13·로그 | 시험 뒤 | ✅ `트랜잭션 누수` 0 |
| 되돌리기 | `backup38.sql` 복원 | ✅ 공간 1·2·3(사용자가 만든 공간 유지). 시험 로고 파일(`/data/real/space/2`, `/3`, 권한 행렬·`spacemanage`가 올림)은 삭제가 권한 검사에 막혀 남았다(되돌린 DB는 이 파일을 가리키지 않음) |

### 고친 것 (검증에서 찾음)
- **글 삭제 뒤 콘솔 404**: 삭제 성공 때 화면에 붙어 있는 글 쿼리를 `removeQueries`로 지워 바로 다시 읽었다 → 지우지 않고 목록으로만 간다.
- **오류 문구**: "제목을(를) 입력하세요." → "제목을 입력하세요."(이름이 모두 받침으로 끝남).

## 남은 위험
- 대시보드·헤더 알림의 게시판 공지(`MainManage`)는 JSP 그대로(9-3).
- 관리자 게시판 관리(`/admin/board`)는 JSP 그대로(9-4).
- 조회수는 보기 화면을 열 때마다 오른다(옛 동작과 같음, 같은 사람 중복 제외 없음).
- 시험 로고 파일이 데이터 폴더에 남음(위).
- 배포하지 않음.
