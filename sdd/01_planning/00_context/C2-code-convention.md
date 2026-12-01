# C2 코드 규약

코드를 만들고 고칠 때 지킬 규칙이다. 컨텍스트 팩 항목 C2(R-060), 색인은 `sdd/01_planning/00_context/README.md`. 모두 겪은 문제에서 나왔고 사용자가 정한 규칙이다(2026-12-01까지 CLAUDE.md "꼭 지킬 것"에 있던 것을 옮김).

- **C2-01** **코드를 지우거나 시그니처를 바꾸면** 참조 검색 범위에 `src/main`과 함께 **`src/test`도 넣고**, 단위 테스트(B4, `mvn test`)를 실행한다. 앱 컨테이너는 테스트를 생략하고 빌드해서(`-DskipTests`) 테스트가 깨져도 드러나지 않는다.
- **C2-02** **CRLF 파일을 sed로 고칠 때는 `sed -b`**를 쓴다. Windows Git Bash의 `sed -i`는 CRLF를 LF로 바꿔서 파일 전체가 diff에 잡힌다. 커밋 전에 줄바꿈이 바뀐 파일이 없는지 확인한다.
- **C2-03** **프로그램 방식 트랜잭션(`tx.getTransaction()`)은 본문을 `try/finally`로 감싸고 finally에서 `TransactionUtil.rollbackIfActive(tx, status)`를 부른다(R-040).** 커밋·롤백 없이 빠져나가면 연결이 작업 스레드에 남아 다른 사용자의 저장이 커밋되지 않는다. 새 코드는 선언 방식(`@Transactional`)을 쓴다. 앱 로그의 `트랜잭션 누수` ERROR는 이 규칙을 어긴 곳이다.
- **C2-04** **`ServletContext.getRealPath`를 쓰지 않는다**(실행형 WAR에서는 null). 업로드·임시 파일은 `TasWikiPaths`(데이터 폴더), 앱에 묶인 파일(React 화면 `app/`)은 클래스패스에서 읽는다(49. `src/main/webapp`은 없다, 다시 만들지 않는다). **새 `Filter` 빈은 Boot가 서블릿 필터로 자동 등록한다**(보안 체인 안에서 쓰는 필터는 `TasWikiWebConfig`처럼 자동 등록을 끈다). 규칙은 `runtime-architecture.md` "Spring Boot 구성".
- **C2-05** **React 화면(R-019).** 서버 호출은 `frontend/src/api/client.ts`(`api.get/post/put/del`)로만 한다(CSRF 헤더, 401·`PASSWORD_CHANGE_REQUIRED` 이동, `ApiError`). 새 API는 camelCase 이름의 전용 VO로 내보낸다. `dangerouslySetInnerHTML`은 `frontend/src/markdown/MarkdownView.tsx`에서 서버가 새니타이즈한 `html`에만 쓴다(2026-11-25 R-016, 그 밖에는 쓰지 않는다. 응답의 원문 `markdown`은 글자로만). 큰 라이브러리(CodeMirror·mermaid)는 그 화면에서만 불러온다(`React.lazy`·`import()`). 옛 주소는 남겨 `/app/...`로 이동시킨다(메뉴 `we_menu`·북마크가 옛 주소를 쓴다). npm 패키지는 정확한 버전으로 고정하고 공개 후 2주 넘은 버전만 쓰며 `package-lock.json`을 커밋한다. 보안 규칙의 `/app` 허용은 로그인 전 화면(`/app/login`·`/app/join`)과 화면 파일(`/app/assets/**`)뿐이다(2026-11-26 41 사용자 결정. 다른 화면은 로그인 필요가 기본). 로그인 전 화면은 공통 레이아웃(`/api/me`) 밖에 두고, 로그인은 서버 폼 처리(`POST /user/login`)로 보낸다.
- **C2-06** **옛 문서 변환기(R-017, `converter/`).** 앱과 따로 빌드하는 jar이고 앱의 `MarkdownRenderer`·`MarkdownHtmlPolicy`·`RenderedMarkdown`·`MarkdownTooLongException` 소스를 함께 컴파일한다. 이 파일들이 다른 앱 클래스에 의존하게 만들지 않는다(변환기 빌드가 깨진다). 렌더러·새니타이저나 그 의존성(flexmark·OWASP)·옛 저장 경로를 바꾸면 `converter/pom.xml` 버전을 맞추고 F20(`sdd/99_toolchain/converter/`)을 돌린다. 변환기는 형식이 `GLIDER`인 행만 바꾸고 원문을 `WE_GLIDER_BACKUP`에 남긴다. 파생 데이터·첨부 주소는 바꾸지 않는다.
- **C2-07** curl로 한글을 보낼 때는 UTF-8로 퍼센트 인코딩한 본문을 `--data-binary @file`로 보낸다. Windows 명령줄 인자는 CP949로 넘어간다.
- **C2-08** 검증 명령은 `docker compose`로 실행해서 OS와 셸에 관계없이 같다. 시나리오의 curl 명령만 Git Bash 기준이다.
