# 설정·환경 변수 목록

최종 갱신: 2026-12-09 (R-076 `02_plan/02_screen/75-dev-login-accounts.md`, 처음 R-073 `02_plan/03_architecture/72-maintenance-docs.md`)

- 설정은 `src/main/resources/application.yml` 한 파일이다. 값은 환경 변수로 덮어쓴다. 프로필은 `local`(기본, 개발)과 `prod`(운영 이미지가 켬)다.
- 운영 값은 `docker/prod/.env`(저장소에 올리지 않음, 예시 `docker/prod/.env.example`)로 넘긴다. 시크릿을 저장소·이미지에 넣지 않는다(R-028).
- XML 설정(`src/main/resources/spring/**`)은 빈 구성이다. 운영 중 바꿀 값은 없다.

## 1. 환경 변수

| 이름 | 기본값(local) | prod | 뜻 |
|---|---|---|---|
| `DB_HOST` | `127.0.0.1` | **필수** | MySQL 주소 |
| `DB_PORT` | `3306` | 선택 | MySQL 포트 |
| `DB_NAME` | `glider` | 선택 | DB 이름(원본 그대로, R-032) |
| `DB_USERNAME` | `root` | **필수** | DB 계정. 운영은 이 DB에만 권한이 있는 계정 |
| `DB_PASSWORD` | `pass` | **필수** | DB 비밀번호. 개발 기본값은 로컬 전용 |
| `TASWIKI_REMEMBER_ME_KEY` | (비면 기동마다 무작위) | **필수, 32자 이상** | 자동 로그인 쿠키 서명 키. 바꾸면 모든 자동 로그인이 풀린다 |
| `TASWIKI_DATA_DIR` | `./data` | 이미지가 `/data`로 정함 | 업로드·임시 파일·방문 수를 두는 데이터 폴더(볼륨) |
| `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD` | 없음 | 처음만 | 회원이 한 명도 없는 DB에서 처음 기동할 때 1번 관리자(등급 9)를 만든다. 만든 뒤 비운다 |
| `TASWIKI_FORWARD_HEADERS` | `none` | 선택 | 앞단 프록시 뒤면 `native`. 믿을 프록시(사설·루프백 대역)의 `X-Forwarded-For`를 접속 주소로 쓴다. 접근 제어(IP 차단) 판정에 영향 |
| `SPRING_PROFILES_ACTIVE` | `local` | 이미지가 `prod`로 정함 | 프로필 |
| `JAVA_OPTS` | — | 선택(이미지 기본 `-XX:MaxRAMPercentage=75`) | JVM 옵션 |
| `TASWIKI_IMAGE`·`APP_PORT` | — | 운영 compose | 실행할 이미지 태그, 호스트 포트 |
| `TZ` | — | 이미지가 `Asia/Seoul` | 시간대(DB 접속 URL도 `serverTimezone=Asia/Seoul`) |
| `TASWIKI_SKIP_FRONTEND` | — | 개발 전용 | `true`면 Maven 빌드에서 React 화면 빌드를 건너뛴다(`/app`은 404) |
| `TASWIKI_DEV_LOGIN_ACCOUNTS` | 없음(개발 compose는 `/src/docker/app/dev-login-accounts.json`) | 개발 전용 | 로그인 화면에 보여 줄 시험 계정·비밀번호 JSON 파일(R-076). 비우면 보이지 않는다. `prod` 프로필은 값이 있어도 무시한다 |

- `prod`에서 필수 값이 없거나 비면 앱이 기동하지 않는다. `application.yml`의 기본값 없는 자리 표시자와 `ProdConfigCheck`(빈 값, 32자 미만 키)가 막는다. 메시지에는 이름만 나온다.
- Spring Boot의 표준 환경 변수(예: `SPRING_DATASOURCE_URL`)로도 덮어쓸 수 있다. 위 이름을 쓰는 것을 권한다.

## 2. `application.yml`의 고정 값 (바꿀 일이 드묾)

| 키 | 값 | 뜻 |
|---|---|---|
| `spring.datasource.url` 파라미터 | `zeroDateTimeBehavior=CONVERT_TO_NULL&useSSL=false&characterEncoding=UTF-8&serverTimezone=Asia/Seoul&sendFractionalSeconds=false` | 커넥터 8·옛 데이터(0000-00-00 날짜)에 맞춘 값. 사내 DB가 SSL을 요구하면 `useSSL`을 고친다 |
| `spring.datasource.hikari.maximum-pool-size` | 20 | DB 연결 수 |
| `spring.flyway.*` | `baseline-on-migrate: true`, `baseline-version: 1`, `clean-disabled: true` | Flyway 이전에 만든 DB는 V1을 적용한 것으로 표시. clean(전체 삭제)은 막음 |
| `spring.security.filter.dispatcher-types` | `request` | 보안 필터는 화면 요청에만(오류 포워드는 다시 검사하지 않음) |
| `server.port` | 8080 | 내장 Tomcat 포트(외장 Tomcat은 그쪽 `server.xml`) |
| `server.servlet.session.tracking-modes` | `cookie` | 주소에 `;jsessionid`를 붙이지 않음 |
| `server.servlet.register-default-servlet` | `false` | 기본 서블릿을 쓰지 않음(화면 파일은 클래스패스에서) |
| `management.endpoints` | `health`만 | 다른 actuator 끝점은 꺼져 있다. 비로그인 허용은 `GET /actuator/health`뿐 |
| `logging.level.com.ltis.taswiki` | local `info`, prod `warn` | prod는 앱 로그가 WARN 이상만 |

## 3. 앱 밖에서 정하는 것
| 대상 | 위치 | 비고 |
|---|---|---|
| 보안 경로 규칙(누가 어떤 주소에) | `src/main/resources/spring/security/applicationContext-web-security.xml` | 기본 거부(R-036). 바꾸면 `09_security/permission-matrix.md`도 |
| DB 스키마 | `src/main/resources/db/migration/V*.sql` | `04_data/schema-management.md` |
| 헤더 메뉴·접근 제어 | DB(`WE_MENU`·`WE_ACCESS`), 관리자 화면 | 운영 중 관리자 화면에서 바꾼다 |
| 화면 문구·색 | React 소스(`frontend/src`), CSS | 빌드해야 반영 |
| 업로드 허용 확장자·크기 | `FtpConstant`(확장자), `UploadedImage`(그림 2MB), Multipart 설정(XML) | 코드 변경 |
| 개발 환경 값 | 저장소 루트 `.env`(git 제외), `docker-compose.yml` | `local-dev-environment.md` |
