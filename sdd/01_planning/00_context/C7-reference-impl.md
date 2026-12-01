# C7 레퍼런스 구현 (초안)

새 기능을 만들 때 따라 할 기존 구현 한 벌이다. 컨텍스트 팩 항목 C7(R-060), 색인은 `sdd/01_planning/00_context/README.md`.

- **상태: 초안.** 기존 코드에서 AI가 고르고 정리했다(2026-12-01). 사용자 검토·승인 전이다.
- 세션마다 자동으로 읽지 않는다. 공간 데이터를 다루는 화면·API를 새로 만들 때 이 파일과 아래 파일을 먼저 읽는다.
- 경로는 `build_index.py --check`가 실제로 있는지 검사한다.

## 고른 것: 공간 게시판 (38-space-board-screens)
고른 이유:
- 공간 권한, 상태를 바꾸는 요청, 페이지 나눔, 옛 주소 이동, 서버·화면 테스트, 권한 행렬·브라우저 검증이 한 기능에 다 있다.
- 9단계(React 전환) 뒤에 만들어 지금 규칙(C2~C6)을 거의 다 따른다.

| ID | 층 | 파일 | 보고 따라 할 점 |
|---|---|---|---|
| C7-01 | API | `src/main/java/com/ltis/taswiki/api/SpaceBoardApiController.java` | `@LoginUser`로 회원을 받는다. 처리 전에 `requireView`·작성자·관리 검사를 한다. 응답은 `ApiResponses.ok`다. 조회수 올리기도 POST다(GET에서 상태를 바꾸지 않음). 글이 경로의 공간 것인지 확인한다(아니면 404) |
| C7-02 | 요청 본문 | `src/main/java/com/ltis/taswiki/web/space/board/PostForm.java` | 요청은 전용 폼으로 받는다 |
| C7-03 | 서비스 | `src/main/java/com/ltis/taswiki/web/space/board/SpaceBoardService.java` | 클래스에 `@Transactional(rollbackFor = Throwable.class)`, 조회는 `readOnly`(선언 방식, C2-03) |
| C7-04 | DAO·매퍼 | `src/main/java/com/ltis/taswiki/web/space/board/SpaceBoardDao.java`, `src/main/resources/com/ltis/taswiki/sql/SpaceBoard.xml` | MyBatis 매퍼, 페이지 `size`는 `PageSizes` |
| C7-05 | 옛 주소 | `src/main/java/com/ltis/taswiki/web/space/controller/BoardController.java` | 옛 주소를 `redirect:/app/...`로만 보낸다. 권한은 새 화면의 API가 본다 |
| C7-06 | 서버 테스트 | `src/test/java/com/ltis/taswiki/api/SpaceBoardApiControllerTest.java`, `src/test/java/com/ltis/taswiki/web/space/board/SpaceBoardTest.java` | 작성자 판정은 세션 회원 번호로 한다. 입력 길이·공백 검사, 쪽 계산, 개수 제한을 단위 테스트로 묶는다. 권한 거부(403)·다른 공간의 글(404)은 C7-10의 권한 행렬이 확인한다 |
| C7-07 | 화면 API | `frontend/src/api/board.ts` | `client.ts`의 `api.*`만 쓰고 응답 타입을 둔다 |
| C7-08 | 화면 | `frontend/src/pages/BoardPages.tsx` | TanStack Query, 사용자 입력은 JSX로 출력(C6-05), 목록은 `ListPager`(C3-16) |
| C7-09 | 화면 테스트 | `frontend/src/pages/BoardPages.test.tsx` | 화면 단위 테스트(B4에 포함) |
| C7-10 | 검증 도구 | `sdd/99_toolchain/permission/`, `sdd/99_toolchain/browser/` | 권한 행렬(curl)과 브라우저 단계 `board` |

## 따라 하지 말 것
- **C7-11** 게시판 서비스·API는 응답을 `Map`으로 만든다(원본 코드에서 옮긴 형태). 새 API는 camelCase 전용 VO로 내보낸다(C2-05). 예: `src/main/java/com/ltis/taswiki/api/MeVo.java`, `src/main/java/com/ltis/taswiki/api/WikiListItemVo.java`(`src/main/java/com/ltis/taswiki/api/WikiListApiController.java`가 씀).
