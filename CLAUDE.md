# CLAUDE.md

이 저장소에서 작업하는 Claude를 위한 지침이다. 어느 PC에서 작업하든 이 규칙을 따른다.

## 언어
- **처리 과정도 반드시 한글로 쓴다**(2026-11-25 사용자 요구). 최종 답변뿐 아니라 도구 호출 사이의 진행 설명, 상태 알림, 대기 안내, 도구 호출의 설명(`description`), 서브에이전트에게 주는 지시와 보고 요청까지 모두 한글이다. 코드 식별자·명령·경로·로그 원문·라이브러리 이름 같은 기술 용어만 원래 표기로 둔다.

## 프로젝트
- 사내 위키 웹앱(ltis-tas-wiki). GPL-3.0 원본 코드베이스를 리팩토링하는 중이다. **최종 목표는 Docker 기반 운영**이다. 같은 결과라면 Docker 운영에 유리한 쪽을 고른다.
- 스택: Java 11, Spring Boot 2.7.18 실행형 WAR(내장 Tomcat 9. 외장 Tomcat 배포도 유지, 2026-11-26 49 사용자 결정) + Spring 5.3 / Spring Security 5.7 (XML 설정을 `@ImportResource`로 가져옴, `src/main/resources/spring`), MyBatis 3.5, REST API(`/api/**`, 규칙은 `sdd/01_planning/05_api/api-conventions.md`) + React 화면(`frontend/`, 주소 `/app/**`, 7단계부터 화면 단위로 옮김. JSP·SiteMesh·jQuery는 2026-11-26 48에서 모두 지움. Vite·TypeScript·React Router·TanStack Query·Mantine. 앱에 묶어 같은 출처로 내려 준다), 위키 본문은 마크다운(`MARKDOWN`, 8단계부터, flexmark + OWASP 새니타이저). 옛 자체 태그(`GLIDER`) 문서는 변환기로 바꾸며 앱은 원문만 보여 준다(47), MySQL 5.7(커넥터 8, HikariCP). 스키마는 Flyway 7.15(`src/main/resources/db/migration`, 기동할 때 적용. 바꿀 때는 새 `V<N>__*.sql`을 추가하고 이미 커밋한 V 파일은 고치지 않는다. 규칙은 `sdd/01_planning/04_data/schema-management.md`). 설정은 `application.yml`과 환경 변수(`DB_*`, `TASWIKI_DATA_DIR`), 업로드 파일은 데이터 폴더(Docker 볼륨 `app-data`). 빌드는 Maven(`pom.xml`, 표준 디렉터리 `src/main/java`·`src/main/resources`·`src/main/webapp`·`src/test`). 의존성은 모두 Maven Central에서 받는다(저장소에 jar를 넣지 않는다. `lib/repo`의 flexjson은 48에서 지움). Java 패키지는 `com.ltis.taswiki`(원본 `org.gliderwiki`).
- 목표 스택(로드맵): Maven, Java 11 + Spring Boot 2.7.18, Spring Security 5(BCrypt), React SPA(REST API), 마크다운 위키. MySQL 8 전환(R-029)과 Java 17 + Boot 3 전환(R-031)은 보류(2026-12-07 사용자 결정, 당장 운영에 문제 없음): MySQL 5.7·Java 11·Boot 2.7.18을 유지한다.
- **작업을 시작하기 전에 먼저 읽는다**: `sdd/01_planning/01_feature/requirements.md`(요구사항 대장: 진행·예정·완료와 변경 이력), `sdd/02_plan/03_architecture/06-refactoring-roadmap.md`(개정 로드맵, 단계 순서와 이유), `sdd/02_plan/03_architecture/00-refactoring-baseline.md`(기준선: 현재 상태, 기술 부채). 아키텍처는 `sdd/01_planning/03_architecture/runtime-architecture.md`. 유지보수용으로는 기능 지도 `code-map.md`·코드 목록 `code-index.md`(R-072)와 권한 표·데이터 사전·운영 절차서·알려진 제약 등(R-073, 목록은 runtime-architecture 머리)을 본다
- 로드맵 단계를 시작할 때는 06 문서 7장 "미결 사항" 중 해당 단계 항목을 먼저 사용자에게 확인한다.

## 작업 방식 (sdd)
- **새 요구사항은 작업 전에 `sdd/01_planning/01_feature/requirements.md`에 `R-NNN`으로 등록한다.** 작업 문서 헤더에 요구사항 ID를 적고, 끝나면 대장의 상태(완료)와 변경 이력을 갱신한다. 끝난 요구사항도 지우지 않는다(대장이 처리 이력이다).
- 개발 작업은 `.claude/skills/sdd/SKILL.md` 순서를 따른다: 기획 확인(`sdd/01_planning`) → 계획(`sdd/02_plan/<section>/NN-<topic>.md`) → 구현 → 구현 기록(`sdd/03_build`) → 검증 기록(`sdd/04_verify`) → 커밋·푸시.
- 같은 작업은 02_plan, 03_build, 04_verify에서 같은 섹션, 같은 파일 이름을 쓴다. **번호는 섹션과 상관없는 sdd 전체 일련번호**이고 다음 번호는 작업 목록 `sdd/02_plan/README.md` 맨 위에 있다. 섹션은 작업이 주로 바꾸는 대상 하나로 고른다. 규칙은 `sdd/README.md` "문서 체계"(R-047).
- **작업 기록(`NN-<topic>.md`)은 작업이 끝난 시점의 기록이다. 끝난 뒤 본문을 고치지 않는다.** 지금 상태는 `01_planning`에 둔다. 뒤 작업이 앞 작업의 결과를 바꾸면 앞 작업의 02_plan·03_build 헤더에 `| 이후 변경 | NN-topic(무엇) |` 행을 추가한다.
- 작업 문서를 만들거나 헤더를 고치면 `sdd/99_toolchain/tasks/build_index.py`로 작업 목록을 다시 만들고, 커밋 전에 `--check`를 통과시킨다(명령은 그 폴더의 README).
- **새 클래스·패키지·매퍼·화면 파일에는 한 줄 설명을 단다(R-072).** 자바는 클래스 선언 바로 위 Javadoc 첫 문장(원본에서 온 방식이면 `[옛 구조]`, 쓰는 곳이 없으면 `[지울 후보]`를 앞에), 새 패키지는 `package-info.java`, 매퍼·화면 파일은 첫 주석. 그다음 `sdd/99_toolchain/codemap/build_codemap.py`로 코드 목록(`code-index.md`)을 다시 만들고 커밋 전에 `--check`를 통과시킨다. 기능의 화면~DB 경로가 바뀌면 기능 지도 `sdd/01_planning/03_architecture/code-map.md`도 고친다.
- **서브에이전트(R-046)**: 영향 범위 조사는 `sdd-researcher`, 구현 뒤 규칙 리뷰는 `sdd-reviewer`, 검증 실행은 `sdd-verifier`에 맡길 수 있다(`.claude/agents/`). 세 에이전트는 보고만 하고, 계획·구현·sdd 기록·커밋은 메인 세션이 한다. 검증은 개발 DB가 하나라 한 번에 하나만 돌리고, 04_verify에는 에이전트가 보고한 판정 줄 원문만 증거로 쓴다. 위임 기준은 SKILL.md "Delegation Points".
- `docs/` 폴더를 만들지 않는다. 문서는 모두 `sdd/`에 둔다.
- 배포 환경(DEV/PROD)이 아직 없다. `05_operate`를 채우지 말고 검증 기록에 "배포하지 않음"이라고 적는다.
- 회귀 범위는 `sdd/02_plan/10_test/regression_verification.md`에서 고르고, 검증 명령은 `sdd/04_verify/10_test/README.md`를 쓴다.
- 아키텍처가 바뀌면 `runtime-architecture.md`도 갱신한다.

## 커밋·푸시
- **커밋 메시지는 제목과 본문 모두 한글**로 쓴다.
- 원격은 GitHub `elien940318/ltis-tas-wiki`, 브랜치는 `community`다. 이 저장소를 clone했다면 원격 이름은 `origin`이다(처음 작업한 PC에서는 `ltis`였음).
- 작업이 끝나면 커밋하고 푸시한다.

## 실행·검증
- 운영 이미지(R-020): `bash docker/prod/build.sh`(WAR를 밖에서 빌드해 JRE 이미지에 복사), 실행은 `docker/prod/docker-compose.yml`(앱만, DB는 밖), 확인은 `bash sdd/99_toolchain/prod/smoke.sh`. 규칙은 `sdd/01_planning/06_iac/production-image.md`.
- 실행: `docker compose --profile app up -d` → 로그 `Started TasWikiApplication`, `/actuator/health` UP → http://localhost:8080 (관리자 화면 `/app/admin`)
- 개발 계정(로컬 전용): `admin@taswiki.local`(관리자), `user@taswiki.local`, 비밀번호 `taswiki1234`
- 코드 변경 반영: `docker compose restart app` (컨테이너 안에서 Maven으로 다시 빌드한 뒤 `java -jar`). 빌드에 실패하면 앱이 뜨지 않으니 `docker compose logs app`을 확인한다. `docker/app/Dockerfile`을 바꿨으면 `docker compose --profile app build app`.
- 로컬에 JDK·Maven이 없어도 된다. 빌드와 테스트는 앱 컨테이너 이미지(Tomcat 9 + JDK 11 + Maven)로 한다: `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (검증 문서의 B1, B2, B4).
- 단위 테스트 기준선은 `sdd/04_verify/10_test/README.md`의 B4 판정 기준을 따른다(2026-12-15 89: 자바 186건·화면 167건 실행, 실패 0. PC에 `frontend/node_modules`가 있으면 `-v /src/frontend/node_modules`로 가려야 빨리 끝난다). 테스트가 실패하면 `mvn test`·`mvn package`가 실패한다. 실패를 무시하는 설정을 넣지 않는다.
- 옛 문서 변환기(`converter/`)는 앱 `mvn test`에 들어 있지 않다. 빌드·단위 테스트는 `bash sdd/99_toolchain/converter/run.sh build`(2026-11-25: `GliderToMarkdownTest` 13건), DB 확인은 같은 폴더의 `check.sh`(F20). V5보다 앞의 DB 백업을 V5 뒤에 되돌리지 않는다(`WE_GLIDER_BACKUP`이 남아 V5가 다시 실패한다).
- React 화면 빌드는 `mvn package`에 들어 있다(`frontend-maven-plugin`, 처음에는 Node·npm 패키지를 내려받아 몇 분). 자바만 고칠 때는 `.env`에 `TASWIKI_SKIP_FRONTEND=true`(`-Dskip.frontend=true`, `/app`은 404). 화면 개발은 PC의 Vite 개발 서버(`frontend/`에서 `npm ci` 뒤 `npm run dev`, http://localhost:5173/app/, 앱 컨테이너가 떠 있어야 함). Windows에서 `npm test`는 대문자 드라이브 경로(`C:\…`)에서 실행한다.
- UI 개발 도구(R-048): 저장소 `.mcp.json`의 Context7(라이브러리 최신 문서, 원격)과 Playwright MCP(PC의 Edge로 화면 조작). PC에 Node LTS가 필요하고 처음 한 번 승인한다. 설정과 이유는 `sdd/01_planning/06_iac/local-dev-environment.md` "UI 개발 도구". 빌드·테스트·검증은 Node 없이 Docker로만 한다.

## 꼭 지킬 것 (겪은 문제에서 나온 규칙)
- **코드를 지우거나 시그니처를 바꾸면** 참조 검색 범위에 `src/main`과 함께 **`src/test`도 넣고**, 단위 테스트(B4, `mvn test`)를 실행한다. 앱 컨테이너는 테스트를 생략하고 빌드해서(`-DskipTests`) 테스트가 깨져도 드러나지 않는다.
- **CRLF 파일을 sed로 고칠 때는 `sed -b`**를 쓴다. Windows Git Bash의 `sed -i`는 CRLF를 LF로 바꿔서 파일 전체가 diff에 잡힌다. 커밋 전에 줄바꿈이 바뀐 파일이 없는지 확인한다.
- **프로그램 방식 트랜잭션(`tx.getTransaction()`)은 본문을 `try/finally`로 감싸고 finally에서 `TransactionUtil.rollbackIfActive(tx, status)`를 부른다(R-040).** 커밋·롤백 없이 빠져나가면 연결이 작업 스레드에 남아 다른 사용자의 저장이 커밋되지 않는다. 새 코드는 선언 방식(`@Transactional`)을 쓴다. 앱 로그의 `트랜잭션 누수` ERROR는 이 규칙을 어긴 곳이다.
- **보안 설정은 기본 거부다(R-036).** 새 경로는 자동으로 로그인이 필요하다. 비로그인 허용은 로그인·가입·아이디 찾기(React `/app/login`·`/app/join`, 그 화면의 API `/api/account/*` 3개)와 화면 파일(`/app/assets/**`), Docker 헬스 체크용 `GET /actuator/health`뿐이다. 보안 필터 밖(`security="none"`) 경로는 없다(48)(R-041, R-015 5단계, 2026-11-26 41. 다른 actuator 끝점은 꺼져 있다). 업로드 파일(`/resource/real`, `/resource/temp`)을 `filters="none"`으로 열지 않는다. 비로그인으로 열 경로는 `applicationContext-web-security.xml`의 `/**` 규칙 위에 명시하고, 좁은 규칙을 넓은 규칙보다 먼저 둔다.
- **CSRF 보호가 켜져 있다(R-026).** GET 외 요청은 모두 토큰이 필요하다. 화면(React)은 `frontend/src/api/client.ts`가 헤더 `X-XSRF-TOKEN`을 자동으로 붙인다. **상태를 바꾸는 요청을 GET으로 만들지 않는다**(GET은 검사하지 않는다). **업로드는 fetch(XHR)로 헤더에 토큰을 넣어 보낸다**(multipart 본문의 토큰은 읽히지 않는다). 로그아웃은 POST `/logout`(React 헤더). curl은 `sdd/04_verify/10_test/README.md`의 `pc`로 토큰을 보낸다. 화면 동작은 `sdd/99_toolchain/browser/`로 확인한다.
- **공간에 딸린 데이터(공간·위키·게시판·첨부·댓글)를 다루는 경로는 `SpacePermissionService`로 권한을 검사한다(R-043).** 조회는 `requireView`, 위키 변경은 `requireEdit`, 공간 관리는 `requireManage`. 대상의 공간은 위키·글 번호로 서버가 찾고(`spaceOfWiki` 등), 폼·경로의 `spaceIdx`나 화면이 보낸 회원 번호를 믿지 않는다. 여러 공간을 가로지르는 목록 쿼리에는 `CommonSQL.viewableSpace` 조각을 넣는다. 그룹·그룹 회원은 지워도 행이 남으므로(사용 안 함) 그룹 행으로 권한을 볼 때는 `WE_GROUP_INFO`·`WE_GROUP_USER`의 `WE_USE_YN = 'Y'`를 함께 본다(R-068). 확인은 `sdd/99_toolchain/permission/`, 그룹은 `browser/run.sh groupaccess`.
- **비밀번호는 `PasswordService`(`encode`·`matches`, BCrypt)로만 만들고 비교한다(R-018).** 평문·저장 값·임시 비밀번호를 로그에 남기지 않고 세션 객체(`MemberSessionVo`)에 담지 않는다. 저장 값은 `LoginService.getLoginPassword`로 따로 읽는다. 아이디는 `PasswordService.normalizeUserId`(소문자)로 저장·조회하고 허용 문자·길이만 검사한다(형식 강제 없음, R-034). 관리자가 초기화한 회원은 `PasswordChangeRequiredInterceptor`가 `/user/password` 외를 막는다.
- **REST API(`/api/**`)는 회원 번호를 요청 값으로 받지 않고 로그인 세션(`@LoginUser`)에서 가져온다. 도메인 객체(`WeUser` 등)를 그대로 내보내지 않는다**(비밀번호 저장 값이 들어 있다. DWR이 이렇게 해서 당시의 복호화할 수 있는 암호문과 키를 노출했다, R-022). 규칙은 `sdd/01_planning/05_api/api-conventions.md`.
- **사용자가 입력한 값은 출력할 때 이스케이프한다(R-025).** React는 JSX로 넣고(아래 React 규칙), 서버가 HTML을 만들 때(오류 화면 등)는 `HtmlUtils.htmlEscape`. 저장 값은 원문 그대로 둔다. JSP 규칙(`fn:escapeXml`·`gf:js`)은 48에서 JSP와 함께 없어졌다. 규칙은 `runtime-architecture.md` "출력 이스케이프".
- **오류 화면은 `/error`(`ErrorPageController`) 하나다(R-044, 48).** 화면 요청의 예외·접근 거부는 `sendError(상태)`로 넘기고(안내 문구는 요청 속성 `message`), 원래 주소가 `/api/**`이면 JSON이다. 뷰 리졸버·JSP가 없으니 컨트롤러는 JSON·`redirect:`·직접 쓰기만 한다.
- **`ServletContext.getRealPath`를 쓰지 않는다**(실행형 WAR에서는 null). 업로드·임시 파일은 `TasWikiPaths`(데이터 폴더), 앱에 묶인 파일(React 화면 `app/`)은 클래스패스에서 읽는다(49. `src/main/webapp`은 없다, 다시 만들지 않는다). **새 `Filter` 빈은 Boot가 서블릿 필터로 자동 등록한다**(보안 체인 안에서 쓰는 필터는 `TasWikiWebConfig`처럼 자동 등록을 끈다). 규칙은 `runtime-architecture.md` "Spring Boot 구성".
- **서비스·데이터 계층은 표준 구조(R-091)다.** 컨트롤러 → `XxxSVC`(인터페이스)·`XxxSVCImpl`(`@Service`, 트랜잭션 경계, 로직 없음) → `XxxBIZ`(`@Component`, 업무 로직·권한 검사) → 테이블 이름 `WeXxxDEM`(테이블 하나의 CUD·키 조회)·업무 이름 `XxxDQM`(조회만) `@Mapper` 인터페이스 → `sql/<인터페이스 이름>.xml`(namespace = 인터페이스 전체 이름, id = 메서드 이름, `mybatis-config.xml`에 등록). 새 코드와 고치는 코드는 이 구조로 쓴다. VO·패키지·API 주소는 지금 것을 쓴다. 규칙·표준과 다른 점은 `sdd/01_planning/03_architecture/application-layering.md`, 이름·의존 방향은 `LayeringRuleTest`(B4)가 검사한다. 옛 DAO 클래스는 89에서 모두 매퍼로 바뀌었고 자체 ORM(`EntityService`)만 남았다. 옮기는 작업은 바꾸기 전과 뒤의 조회 응답을 `sdd/99_toolchain/layering/snapshot.sh`로 비교한다.
- **결과를 HashMap으로 받는 MyBatis 쿼리는 파생 테이블 컬럼에 별칭을 붙인다**(`a.col AS col`). MySQL 5.7의 `derived_merge` 때문에 키가 대문자가 되어 응답의 값이 비어 보인다(옛 JSP에서 겪음).
- curl로 한글을 보낼 때는 UTF-8로 퍼센트 인코딩한 본문을 `--data-binary @file`로 보낸다. Windows 명령줄 인자는 CP949로 넘어간다.
- 검증 명령은 `docker compose`로 실행해서 OS와 셸에 관계없이 같다. 시나리오의 curl 명령만 Git Bash 기준이다.
- **시크릿을 저장소·이미지에 넣지 않는다(R-028).** 운영 값은 `docker/prod/.env`(git 제외, 예시 `.env.example`)로 넘기고, `prod` 프로필은 빠지거나 빈 값이면 기동하지 않는다. git 이력의 옛 값(`we.active.key`·`activekey.txt`·메일 비밀번호)은 효력이 없어 이력을 다시 쓰지 않는다(2026-11-26 사용자 결정). 외부 서비스로 보내지 않는다. 메일 기능은 없다(R-033). 다시 넣지 않는다.
- **MCP 사용 규칙(R-048).** Context7에는 라이브러리 이름과 주제만 보낸다(소스 코드·시크릿·사내 주소·개인 정보를 질의에 넣지 않는다. 외부 서비스다). API 키는 저장소에 넣지 않는다. Playwright MCP는 로컬 주소(`--allowed-origins`)와 개발 계정에만 쓰고, 결과(스크린샷 등, `.playwright-mcp/`)는 개발 중 진단용이다. **검증 기록(04_verify)의 증거는 다시 실행할 수 있는 `99_toolchain` 스크립트로 남긴다.** MCP 패키지 버전은 고정하고 올릴 때도 공개 후 2주 넘은 버전을 쓴다.
- **React 화면(R-019).** 서버 호출은 `frontend/src/api/client.ts`(`api.get/post/put/del`)로만 한다(CSRF 헤더, 401·`PASSWORD_CHANGE_REQUIRED` 이동, `ApiError`). 새 API는 camelCase 이름의 전용 VO로 내보낸다. `dangerouslySetInnerHTML`은 `frontend/src/markdown/MarkdownView.tsx`에서 서버가 새니타이즈한 `html`에만 쓴다(2026-11-25 R-016, 그 밖에는 쓰지 않는다. 응답의 원문 `markdown`은 글자로만). 예외는 코드 강조(`markdown/highlight.ts`, R-070)뿐이다: 코드 글자를 `textContent`로 읽어 highlight.js가 이스케이프한 결과만 넣는다. 큰 라이브러리(CodeMirror·mermaid)는 그 화면에서만 불러온다(`React.lazy`·`import()`). 옛 주소는 남겨 `/app/...`로 이동시킨다(메뉴 `we_menu`·북마크가 옛 주소를 쓴다). npm 패키지는 정확한 버전으로 고정하고 공개 후 2주 넘은 버전만 쓰며 `package-lock.json`을 커밋한다. 보안 규칙의 `/app` 허용은 로그인 전 화면(`/app/login`·`/app/join`)과 화면 파일(`/app/assets/**`)뿐이다(2026-11-26 41 사용자 결정. 다른 화면은 로그인 필요가 기본). 로그인 전 화면은 공통 레이아웃(`/api/me`) 밖에 두고, 로그인은 서버 폼 처리(`POST /user/login`)로 보낸다.
- **마크다운 위키(R-016).** 화면에 넣는 위키 HTML은 `MarkdownRenderer`가 새니타이저(`MarkdownHtmlPolicy`, 허용 목록)를 거쳐 만든 값뿐이다. 허용 목록을 넓히면 `MarkdownRendererTest`의 XSS 사례도 늘린다. 마크다운 원문(`WE_WIKI_TEXT`)은 서버가 고치지 않고 저장한다(원문 보존). **문서 형식 컬럼 `WE_WIKI_FORMAT`과 지운 회원·시각 `WE_DEL_USER`·`WE_DEL_DATE`(V7, R-051. 삭제 자체는 원래의 `WE_USE_YN='N'` + 보호 코드 9)는 자체 ORM 엔티티(`WeWiki`)에 넣지 않는다**(ORM이 모든 컬럼을 INSERT·UPDATE해 옛 경로가 덮어씀). 매퍼(`WeWikiDEM`·`MarkdownWikiDQM`, R-091 89)에서만 다룬다(템플릿 형식 `WE_TEMPLATE_FORMAT`도 같다, V4, `WeTemplateDEM`. 읽기만 하는 목록 쿼리 `WikiListDQM`·`DashboardDQM`은 예외, 2026-11-25 34). **첨부 주소는 `/api/files/{저장 이름}` 하나**다(저장 전 올린 사람만, 저장 뒤 그 위키 조회 권한). 이미지 말고는(허용 확장자에 HTML·SWF가 있다) 화면에 바로 보이게 내려 주지 않는다(`application/octet-stream` + `attachment` + `sandbox`). 규칙은 `runtime-architecture.md` "마크다운 위키".
- **옛 문서 변환기(R-017, `converter/`).** 앱과 따로 빌드하는 jar이고 앱의 `MarkdownRenderer`·`MarkdownHtmlPolicy`·`RenderedMarkdown`·`MarkdownTooLongException` 소스를 함께 컴파일한다. 이 파일들이 다른 앱 클래스에 의존하게 만들지 않는다(변환기 빌드가 깨진다). 렌더러·새니타이저나 그 의존성(flexmark·OWASP)·옛 저장 경로를 바꾸면 `converter/pom.xml` 버전을 맞추고 F20(`sdd/99_toolchain/converter/`)을 돌린다. 변환기는 형식이 `GLIDER`인 행만 바꾸고 원문을 `WE_GLIDER_BACKUP`에 남긴다. 파생 데이터·첨부 주소는 바꾸지 않는다.
