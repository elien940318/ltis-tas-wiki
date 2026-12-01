# C3 공통모듈 계약

새로 만들지 말고 가져다 쓸 공통 모듈이다. 컨텍스트 팩 항목 C3(R-060), 색인은 `sdd/01_planning/00_context/README.md`.

- 같은 일을 하는 코드를 새로 만들지 않는다. 모듈이 모자라면 그 모듈을 고친다. 고칠 때는 C2-01(참조 검색에 `src/test`, B4)을 따른다.
- 이 목록은 코드에서 추출했다(2026-12-01). 경로는 `build_index.py --check`가 실제로 있는지 검사한다. 모듈을 옮기거나 이름을 바꾸면 이 파일도 고친다.

## 서버
- **C3-01** `PasswordService`(`src/main/java/com/ltis/taswiki/web/login/service/PasswordService.java`): 비밀번호 저장 값 만들기(`encode`)·비교(`matches`, BCrypt), 아이디 정규화(`normalizeUserId`)·허용 문자 검사(`USER_ID_PATTERN`). 규칙 C6-04.
- **C3-02** `LoginService.getLoginPassword`(`src/main/java/com/ltis/taswiki/web/login/service/LoginService.java`): 비밀번호 저장 값을 따로 읽는 유일한 통로. 세션 객체에는 저장 값이 없다. 규칙 C6-04.
- **C3-03** `SpacePermissionService`(`src/main/java/com/ltis/taswiki/web/space/service/SpacePermissionService.java`): 공간 권한 판정. `requireView`·`requireEdit`·`requireManage`(실패는 403), 대상의 공간 찾기 `spaceOfWiki`·`spaceOfBoard`(없으면 404). 목록 쿼리는 SQL 조각 `SpaceManage.viewableSpace`(`src/main/resources/com/ltis/taswiki/sql/SpaceManage.xml`)를 `<include>`한다. 규칙 C6-03.
- **C3-04** `TransactionUtil.rollbackIfActive`(`src/main/java/com/ltis/taswiki/framework/util/TransactionUtil.java`): 프로그램 방식 트랜잭션의 finally에서 부른다. 새 코드는 `@Transactional`. 규칙 C2-03.
- **C3-05** `TasWikiPaths`(`src/main/java/com/ltis/taswiki/web/system/TasWikiPaths.java`): 데이터 폴더(`TASWIKI_DATA_DIR`) 안의 업로드·임시 파일 경로. `getRealPath` 대신 쓴다. 규칙 C2-04.
- **C3-06** `@LoginUser`(`src/main/java/com/ltis/taswiki/web/system/argumentresolver/LoginUser.java`) + `MemberSessionVo`(`src/main/java/com/ltis/taswiki/web/vo/MemberSessionVo.java`): API에서 로그인 회원을 받는 방법. 회원 번호를 요청 값으로 받지 않는다. 규칙 C4-01.
- **C3-07** `ApiResponses`·`ApiException`(`src/main/java/com/ltis/taswiki/api/ApiResponses.java`, `src/main/java/com/ltis/taswiki/api/ApiException.java`): 응답 `ApiResponses.ok(...)`, 검사 `requireLogin`·`requireAdmin`(등급 9)·`requireGrade`, 실패는 `ApiException`(JSON 오류로 바뀜). 형식은 `sdd/01_planning/05_api/api-conventions.md`.
- **C3-08** `PageSizes`(`src/main/java/com/ltis/taswiki/api/PageSizes.java`): 한 번에 볼 개수 `size`를 10·20·50·100으로 제한(기본 20).
- **C3-09** `ErrorPageController`(`src/main/java/com/ltis/taswiki/web/error/ErrorPageController.java`): 유일한 오류 화면 `/error`. 컨트롤러는 `sendError(상태)`로 넘긴다. 규칙 C4-02.
- **C3-10** `MarkdownRenderer`·`MarkdownHtmlPolicy`(`src/main/java/com/ltis/taswiki/web/wiki/markdown/MarkdownRenderer.java`, `src/main/java/com/ltis/taswiki/web/wiki/markdown/MarkdownHtmlPolicy.java`): 마크다운 → 새니타이즈한 HTML. 화면에 넣는 위키 HTML은 이것뿐이다. 변환기도 이 소스를 쓴다. 규칙 C6-08, C2-06.
- **C3-11** Spring `HtmlUtils.htmlEscape`(`org.springframework.web.util`): 서버가 HTML을 만들 때 사용자 입력 이스케이프. 규칙 C6-05.
- **C3-12** `PasswordChangeRequiredInterceptor`(`src/main/java/com/ltis/taswiki/web/system/interceptor/PasswordChangeRequiredInterceptor.java`): 관리자가 비밀번호를 초기화한 회원을 비밀번호 변경으로 보낸다(API는 403 `PASSWORD_CHANGE_REQUIRED`). 규칙 C6-04.
- **C3-13** `TasWikiWebConfig`(`src/main/java/com/ltis/taswiki/TasWikiWebConfig.java`): 필터·인터셉터 등록. 보안 체인 안에서 쓰는 필터의 자동 등록을 끄는 예. 규칙 C2-04.

## 화면
- **C3-14** `api` 클라이언트(`frontend/src/api/client.ts`): 서버 호출의 유일한 통로. `api.get/post/put/del`, CSRF 헤더, 401·`PASSWORD_CHANGE_REQUIRED` 이동, `ApiError`. 규칙 C2-05, C6-02.
- **C3-15** `MarkdownView`(`frontend/src/markdown/MarkdownView.tsx`): 서버가 새니타이즈한 위키 HTML을 넣는 유일한 곳(`dangerouslySetInnerHTML`). 규칙 C2-05.
- **C3-16** `ListPager`(`frontend/src/components/ListPager.tsx`): 목록 페이지 나눔과 한 번에 볼 개수 선택(마지막으로 고른 값 하나를 모든 목록에, R-055).
