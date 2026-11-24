# ltis-tas-wiki

사내 지식 공유용 위키 웹 애플리케이션입니다. 공간(Space) 단위로 위키 문서를 작성·수정하고, 공감·즐겨찾기·인맥 기능으로 문서와 사용자를 연결합니다.

현재 기존 코드베이스를 정리하는 리팩토링 단계이며, 이후 Docker 기반 운영을 목표로 합니다.

## 주요 기능

- **회원**: 가입 신청 후 관리자 승인으로 로그인 (메일 기능 없음, 사내 내부망 전용)
- **공간**: 공간 개설, 공개 범위(전체·그룹·구성원) 설정, 가입 신청과 초대, 게시판
- **위키**: 위키 문법 작성·수정, 리비전 관리, 태그, 첨부 파일, HTML·PDF 내보내기
- **사용자 간 기능**: 공감, 즐겨찾기(공간·위키), 관심 인맥
- **내 정보**: 프로필, 활동 내역, 즐겨찾기 목록, 공간 가입·초대 목록, 인맥
- **관리자**: 메뉴, 사용자·그룹(가입 승인, 비밀번호 초기화), 공간·위키, 접근 제어
- **초기 관리자**: 사용자가 없는 새 DB에서 앱을 시작하면 환경 변수(`TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`)로 관리자 계정 생성. 웹 인스톨러는 없음 (새 DB 준비: `sdd/01_planning/04_data/schema-management.md`)

## 기술 스택

| 구분 | 내용 |
|---|---|
| 언어 | Java 11 |
| 실행 | Spring Boot 2.7.18 실행형 WAR (`java -jar`, 내장 Tomcat 9). 헬스 체크 `/actuator/health` |
| 프레임워크 | Spring 5.3 (MVC, Security 5.7, XML 설정을 Boot가 가져옴), MyBatis 3.5, SiteMesh 2.4. 화면과 서버는 REST API(`/api/**`, JSON)로 통신 |
| 화면 | JSP, jQuery 1.7 + React 19 (`frontend/`, Vite·Mantine. 7단계부터 화면 단위로 옮기는 중, 9단계에서 JSP 제거) |
| DB | MySQL 5.7 (커넥터 8, HikariCP). 스키마 Flyway(`V1`~`V3`) |
| 설정 | `src/main/resources/application.yml` + 환경 변수(`DB_HOST`·`DB_PORT`·`DB_NAME`·`DB_USERNAME`·`DB_PASSWORD`, 데이터 폴더 `TASWIKI_DATA_DIR`) |
| 빌드 | Maven (`pom.xml`, WAR 패키징). 로컬 JDK·Maven 없이 Docker 컨테이너에서 빌드 |
| 로컬 환경 | Docker Compose (MySQL + 앱), VS Code |

## 디렉터리 구조

```
├─ pom.xml                  Maven 빌드 설정 (의존성, WAR 패키징, React 화면 빌드)
├─ src/
│   ├─ main/
│   │   ├─ java/            Java 소스 (패키지 com.ltis.taswiki, 시작 클래스 TasWikiApplication)
│   │   ├─ resources/       application.yml, Spring 설정 XML(spring/), MyBatis 매퍼 XML, 메시지, Flyway 스크립트(db/migration/)
│   │   └─ webapp/
│   │       ├─ WEB-INF/
│   │       │   └─ views/           JSP 화면
│   │       └─ resource/    JS, CSS, 이미지 (업로드 파일은 웹앱 밖 데이터 폴더)
│   └─ test/                단위 테스트 (java/, resources/)
├─ frontend/                React 화면 (Vite·TypeScript·Mantine, 주소 /app/..., 빌드 결과는 WAR에 들어감)
├─ lib/repo/                Maven Central에 없는 jar 1개 (lib/repo/README.md)
├─ docker/                  로컬 Docker 환경 (앱 이미지·실행 스크립트, 개발 계정 시드 flyway-dev/)
├─ docker-compose.yml       로컬 MySQL·앱 컨테이너 정의
├─ .vscode/                 VS Code 실행·디버깅 설정
├─ .mcp.json               Claude Code용 MCP 설정 (Context7, Playwright)
└─ sdd/                     설계·계획·구현·검증·운영 문서
```

---

## 로컬 실행 (VS Code + Docker)

Eclipse나 로컬 JDK·Maven 없이 실행할 수 있습니다. 앱 컨테이너가 Maven으로 실행형 WAR를 빌드해 `java -jar`로 띄웁니다(첫 실행 때 앱 이미지를 만들고 의존성을 내려받느라 몇 분 걸립니다). 로그에 `Started TasWikiApplication`이 나오고 http://localhost:8080/actuator/health 가 `{"status":"UP"}`이면 준비된 것입니다.

**준비물**: Docker Desktop, VS Code (디버깅하려면 VS Code 권장 확장 "Extension Pack for Java" 설치)

| 하고 싶은 것 | VS Code | 터미널 |
|---|---|---|
| 실행 (DB + 앱) | `Ctrl+Shift+B` 또는 작업 "TAS Wiki: 실행 (DB + 앱)" | `docker compose --profile app up -d` |
| 실행 + 디버거 연결 | `F5` ("TAS Wiki: 디버거 연결") | — |
| 코드 변경 반영 (Maven 재빌드, 약 30초) | 작업 "TAS Wiki: 코드 변경 반영 (앱 재시작)" | `docker compose restart app` |
| 단위 테스트 | 작업 "TAS Wiki: 단위 테스트 (mvn test)" | `docker compose --profile app run --rm --no-deps app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` |
| 로그 보기 | 작업 "TAS Wiki: 로그 보기" | `docker compose logs -f app` |
| 중지 (DB 데이터 유지) | 작업 "TAS Wiki: 중지" | `docker compose --profile app down` |
| DB 초기화 (데이터·업로드 파일 삭제) | 작업 "TAS Wiki: DB 초기화 (데이터 삭제)" | `docker compose --profile app down -v` |

작업은 `Ctrl+Shift+P` → `Tasks: Run Task`에서 고릅니다.

- 접속: http://localhost:8080
- 관리자 화면: http://localhost:8080/admin/index (관리자 계정으로 로그인한 뒤 접속. `/admin`은 없는 주소입니다)
- 개발 계정 (로컬 전용): `admin@taswiki.local`(관리자) / `user@taswiki.local`(일반 사용자), 비밀번호 `taswiki1234`
  - 계정은 DB를 처음 만들 때만 들어갑니다. 예전에 실행한 DB가 남아 있어 로그인이 안 되면 "TAS Wiki: DB 초기화" 후 다시 실행하세요.
- DB: `localhost:3306`, `root` / `pass`, DB `glider`
- 업로드 파일: Docker 볼륨 `app-data`(컨테이너 `/data`). 앱을 재시작·재빌드해도 남습니다.
- 디버거 포트: `localhost:8000` (이 PC에서만 접근 가능). 끄려면 `TASWIKI_DEBUG=false`
- 빌드 에러가 나면 앱이 시작되지 않습니다(`[taswiki] BUILD FAILED`). "TAS Wiki: 로그 보기"에서 에러 위치를 확인하세요.
- VS Code Java 확장은 `pom.xml`로 프로젝트를 불러옵니다. 처음 열 때 "Java 프로젝트 가져오기"가 끝날 때까지 기다리세요.
- `docker/app/Dockerfile`을 바꿨다면 `docker compose --profile app build app`으로 이미지를 다시 만드세요.

### 포트 충돌이 날 때

3306(MySQL), 8080(앱), 8000(디버거)을 이미 다른 프로그램이 쓰고 있으면 `port is already allocated` 같은 오류로 실행이 실패합니다. 저장소 최상위에 `.env` 파일을 만들어 포트를 바꾸세요. VS Code 작업과 터미널 명령 모두에 적용됩니다.

```
MYSQL_PORT=3307
APP_PORT=8081
DEBUG_PORT=8001
```

- 바꾸고 싶은 줄만 적으면 됩니다. 이후 접속 주소는 바꾼 포트를 씁니다(예: http://localhost:8081).
- `DEBUG_PORT`를 바꿨다면 `.vscode/launch.json`의 `"port": 8000`도 같은 값으로 바꿔야 `F5` 디버거가 연결됩니다.
- `.env`는 PC마다 다른 설정이라 git에 올라가지 않습니다(`.gitignore`).
- 어떤 프로그램이 포트를 쓰는지 확인하려면 Windows에서 `netstat -ano | findstr :8080`을 실행하세요.

### React 화면 개발

React 화면(`frontend/`, 주소 `/app/...`)은 앱을 빌드할 때 함께 빌드됩니다(처음 한 번은 Node·npm 패키지를 내려받아 몇 분 걸립니다). 화면을 고칠 때는 PC에 Node LTS를 설치하고 Vite 개발 서버를 씁니다. 저장하면 바로 반영됩니다.

```
cd frontend
npm ci
npm run dev      # http://localhost:5173/app/favorites (앱 컨테이너가 떠 있어야 합니다)
```

- API·로그인·JSP 화면 요청은 개발 서버가 앱(8080)으로 넘깁니다. `http://localhost:5173/`에서 로그인하면 됩니다.
- 자바만 고칠 때는 `.env`에 `TASWIKI_SKIP_FRONTEND=true`를 넣으면 재시작이 빨라집니다(이때 `/app` 화면은 열리지 않습니다).
- Windows에서 `npm test`는 `C:\`(대문자) 경로에서 실행하세요. 소문자 `c:\` 경로에서는 테스트 도구가 오동작합니다.

### UI 개발 도구 (선택)


Claude Code로 화면을 개발할 때 쓰는 MCP 두 개가 `.mcp.json`에 있습니다. Context7(라이브러리 최신 문서)과 Playwright MCP(Edge로 화면을 열어 확인)입니다. Playwright MCP를 쓰려면 PC에 Node LTS를 설치하세요(`winget install OpenJS.NodeJS.LTS`). 빌드·실행에는 Node가 필요 없습니다. 처음 Claude Code를 열 때 두 서버의 사용을 한 번 승인합니다.

자세한 내용: `sdd/01_planning/06_iac/local-dev-environment.md`, `sdd/03_build/06_iac/04-vscode-run.md`

---

## 개발 문서 (sdd)

설계부터 검증까지의 기록은 `sdd/`에 둡니다. 작업은 `기획 확인 → 계획 → 구현 → 구현 기록 → 검증 기록` 순서로 진행합니다.

| 폴더 | 내용 |
|---|---|
| `sdd/01_planning/` | 현재 기준 설계 (요구사항 대장, 런타임 아키텍처, 로컬 환경 등) |
| `sdd/02_plan/` | 작업별 실행 계획, 회귀 검증 기준 |
| `sdd/03_build/` | 작업별 구현 요약 |
| `sdd/04_verify/` | 작업별 검증 결과, 장애 대응 가이드, 검증 명령 모음 (`10_test/README.md`) |
| `sdd/05_operate/` | 배포·운영 기록 (배포 환경 구성 후 사용) |

먼저 읽을 문서: `sdd/01_planning/01_feature/requirements.md`(요구사항 대장: 진행·예정·완료 요구사항과 변경 이력), `sdd/02_plan/03_architecture/06-refactoring-roadmap.md`(개정 로드맵), `sdd/02_plan/03_architecture/00-refactoring-baseline.md`(리팩토링 기준선: 현재 상태, 기술 부채), `sdd/README.md`, `sdd/01_planning/03_architecture/runtime-architecture.md`

## 리팩토링 현황

| 작업 | 내용 | 기록 |
|---|---|---|
| Redis 제거 | 실시간 알림 팝업과 Redis 의존성 제거 | `sdd/*/03_architecture/01-remove-redis.md` |
| 로컬 Docker 환경 | MySQL 5.7과 앱 컨테이너, 개발 계정 시드 | `sdd/*/06_iac/02-local-mysql-container.md` |
| 알림 기능 제거 | 알림 저장·배지·목록·수신 설정 전체 제거 (테이블은 유지) | `sdd/*/01_feature/03-remove-notification.md` |
| VS Code 실행 | 실행·재시작·디버깅 작업 구성 | `sdd/*/06_iac/04-vscode-run.md` |
| 공간 목록 수정 | MySQL 5.7에서 공간 제목이 비어 보이던 문제 수정 | `sdd/*/01_feature/05-fix-space-list-title.md` |
| Maven 도입 | jar 74개를 Maven 의존성으로, 표준 디렉터리 구조, 앱 컨테이너를 Maven 빌드로 | `sdd/*/03_architecture/07-maven.md` |
| 패키지 이름 변경 | `org.gliderwiki` → `com.ltis.taswiki` | `sdd/*/03_architecture/08-rename-package.md` |
| 테스트 정리 | 테스트가 아닌 파일 삭제, 남은 테스트를 대상 패키지로, 실패 0·실패 시 빌드 중단 | `sdd/*/10_test/09-test-cleanup.md` |
| 요구사항 대장 | 요구사항을 ID로 등록하고 완료 건도 이력으로 유지 | `sdd/01_planning/01_feature/requirements.md` |
| 보안 정리 | 로그의 비밀번호·키 제거, 매퍼 `${}` 수정 | `sdd/*/09_security/10-security-cleanup.md` |
| 메일 기능 제거 | 가입 인증 메일·비밀번호 찾기·메일 설정 제거, 가입은 관리자 승인으로 | `sdd/*/01_feature/11-remove-mail.md` |
| 웹 인스톨러 제거 | 인증 없이 열리던 인스톨러 삭제, 초기 관리자는 앱 시작 때 환경 변수로 생성 | `sdd/*/06_iac/13-remove-web-installer.md` |
| DWR 제거 | DWR 원격 호출을 REST API로 바꿈(회원 비밀번호 정보 노출 차단), API 규칙 | `sdd/*/05_api/15-remove-dwr.md` |
| 보안 설정 기본 거부 | 목록에 없는 경로는 로그인 필요, 거부 시 403 | `sdd/*/09_security/16-default-deny.md` |
| 트랜잭션 누수 수정 | 오류 때 트랜잭션을 정리하지 않아 다른 사용자의 저장이 유실되던 문제 | `sdd/*/03_architecture/17-transaction-leak.md` |
| 비로그인 조회 차단 | 로그인·가입·아이디 찾기만 비로그인 허용 | `sdd/*/09_security/18-guest-read-block.md` |
| XSS 최소 조치 | 사용자가 입력한 짧은 문자열의 출력 이스케이프 | `sdd/*/09_security/19-xss-minimum.md` |
| 원격 패치 기능 제거 | 외부 서버에서 파일을 받아 설치하던 관리자 화면과 업체 서버용 REST 삭제 | `sdd/*/01_feature/20-remove-remote-patch.md` |
| Java 11 + Spring 5.3 | Tomcat 9, Spring Security 5.7, MyBatis 3.5, Jackson 2 (XML 설정 유지) | `sdd/*/03_architecture/21-spring5-java11.md` |
| CSRF 보호 | 모든 GET 외 요청에 토큰(쿠키 `XSRF-TOKEN`), GET으로 상태를 바꾸던 5곳과 로그아웃을 POST로 | `sdd/*/09_security/22-csrf.md` |
| 공간 권한 서버 검사 | 공간 조회·수정·관리 권한을 서버가 판정, 목록에서 볼 수 없는 공간 거르기, 글·댓글 작성자 확인 | `sdd/*/09_security/23-space-permission.md` |
| Spring Boot 2.7.18 | 실행형 WAR·내장 Tomcat, `application.yml`·환경 변수, HikariCP·커넥터 8, logback, 헬스 체크, 업로드 파일을 데이터 폴더(볼륨)로, Flyway 스키마 관리, 화면 오류 응답 정리(Docker에서 404로 보이던 문제) | `sdd/*/03_architecture/24-spring-boot.md` |
| 비밀번호 BCrypt·자체 계정 | 비밀번호를 복호화할 수 없는 BCrypt로(기존 값 일괄 변환), 자동 로그인 쿠키 위조 차단, 이메일이 아닌 아이디 허용, 관리자 비밀번호 초기화와 첫 로그인 변경 | `sdd/*/09_security/27-bcrypt-account.md` |
| React 화면 기반 | React 화면을 앱에 묶어 빌드·배포(같은 출처, 세션·CSRF 그대로), Vite 개발 서버, 첫 화면 "내 즐겨찾기"(권한 잃은 공간이 보이던 문제도 수정) | `sdd/*/03_architecture/29-react-foundation.md` |
| UI 개발 도구 | Context7·Playwright MCP 등록, 화면 개발용 로컬 Node (빌드·검증은 Docker 그대로) | `sdd/*/06_iac/28-ui-dev-mcp.md` |
| 마크다운 엔진 (진행 중) | 서버 마크다운 렌더링(GFM·알림 블록·각주, Mermaid는 화면에서)과 HTML 새니타이저, 문서 형식(옛 태그 / 마크다운), 미리보기·조회·작성·수정 API(리비전 충돌 409) | `sdd/*/01_feature/30-markdown-engine.md` |
| 마크다운 위키 화면 (진행 중) | React 보기·작성·수정: CodeMirror 6 편집기·툴바·미리보기, Mermaid 다이어그램, 댓글·즐겨찾기, 새 문서는 마크다운, 잠긴 문서 수정 서버 차단 | `sdd/*/02_screen/31-markdown-wiki-screens.md` |

**예정**: 마크다운 문서의 리비전·템플릿·내보내기·첨부 → 기존 문서 변환기 → (미정) 외부 계정 연동 → 나머지 화면 React 전환·JSP 제거 → 시크릿 분리·운영용 Docker 이미지 → MySQL 8 (상세와 이유: `sdd/02_plan/03_architecture/06-refactoring-roadmap.md`)

## 알려진 제약

- DB 스키마는 앱이 기동할 때 Flyway가 만들고 바꿉니다(2026-11-24). Flyway 이전에 만든 DB는 변경 SQL 2개(알람 메뉴 숨김, 승인 회원 기본 그룹)를 적용한 상태여야 기준선(V1)으로 인식됩니다. 지운 SQL은 git 이력에 있습니다(`sdd/01_planning/04_data/schema-management.md`).
- 2026-11-24 이전에 올린 첨부·프로필 이미지는 웹앱 폴더에 있어서 재배포 때 지워졌습니다(DB 행만 남아 이미지가 보이지 않을 수 있음).
- 암호화 키 같은 시크릿이 저장소의 설정 파일(`config.properties`)에 들어 있습니다(메일 계정은 파일에서는 지웠지만 git 이력에 남아 있음). 분리 작업 전까지 외부에 공개하지 마세요.
- 비밀번호 찾기(메일) 기능은 없습니다. 비밀번호를 잊으면 관리자가 회원 관리에서 초기화하고, 회원은 임시 비밀번호로 로그인해 바로 새 비밀번호로 바꿉니다.
- 그 밖의 기술 부채는 `sdd/01_planning/03_architecture/runtime-architecture.md`의 "알려진 기술 부채"를 참고하세요.

## 라이선스

GPL-3.0. 전문은 `license.txt`를 참고하세요.
