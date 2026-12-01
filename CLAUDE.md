# CLAUDE.md

이 저장소에서 작업하는 Claude를 위한 지침이다. 어느 PC에서 작업하든 이 규칙을 따른다.

## 언어
- **처리 과정도 반드시 한글로 쓴다**(2026-11-25 사용자 요구). 최종 답변뿐 아니라 도구 호출 사이의 진행 설명, 상태 알림, 대기 안내, 도구 호출의 설명(`description`), 서브에이전트에게 주는 지시와 보고 요청까지 모두 한글이다. 코드 식별자·명령·경로·로그 원문·라이브러리 이름 같은 기술 용어만 원래 표기로 둔다.

## 프로젝트
- 사내 위키 웹앱(ltis-tas-wiki). GPL-3.0 원본 코드베이스를 리팩토링하는 중이다. **최종 목표는 Docker 기반 운영**이다. 같은 결과라면 Docker 운영에 유리한 쪽을 고른다.
- 스택: Java 11, Spring Boot 2.7.18 실행형 WAR(내장 Tomcat 9. 외장 Tomcat 배포도 유지, 2026-11-26 49 사용자 결정) + Spring 5.3 / Spring Security 5.7 (XML 설정을 `@ImportResource`로 가져옴, `src/main/resources/spring`), MyBatis 3.5, REST API(`/api/**`, 규칙은 `sdd/01_planning/05_api/api-conventions.md`) + React 화면(`frontend/`, 주소 `/app/**`, 7단계부터 화면 단위로 옮김. JSP·SiteMesh·jQuery는 2026-11-26 48에서 모두 지움. Vite·TypeScript·React Router·TanStack Query·Mantine. 앱에 묶어 같은 출처로 내려 준다), 위키 본문은 마크다운(`MARKDOWN`, 8단계부터, flexmark + OWASP 새니타이저). 옛 자체 태그(`GLIDER`) 문서는 변환기로 바꾸며 앱은 원문만 보여 준다(47), MySQL 5.7(커넥터 8, HikariCP). 스키마는 Flyway 7.15(`src/main/resources/db/migration`, 기동할 때 적용. 바꾸는 규칙은 C5-03). 설정은 `application.yml`과 환경 변수(`DB_*`, `TASWIKI_DATA_DIR`), 업로드 파일은 데이터 폴더(Docker 볼륨 `app-data`). 빌드는 Maven(`pom.xml`, 표준 디렉터리 `src/main/java`·`src/main/resources`·`src/main/webapp`·`src/test`). 의존성은 모두 Maven Central에서 받는다(저장소에 jar를 넣지 않는다. `lib/repo`의 flexjson은 48에서 지움). Java 패키지는 `com.ltis.taswiki`(원본 `org.gliderwiki`).
- 목표 스택(로드맵): Maven, Java 11 + Spring Boot 2.7.18, Spring Security 5(BCrypt), React SPA(REST API), 마크다운 위키, MySQL 8.
- **작업을 시작하기 전에 먼저 읽는다**: `sdd/01_planning/01_feature/requirements.md`(요구사항 대장: 진행·예정·완료와 변경 이력), `sdd/02_plan/03_architecture/06-refactoring-roadmap.md`(개정 로드맵, 단계 순서와 이유), `sdd/02_plan/03_architecture/00-refactoring-baseline.md`(기준선: 현재 상태, 기술 부채). 아키텍처는 `sdd/01_planning/03_architecture/runtime-architecture.md`
- 로드맵 단계를 시작할 때는 06 문서 7장 "미결 사항" 중 해당 단계 항목을 먼저 사용자에게 확인한다.

## 작업 방식 (sdd)
- **새 요구사항은 작업 전에 `sdd/01_planning/01_feature/requirements.md`에 `R-NNN`으로 등록한다.** 작업 문서 헤더에 요구사항 ID를 적고, 끝나면 대장의 상태(완료)와 변경 이력을 갱신한다. 끝난 요구사항도 지우지 않는다(대장이 처리 이력이다).
- 개발 작업은 `.claude/skills/sdd/SKILL.md` 순서를 따른다: 기획 확인(`sdd/01_planning`) → 계획(`sdd/02_plan/<section>/NN-<topic>.md`) → 구현 → 구현 기록(`sdd/03_build`) → 검증 기록(`sdd/04_verify`) → 커밋·푸시.
- 같은 작업은 02_plan, 03_build, 04_verify에서 같은 섹션, 같은 파일 이름을 쓴다. **번호는 섹션과 상관없는 sdd 전체 일련번호**이고 다음 번호는 작업 목록 `sdd/02_plan/README.md` 맨 위에 있다. 섹션은 작업이 주로 바꾸는 대상 하나로 고른다. 규칙은 `sdd/README.md` "문서 체계"(R-047).
- **작업 기록(`NN-<topic>.md`)은 작업이 끝난 시점의 기록이다. 끝난 뒤 본문을 고치지 않는다.** 지금 상태는 `01_planning`에 둔다. 뒤 작업이 앞 작업의 결과를 바꾸면 앞 작업의 02_plan·03_build 헤더에 `| 이후 변경 | NN-topic(무엇) |` 행을 추가한다.
- **완료 기준은 수용조건(AC)마다 ID를 붙이고 AC별로 판정한다(R-059, 61번 작업부터).** 02_plan `## 완료 기준`에 `| AC | 수용조건 | 확인 방법 |` 표(`R-NNN-ACn`, 요구사항 안에서 일련번호, 다시 쓰지 않음)를 두고, 04_verify `## AC 판정`에 AC마다 판정(`통과`·`실패`·`미구현`·`제외`)과 증거를 적는다. 완료 작업에 실패·미구현이 없어야 한다. 규칙은 `sdd/README.md` "수용조건(AC) ID", 검사는 `build_index.py --check`.
- 작업 문서를 만들거나 헤더를 고치면 `sdd/99_toolchain/tasks/build_index.py`로 작업 목록을 다시 만들고, 커밋 전에 `--check`를 통과시킨다(명령은 그 폴더의 README).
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
- 단위 테스트 기준선은 `sdd/04_verify/10_test/README.md`의 B4 판정 기준을 따른다(2026-11-27 60: 자바 154건·화면 112건 실행, 실패 0). 테스트가 실패하면 `mvn test`·`mvn package`가 실패한다. 실패를 무시하는 설정을 넣지 않는다.
- 옛 문서 변환기(`converter/`)는 앱 `mvn test`에 들어 있지 않다. 빌드·단위 테스트는 `bash sdd/99_toolchain/converter/run.sh build`(2026-11-25: `GliderToMarkdownTest` 13건), DB 확인은 같은 폴더의 `check.sh`(F20). V5보다 앞의 DB 백업을 V5 뒤에 되돌리지 않는다(`WE_GLIDER_BACKUP`이 남아 V5가 다시 실패한다).
- React 화면 빌드는 `mvn package`에 들어 있다(`frontend-maven-plugin`, 처음에는 Node·npm 패키지를 내려받아 몇 분). 자바만 고칠 때는 `.env`에 `TASWIKI_SKIP_FRONTEND=true`(`-Dskip.frontend=true`, `/app`은 404). 화면 개발은 PC의 Vite 개발 서버(`frontend/`에서 `npm ci` 뒤 `npm run dev`, http://localhost:5173/app/, 앱 컨테이너가 떠 있어야 함). Windows에서 `npm test`는 대문자 드라이브 경로(`C:\…`)에서 실행한다.
- UI 개발 도구(R-048): 저장소 `.mcp.json`의 Context7(라이브러리 최신 문서, 원격)과 Playwright MCP(PC의 Edge로 화면 조작). PC에 Node LTS가 필요하고 처음 한 번 승인한다. 설정과 이유는 `sdd/01_planning/06_iac/local-dev-environment.md` "UI 개발 도구". 빌드·테스트·검증은 Node 없이 Docker로만 한다.

## 꼭 지킬 것 (컨텍스트 팩, R-060)
겪은 문제에서 나온 규칙이다. 항목별 파일 `sdd/01_planning/00_context/`에 규칙 ID(`C2-01` 등)를 붙여 두고 아래 줄로 가져온다. 리뷰·기록에서는 이 ID로 가리킨다. 색인·상태(승인·초안)·바꾸는 절차는 그 폴더의 `README.md`다. 규칙을 바꿀 때는 이 파일이 아니라 그 파일을 고친다.
- C1 아키텍처는 `sdd/01_planning/03_architecture/runtime-architecture.md`를 본다.
- C7 레퍼런스 구현(`sdd/01_planning/00_context/C7-reference-impl.md`, 공간 게시판 한 벌)은 새 화면·API를 만들 때 읽는다.

@sdd/01_planning/00_context/C2-code-convention.md

@sdd/01_planning/00_context/C3-common-modules.md

@sdd/01_planning/00_context/C4-response-errors.md

@sdd/01_planning/00_context/C5-data-convention.md

@sdd/01_planning/00_context/C6-nfr-security.md

@sdd/01_planning/00_context/C8-actors-boundary.md
