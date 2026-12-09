# 로컬 개발 환경 (Docker)

최종 갱신: 2026-11-24 (React 화면 빌드·Vite 개발 서버: `02_plan/03_architecture/29-react-foundation.md`. UI 개발 도구 Context7·Playwright MCP와 PC의 Node: `02_plan/06_iac/28-ui-dev-mcp.md`. Flyway로 스키마·개발 계정 생성, initdb 제거: `02_plan/03_architecture/24-spring-boot.md` 5-3. Spring Boot 실행형 WAR·데이터 볼륨: `02_plan/03_architecture/24-spring-boot.md`. 웹 인스톨러 제거: `02_plan/06_iac/13-remove-web-installer.md`. 처음: `02_plan/06_iac/02-local-mysql-container.md`, 앱 컨테이너 Maven 빌드: `02_plan/03_architecture/07-maven.md`)

## 목표
- 누구나 같은 DB 상태에서 개발하고 검증할 수 있게 한다. 명령 하나로 DB를 초기화하고 다시 만들 수 있어야 한다.
- 화면·성능 시험용 대량 데이터는 `sdd/99_toolchain/testdata/run.sh`로 만든다(2026-11-27 R-053, 공간 20·위키 700·게시글 300, 먼저 백업).
- 이번 범위는 "로컬 개발·검증용"이다. 운영용 Docker 이미지(JRE 11 + 실행형 WAR, 앱만, `docker/prod`)는 2026-11-26 51에서 만들었다: `production-image.md`. 개발 이미지(`docker/app`)를 운영에 쓰지 않는다.

## 구성
```
docker-compose.yml
 ├─ mysql  (기본)        MySQL 5.7, 호스트 포트 3306, 빈 DB glider (스키마는 앱이 만든다)
 └─ app    (profile: app) JDK 11 + Maven (docker/app/Dockerfile, 베이스 tomcat:9.0-jdk11-temurin), 호스트 포트 8080
      └─ 소스를 읽기 전용으로 마운트 → 컨테이너 안에서 mvn clean package(테스트 생략) → java -jar ltis-tas-wiki.war (Spring Boot, 내장 Tomcat)
         기동할 때 Flyway 적용 (SPRING_FLYWAY_LOCATIONS)
           classpath:db/migration         V1__baseline.sql (스키마 + 기본 데이터)
           filesystem:/src/docker/flyway-dev  R__dev_seed.sql (개발 계정, 관리자를 1번 사용자로)
         DB 호스트는 환경 변수 DB_HOST=mysql (application.yml)
         Maven 로컬 저장소는 named volume m2-cache에 캐시
         업로드·임시 파일·방문 기록은 named volume app-data(/data, TASWIKI_DATA_DIR)
         healthcheck: /actuator/health (start_period 180s)
```

## 설계 결정
| 항목 | 결정 | 이유 |
|---|---|---|
| MySQL 버전 | 5.7 | 커넥터가 5.1.21이라 MySQL 8의 기본 인증 방식(`caching_sha2_password`)을 지원하지 않음 |
| 문자셋 | `character-set-server=utf8`, `collation-server=utf8_general_ci` | 원본 인스톨러(R-023에서 제거)가 utf8이나 euckr만 지원했음. utf8용 DDL을 그대로 쓸 수 있음 |
| `--skip-character-set-client-handshake` | 필수 | mysql 클라이언트(백업 되돌리기 등)의 기본값이 latin1이라, `SET NAMES`가 없는 SQL의 한글이 이중 인코딩됨(2026-11-24 전에는 initdb가 이 문제를 겪었다). conf.d에 클라이언트 설정 파일을 두는 방법은 Windows 바인드 마운트에서 MySQL이 "world-writable"이라며 무시해서 쓸 수 없음 |
| `sql-mode=NO_ENGINE_SUBSTITUTION` | 적용 | 5.7 기본값(STRICT, ONLY_FULL_GROUP_BY)은 2012년 무렵의 레거시 쿼리와 맞지 않을 수 있어 5.5 시절 동작에 맞춤 |
| `lower_case_table_names=1` | 필수 | DDL은 대문자(`WE_USER`), 매퍼 SQL은 소문자(`we_user`)를 씀. 리눅스 MySQL은 테이블 이름의 대소문자를 구분함 |
| 스키마 초기화 | 앱이 기동할 때 Flyway로(2026-11-24, R-039. 전에는 MySQL initdb) | 운영과 같은 경로(`01_planning/04_data/schema-management.md`)로 스키마를 만든다. MySQL 컨테이너에는 SQL을 마운트하지 않는다. 그래서 `docker compose up -d mysql`만으로는 테이블이 없고, 앱을 한 번 띄워야 생긴다 |
| 개발 계정 시드 | `docker/flyway-dev/R__dev_seed.sql`을 compose의 `SPRING_FLYWAY_LOCATIONS`로만 더함 | WAR에 넣지 않고, 기본 프로필(`local`)만으로는 생기지 않게 해서 알려진 비밀번호 계정이 운영 DB에 들어가지 않게 한다. 개발 계정 없이 띄우려면 `SPRING_FLYWAY_LOCATIONS=classpath:db/migration` |
| 관리자 계정 | 개발 계정 시드가 1번 사용자로 만듦. 앱의 초기 관리자 자동 생성(`TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`)은 사용자가 있으면 동작하지 않음 | 웹 인스톨러는 2026-11-23 제거(R-023). 사용자가 없는 DB를 시험할 때만 두 환경 변수를 주고 `docker compose --profile app up -d app` |
| 접속 정보 | `root` / `pass`, DB `glider` | `application.yml`의 기본값(`127.0.0.1:3306`)과 같게. 앱 컨테이너는 `DB_HOST`만 바꾼다(2026-11-24, `jdbc.properties`와 `sed`는 지움). **로컬 전용** |
| 데이터 폴더 | 볼륨 `app-data`를 `/data`에 (`TASWIKI_DATA_DIR`) | 앱을 다시 빌드·재시작해도 업로드 파일이 남는다(R-030). `down -v`로 DB와 함께 지워진다 |
| 앱 컨테이너 | 선택 사항(`--profile app`) | IDE에서 실행해도 되고, JDK 없이 컨테이너로 실행해도 됨 |
| 앱 컨테이너 빌드 | `tomcat:9.0-jdk11-temurin`에 Maven을 더한 로컬 이미지(`docker/app/Dockerfile`). 빌드 출력은 컨테이너 안(`/tmp/target`) | 소스 마운트가 읽기 전용이라 저장소에 `target/`을 만들지 않는다. 운영 이미지는 로드맵 10단계에서 따로 만든다 |

## 개발 계정 (로컬 전용, `docker/flyway-dev/R__dev_seed.sql`)
| 아이디 | 비밀번호 | 등급 | 용도 |
|---|---|---|---|
| `admin@taswiki.local` | `taswiki1234` | 9 (관리자) | 관리자 기능 |
| `user@taswiki.local` | `taswiki1234` | 1 | 다른 사용자 역할 (공감, 인맥 추가, 공간 가입 등 사용자 간 기능 확인) |

- 비밀번호는 BCrypt 저장 값으로 시드에 들어 있다(R-018, 2026-11-24). Flyway 이전부터 있던 개발 DB의 계정은 `V2__bcrypt_passwords`가 같은 비밀번호로 변환했다.
- 아이디는 이메일이 아니어도 된다(영문·숫자·`. _ - @` 4~50자, 예: `meta_kcg_01`, R-034).
- 자동 로그인 쿠키 키는 `.env`의 `TASWIKI_REMEMBER_ME_KEY`(32자 이상)로 줄 수 있다. 비우면 앱을 다시 시작할 때 자동 로그인이 풀린다.
- 앞단 프록시(리버스 프록시·로드 밸런서) 뒤에서 운영하면 `TASWIKI_FORWARD_HEADERS=native`로 켠다(2026-11-26 46). 그래야 접근 제어(IP 차단)와 로그가 실제 접속 주소를 본다. 믿을 프록시는 Tomcat 기본값(사설·루프백 대역)이고, 다르면 `SERVER_TOMCAT_REMOTEIP_INTERNAL_PROXIES`(정규식)로 정한다. 로컬 개발(직접 접속)은 기본값 `none` 그대로.

## IDE (VS Code)
- Eclipse 없이 VS Code로 실행·디버깅한다(`04-vscode-run`). 로컬 JDK는 필요 없다.
- `.vscode/tasks.json`의 작업이 docker compose를 실행한다. `launch.json`은 앱 컨테이너 JVM의 JDWP 포트(`127.0.0.1:8000`)에 디버거를 붙인다.
- 앱 컨테이너는 기본으로 디버그 모드(`TASWIKI_DEBUG=true`)로 뜬다. 빌드에 실패하면 앱을 시작하지 않는다.
- VS Code Java 확장과 Eclipse·IntelliJ 모두 `pom.xml`로 프로젝트를 불러온다. IDE에서 직접 실행하려면 `docker compose up -d mysql`로 DB만 띄우고 `TasWikiApplication`을 실행한다(DB 기본값 `127.0.0.1:3306`, 데이터 폴더 기본 `./data`). 빈 DB에 개발 계정까지 만들려면 환경 변수 `SPRING_FLYWAY_LOCATIONS=classpath:db/migration,filesystem:docker/flyway-dev`를 준다.

## React 화면 (R-019, 2026-11-24)
- 앱 컨테이너의 빌드(`mvn clean package`)에 React 화면 빌드가 들어 있다(`frontend-maven-plugin`, Node 26.13.1). 처음에는 Node와 npm 패키지를 내려받아 몇 분 걸리고, 이후에는 볼륨 `m2-cache`의 캐시를 쓴다(`npm ci` + 빌드 수십 초). 앱 이미지(`docker/app/Dockerfile`)에 Node 26이 쓰는 `libatomic1`을 넣었다(2026-11-24, 이미지를 다시 만들어야 함: `docker compose --profile app build app` 뒤 `up -d`).
- 자바만 고칠 때는 `.env`에 `TASWIKI_SKIP_FRONTEND=true`를 두면 재시작할 때 화면 빌드를 건너뛴다(이때 `/app`은 404).
- 로그인 화면 안내 문구 아래에 개발용 시험 계정·비밀번호 목록이 보인다(R-076, 누르면 로그인 칸에 채움). 목록은 `docker/app/dev-login-accounts.json`이고 계정을 늘리면 이 파일도 고친다(재시작 없이 다음 요청부터). 끄려면 `.env`에 `TASWIKI_DEV_LOGIN_ACCOUNTS=` 뒤 `docker compose --profile app up -d app`.
- 화면 개발은 PC의 **Vite 개발 서버**로 한다(앱은 컨테이너로 떠 있어야 함):
  ```
  cd frontend
  npm ci            # 처음 한 번, package-lock.json 그대로
  npm run dev       # http://localhost:5173/app/ (저장하면 바로 반영)
  ```
  `/app` 밖의 요청(API, 로그인, JSP 화면)은 모두 `http://localhost:8080`으로 넘어간다(포트를 바꿨으면 `TASWIKI_APP_URL`). `http://localhost:5173/`에서 로그인하면(또는 8080에서 로그인해 둔 쿠키로) 그대로 쓸 수 있다. 쿠키가 포트를 가리지 않아 CSRF·세션이 같게 동작한다.
- 타입 검사·테스트: `npm run typecheck`, `npm test`(Vitest). **Windows에서는 드라이브 문자가 대문자인 경로에서 실행한다**(PowerShell `Set-Location C:\workspace\ltis-tas-wiki\frontend`). VS Code 터미널처럼 `c:\...`(소문자)에서 실행하면 Vitest가 모듈을 두 번 읽어 `Vitest failed to find the current suite`·`Cannot read properties of undefined (reading 'config')`로 모든 테스트가 실패한다(2026-11-24 겪음). 컨테이너(Linux)의 `mvn test`는 해당 없음.
- npm 패키지는 정확한 버전으로 고정하고 공개 후 2주 넘은 버전만 쓴다. 올리면 `package-lock.json`을 함께 커밋한다.

## UI 개발 도구 (R-048, 2026-11-24)

빌드·단위 테스트·검증은 지금처럼 Docker로만 한다. PC의 Node는 **개발 서버(7단계 Vite)와 MCP 전용**이다. Node가 없는 PC에서도 빌드·검증은 그대로 된다.

| 항목 | 설정 | 이유 |
|---|---|---|
| Node | PC에 LTS 설치(`winget install OpenJS.NodeJS.LTS`, 2026-11-24 v26.13.1) | Playwright MCP와 Vite 개발 서버를 PC에서 띄운다(창이 보이는 브라우저, Windows에서 Docker 마운트의 파일 변경 감지 문제 없음, `localhost` 그대로). 7단계에서 `frontend-maven-plugin`의 Node를 같은 메이저로 고정한다 |
| Context7 | `.mcp.json` `context7`: 원격 HTTP `https://mcp.context7.com/mcp`, 키 없음 | React·Vite·UI 라이브러리의 최신 문서. 로컬 프로세스가 필요 없다. 키 없이 동작한다(한도가 낮음. 필요하면 사용자 범위에 키, 저장소에는 넣지 않음) |
| Playwright MCP | `.mcp.json` `playwright`: `cmd /c npx -y @playwright/mcp@0.0.84 --browser msedge --isolated --allowed-origins http://localhost:8080;http://localhost:5173 --output-dir .playwright-mcp` | Windows 11 기본 Edge(브라우저 내려받기 없음), 프로필을 디스크에 남기지 않음(평소 브라우저와 분리), 앱(8080)·Vite(5173)만 허용, 결과물은 git에서 제외한 `.playwright-mcp/`. 버전 고정 |

- 프로젝트 범위 MCP라서 PC마다 한 번 승인한다(`claude mcp list`에 `Pending approval`이면 승인 전). 방법: 저장소 폴더에서 `claude`를 처음 실행할 때 뜨는 창, 세션 안의 `/mcp`, 또는 `.claude/settings.local.json`(PC별, git 제외)에 `"enabledMcpjsonServers": ["context7", "playwright"]`.
- **Context7 API 키**(선택, 요청 한도를 늘림)는 저장소에 넣지 않고 **사용자 범위에 같은 이름·같은 주소로, 키는 헤더로** 등록한다. 같은 이름의 사용자 범위 설정이 `.mcp.json`보다 우선하고, 키가 없는 PC는 `.mcp.json`을 그대로 쓴다.
  `claude mcp add --scope user --transport http context7 https://mcp.context7.com/mcp --header "CONTEXT7_API_KEY: <키>"`
  로컬 `npx @upstash/context7-mcp --api-key <키>` 방식은 쓰지 않는다. 키가 명령 인자라 `claude mcp list` 출력과 프로세스 목록에 보이고, 주소가 달라 "defined in multiple scopes with different endpoints" 경고가 난다(2026-11-24 겪음).
- `.mcp.json`은 Windows용(`cmd /c`)이다. macOS·Linux에서는 같은 인자로 `command`를 `npx`로 바꿔 사용자 범위(`claude mcp add --scope user`)에 추가한다.
- 규칙(CLAUDE.md "꼭 지킬 것"): Context7에는 라이브러리 이름·주제만 보낸다. Playwright MCP는 로컬 주소·개발 계정에만 쓰고, 결과는 진단용이다. 검증 증거는 `99_toolchain/browser` 같은 다시 실행할 수 있는 스크립트로 남긴다.

## 제약
- 앱 컨테이너는 개발과 검증 용도로만 쓴다(운영용 이미지는 10단계). 실행 중에 설정 파일을 쓰는 곳은 없다. 업로드 파일은 볼륨 `app-data`에 남는다(2026-11-24 전에는 웹앱 폴더에 저장되어 재시작마다 사라졌다).
- 메일 기능은 없다(2026-11-23 R-033에서 제거).
