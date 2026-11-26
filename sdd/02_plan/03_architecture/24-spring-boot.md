# 24. Spring Boot 2.7.18 전환 (5단계) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015(5단계 몫), R-030, R-039, R-020(5단계 몫), R-044 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 5단계. 4단계(Spring 5.3·Security 5.7, XML 설정)와 R-043 다음 |
| 상태 | 완료 (2026-11-24) |
| 작성일 | 2026-11-24 |
| 구현 기록 | `03_build/03_architecture/24-spring-boot.md` |
| 검증 기록 | `04_verify/03_architecture/24-spring-boot.md` |
| 이후 변경 | `27-bcrypt-account`(Flyway V2 자바 마이그레이션 추가, 개발 시드 `R__dev_seed.sql`을 BCrypt 값으로, 보안 XML의 remember-me 키, `application.yml`에 `taswiki.security.remember-me-key`), `29-react-foundation`(`TasWikiWebConfig`에 `/app/assets/**` 리소스 핸들러, `decorators.xml` 제외 `/app/*`, `run.sh`의 `TASWIKI_SKIP_FRONTEND`, 앱 이미지에 `libatomic1`), `45-admin-member-screens`(엑셀 양식 내려받기 `/common/download` 삭제), `48-jsp-sitemesh-removal`(SiteMesh 필터·JSP 오류 페이지·`tomcat-embed-jasper`·뷰 리졸버 삭제, 오류는 `ErrorPageController`), `49-war-webapp-cleanup`(화면 파일을 클래스패스로, 기본 서블릿 끔, `src/main/webapp` 삭제, 외장 Tomcat 확인 도구), `51-production-image`(운영 이미지 `docker/prod`, prod 프로필의 필수 환경 변수·`ProdConfigCheck`) |

## 배경
4단계에서 Java 11·Spring 5.3·Security 5.7로 올렸지만 외장 Tomcat 9에 펼친 WAR를 복사하는 구조와 XML 설정은 그대로다. 5단계는 Boot로 실행형 WAR(`java -jar`)를 만들고, Docker 운영에 필요한 설정 외부화·스키마 관리·헬스 체크를 넣는다. 로드맵 7장 "미결 사항"에 5단계 항목은 없다.

## 조사 결과 (2026-11-24)
- 설정: `web.xml`(필터 5개, 리스너 3개, 서블릿 `applicationContext`의 `/`·`/NightHawk/*` 매핑, 오류 페이지 4개, 쿠키 세션), 루트 컨텍스트 XML(`global-settings` → `jdbc`: 컨트롤러 제외 component-scan, `PropertyPlaceholderConfigurer`, DBCP 1 + log4jdbc 프록시, MyBatis, 트랜잭션), 서블릿 XML(컨트롤러 scan, 핸들러 매핑·어댑터 직접 선언, 뷰 리졸버 3개, `CommonsMultipartResolver`, 예외 처리기, 인터셉터), 보안 XML 2개, 메시지 XML.
- 설정 값 파일: `WEB-INF/spring/properties/jdbc/jdbc.properties`, `config/config.properties`(`we.active.key` 등). Docker 앱 컨테이너는 기동할 때 `sed`로 `jdbc.properties`의 호스트를 바꾼다.
- 파일 경로: `getRealPath`(웹앱 폴더 기준)를 24곳(10개 파일)에서 쓴다. 업로드 파일이 웹앱 폴더(`resource/real`, `resource/temp`)에 쌓여 **배포할 때마다 사라진다**.
- 로그: log4j 1.2(`log4j.xml`), 코드 8개 파일이 `org.apache.log4j`를 직접 쓴다.
- 필터 빈 2개(`TransactionLeakGuardFilter`, `IPRestrictFilter`): Boot는 `Filter` 빈을 서블릿 필터로 자동 등록한다. `IPRestrictFilter`는 보안 필터 체인 안에서 쓰므로 자동 등록되면 두 번 실행된다.
- 자동 설정과 겹치는 것: 보안(XML이 정의), DataSource, MVC(핸들러 매핑 직접 선언), Multipart(빈 이름 `multipartResolver` 충돌, Boot는 빈 덮어쓰기 금지), 오류 페이지(`/error`), HiddenHttpMethodFilter, CharacterEncodingFilter.
- 버전: Boot 2.7.18의 BOM은 Spring 5.3.31·Security 5.7.11로, 지금(5.3.39·5.7.14)보다 낮다.
- `/NightHawk/*`를 쓰는 화면·코드는 없다.

## 결정
- **실행형 WAR + 내장 Tomcat + JSP**(`tomcat-embed-jasper`, 로드맵 2장). React 전환(7~9단계)이 끝나면 JAR로 바꾼다.
- **XML 설정은 `@ImportResource`로 그대로 가져온다.** Boot는 기동·내장 서버·외부 설정·헬스 체크를 맡는다. 원인을 좁히려고 이번에는 Java 설정으로 옮기지 않는다(React 전환 때 컨트롤러와 함께 정리). 루트·서블릿 컨텍스트를 하나로 합친다.
- 겹치는 자동 설정은 끈다: Security·UserDetailsService, DataSource는 Boot 것을 쓰고 XML의 DBCP를 지움(HikariCP), WebMvc(XML이 MVC 빈을 선언), Multipart(XML의 Commons 유지), ErrorMvc(오류 페이지는 `ErrorPageRegistrar`로 기존 JSP). `web.xml`의 필터·세션 설정은 `FilterRegistrationBean`·`application.yml`로 옮긴다. `IPRestrictFilter`의 자동 등록은 끈다.
- 버전 고정: `spring-framework.version`=5.3.39, `spring-security.version`=5.7.14로 덮어써 4단계 버전을 유지한다.
- 설정: `application.yml` + 프로필 `local`(기본, Docker 개발)·`prod`. DB 접속·`we.active.key`는 환경 변수로 덮어쓸 수 있게(시크릿 분리 자체는 10단계 R-028). MySQL 커넥터 8.
- **업로드 파일은 웹앱 밖 데이터 폴더**(`taswiki.data-dir`, 환경 변수 `TASWIKI_DATA_DIR`, Docker 볼륨)로 옮긴다. 주소(`/resource/real/**`, `/resource/temp/**`)는 그대로 두고 그 폴더에서 내려준다(R-030).
- **Flyway**(R-039): 지금 스키마(`table_definition_utf-8.sql` + `data_insert.sql` + `migration/`)를 V1 기준선으로. 이미 있는 DB는 `baseline-on-migrate`로 V1을 적용한 것으로 표시한다.
- 로그: log4j 1.x → logback(Boot 기본). 코드의 `org.apache.log4j` 8곳은 slf4j로.
- 헬스 체크: actuator `/actuator/health`만 비로그인으로 연다(그 밖의 actuator 끝점은 끔).
- Docker 개발 환경: 앱 컨테이너가 Maven으로 빌드한 WAR를 `java -jar`로 실행. 운영용 단일 이미지는 10단계.

## 범위와 순서 (묶음마다 커밋)
| 묶음 | 요구사항 | 내용 |
|---|---|---|
| 5-1 | R-015 | Boot 2.7.18 실행형 WAR, `@ImportResource`, `web.xml` 이전, 자동 설정 정리, HikariCP·커넥터 8, logback, actuator health, Docker `java -jar` |
| 5-2 | R-030 | `application.yml`로 설정 이전(`jdbc.properties`·`config.properties` 제거, 컨테이너의 `sed` 제거), 업로드·임시 파일 데이터 폴더와 Docker 볼륨 |
| 5-3 | R-039 | Flyway V1 기준선, `migration/` 규칙을 Flyway로 바꾸고 `schema-management.md` 갱신 |
| 5-4 | R-020, R-044 | compose·실행 문서 정리, 회귀 전체(R-026 브라우저, R-043 권한 행렬, curl 시나리오), R-046 리뷰에서 찾은 2건 정리(아래 6항), 화면 오류 응답 정리(R-044, 아래 "5-4 상세") |

**제외**: Java 설정으로 옮기기, JSP 제거(9단계), 운영용 이미지·시크릿 분리(10단계), MySQL 8(11단계), Jackson 날짜 형식 변경

## 5-3 Flyway 상세 (2026-11-24)
조사 결과:
- 스키마 원본 `table_definition_utf-8.sql`(DDL, 외래 키 없음), 기본 데이터 `data_insert.sql`이 `src/main/webapp/WEB-INF/databases/mysql/`에 있고 WAR에 함께 들어간다. 로컬 DB는 MySQL initdb가 이 둘과 개발 계정(`docker/mysql/initdb/02-dev-users.sql`, `04-dev-extras.sql`)을 첫 기동 때 실행한다.
- `migration/`의 2개(20261122 알람 메뉴 숨김, 20261123 승인 회원 기본 그룹)는 이미 `data_insert.sql`에 반영돼 있거나 새 DB에서 바뀌는 것이 없다. 배포한 환경이 없으므로 이 둘은 V2로 옮기지 않고 V1에 포함된 것으로 본다.
- `InitialAdminCreator`는 `@PostConstruct`에서 `we_user`를 조회한다. Flyway보다 먼저 실행되면 빈 DB에서 "테이블 없음"으로 건너뛴다.
- 시드 SQL 경로를 쓰는 곳: `docker-compose.yml`, `99_toolchain/permission/README.md`, `SecretKeyPBECipherTest` 주석, `InitialAdminCreator` 주석, `README.md`, 01_planning(`schema-management.md`, `local-dev-environment.md`), 회귀 기준 D2.

결정:
- `flyway-core` **7.15.0**(구현 중 변경: Boot BOM의 8.5.13은 `flyway-mysql`을 더해도 Community Edition이 MySQL 5.7을 거부함. 7.15.0은 MySQL 5.7을 지원하는 마지막 Community 버전이며 Boot 2.7.18 자동 설정과 동작 확인. MySQL 8 전환(R-029) 때 BOM 버전으로). 스크립트는 `src/main/resources/db/migration`. **V1 = `V1__baseline.sql`**: `table_definition_utf-8.sql` + `data_insert.sql`을 그대로 이어 붙인다. 원본 두 파일과 `migration/`, 인스톨러가 쓰던 SQL(`databases/mysql/` 전체)은 지운다(이력은 git). `databases/reference/`(참고용 쿼리)는 그대로 둔다.
- `baseline-on-migrate: true`, `baseline-version: 1`: 테이블이 있고 이력 테이블이 없는 DB(지금 개발 DB)는 V1을 적용한 것으로 표시한다. `clean-disabled: true`(Flyway 8의 기본값은 false라 명시).
- `InitialAdminCreator`에 `@DependsOnDatabaseInitialization`을 붙여 Flyway 다음에 실행한다.
- **로컬 initdb는 Flyway로 바꾼다**(Docker 운영과 같은 경로로 스키마를 만든다). MySQL 컨테이너는 빈 `glider` DB만 만든다. 개발 계정은 WAR에 넣지 않고 `docker/flyway-dev/R__dev_seed.sql`(반복 마이그레이션, 두 번 실행해도 같게)로 두고, compose의 앱 서비스만 `SPRING_FLYWAY_LOCATIONS`로 이 폴더를 더한다. 기본 프로필(`local`)만으로는 개발 계정이 생기지 않는다(프로필을 빠뜨린 운영 DB에 알려진 비밀번호 계정이 생기지 않게).
- 스키마 변경 규칙: 앞으로는 `V<N>__<내용>.sql`을 추가하고, 이미 적용한 V 파일은 고치지 않는다. 새 DB와 기존 DB가 같은 파일을 실행하므로 "원본 SQL도 같이 고치기"와 "두 번 실행해도 같게"는 없어진다(R 파일만 예외).

5-3 확인 항목:
- 빈 DB + 개발 시드(`docker compose down -v` 뒤 기동과 같음): V1·R 적용, 개발 계정 로그인
- 빈 DB + 시드 없음 + `TASWIKI_ADMIN_*`: V1 적용, 관리자 1번 생성(로그 순서 Flyway → 초기 관리자), 로그인
- 기존 DB(지금 개발 DB): 기준선 V1 표시, R 재실행해도 데이터 변화 없음
- 빈 DB에서 만든 스키마와 기존 DB의 스키마가 같음(`mysqldump --no-data` 비교)
- B1·B4·B2·B3, 권한 행렬(OK 38)

## 5-4 상세 (2026-11-24)
### R-044 화면 오류 응답 (사용자 결정 "포함시킨 후 진행하자")
조사 결과(Docker, 관리자 로그인):
- `GET /wiki/abc`(타입 오류, 앱 로그 ERROR) → **404 "찾을 수 없음" 화면**. 처리기가 뷰 `/error/error`(prefix `/error` + `GliderwikiException.DEFAULT_VIEW_NAME` `/error`)를 찾는데 파일은 `ERROR.jsp`다. 실행형 WAR 안의 JSP는 대소문자를 구분한다. `/space/**`는 뷰 `/error/space`(`space.jsp`)라 보인다.
- `POST /wiki/edit`(바인딩 오류) → 404, 레이아웃이 있는 화면. R-043은 권한 거부·대상 없음만 레이아웃 없는 `sendError`로 바꿨다.
- 감싼 예외(`GliderwikiException`이 아닌 예외)도 `GliderwikiException.getHttpStatusCode()` 기본값 400으로 응답한다(서버 오류도 400).
- `ERROR.jsp`는 `javax.servlet.error.exception`의 원인 메시지·스택을 화면에 출력한다(뷰를 찾게 되면 드러남). `ERROR.jsp`·`space.jsp`의 `${message}`는 이스케이프하지 않는다(대상 없음 메시지 인자에 주소의 번호 값이 들어감).
- `INFO.jsp`·`EXCEPTION_INFO.jsp`는 참조가 없다(`src/main`·`src/test`). `EXCEPTION_INFO.jsp`도 스택을 출력한다.

결정:
- `GliderwikiException.DEFAULT_VIEW_NAME`을 `/ERROR`로(파일 이름은 그대로. `ErrorPageRegistrar`·보안 설정이 `ERROR*.jsp`를 쓴다). `SpaceAccessDeniedException`의 `/ERROR403` 지정은 403 화면이라 그대로 둔다.
- 상태 코드: `GliderwikiException`(하위 클래스 포함)은 자기 값. 감싼 예외는 요청 오류(`TypeMismatchException`, `MissingServletRequestParameterException`, `BindException`, `HttpMessageNotReadableException`, `IllegalArgumentException`) 400, `HttpRequestMethodNotSupportedException` 405, 그 밖은 500. API(`/api/**`)와 같은 분류를 한 곳에서 쓴다.
- GET이 아닌 화면 요청은 예외 종류와 상관없이 메시지를 요청 속성 `message`에 넣고 `sendError(상태)`(레이아웃 없음. 오류 디스패치에는 SiteMesh·보안 필터가 걸리지 않는다).
- `ERROR.jsp`: 스크립틀릿(원인·스택 출력) 제거, `${fn:escapeXml(message)}`, 메시지가 없으면 기본 문구. `space.jsp`도 이스케이프. (구현 중 추가) `ErrorPageRegistrar`에 기본 오류 페이지 `ERROR.jsp`(GET 전용 주소에 POST하면 405가 Tomcat 기본 화면으로 나갔음). `INFO.jsp`·`EXCEPTION_INFO.jsp` 삭제.
- 확인: `GET /wiki/abc` 400 오류 안내(레이아웃), 서버 오류 500 오류 안내, `GET /wiki/99999` 404, `POST /wiki/edit`(잘못된 값) 400·레이아웃 없음·500 아님, `/space/abc` 오류 안내, 공간 권한 403(권한 행렬), 화면에 스택·예외 클래스 이름 없음.

### R-046 리뷰 2건
- ① `counter.jsp` 삭제(참조 없음, `src/test` 포함 확인).
- ② CLAUDE.md "꼭 지킬 것"의 비로그인 허용 문구에 `/actuator/health`(GET, Docker 헬스 체크) 예외를 적는다. `runtime-architecture.md` 접근 제어 절도 같게.

## 완료 기준
- [x] `java -jar`로 기동, `/actuator/health` UP(DB 포함), 기존 화면·API 동작
- [x] 필터 순서·한 번만 실행(트랜잭션 안전망, 인코딩, `_method`, 보안, SiteMesh), 오류 페이지, 쿠키 세션
- [x] DB 접속·데이터 폴더를 환경 변수로 바꿀 수 있음, 앱을 다시 빌드해도 업로드 파일이 남음
- [x] 빈 DB에서 Flyway로 스키마 생성 + 초기 관리자 생성, 기존 DB는 기준선으로 인식
- [x] 로그에 비밀번호·SQL이 남지 않음(R-024 규칙 유지)
- [x] B1·B2·B3·B4, R-026 브라우저 확인, R-043 권한 행렬, curl 시나리오
- [x] 화면 오류가 Docker에서 오류 안내와 알맞은 상태 코드로 보이고, GET 외 요청에서 500이 나지 않음, 화면에 스택 없음(R-044)
- [x] 줄바꿈, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1~B4 | 빌드·기동 구조 전체 변경 |
| ✅ | S1~S4 | SiteMesh·필터 등록 방식 변경 |
| ✅ | F1~F16 | 모든 요청이 바뀐 컨텍스트·필터를 지남 |
| ✅ | D1·D2 | 스키마 관리 도구(Flyway) |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-015 5단계 진행)
- [x] 2. 5-1 Boot 기동 (구현·검증. 브라우저 rest는 두 번째 PC에서 확인)
- [x] 3. 5-2 설정·데이터 폴더 외부화 (구현·중간 검증)
- [x] 4. 5-3 Flyway (구현·중간 검증)
- [x] 5. 5-4 Docker·문서·회귀(R-044, R-046 리뷰 2건 포함), sdd 기록, 커밋·푸시

## 현재 메모
- 2026-11-24: XML을 그대로 가져오는 방식으로 정했다(결정 참고).
- 2026-11-24: 버전 고정은 `*.version` 속성 대신 BOM import 순서로 했다(framework → security → jackson → boot).
- 2026-11-24: 기동하며 고친 것 — 커넥터 좌표(`com.mysql:mysql-connector-j`), 트랜잭션·Gson 자동 설정 제외, 보안 필터 빈 자동 등록 끄기(정적 파일 500), `getRealPath` null(`/` 404) → `TasWikiPaths`, XML `mvc:resources` 404 → Java 핸들러 매핑, 커넥터 8의 `LocalDateTime`(JSP 500) → `LegacyDateTimeTypeHandler`. 자세한 내용은 구현 기록.
- 2026-11-24: 5-1·5-2를 중간 커밋했다(다른 PC에서 이어 하려고). 브라우저 rest 확인이 끝나지 않았다(검증 기록 "미확정").
- 2026-11-24 (두 번째 PC): 이어서 1~4를 확인했다. 기동·health UP, 테스트 33건, 브라우저 join·main·rest를 깨끗한 데이터에서 한 번에 실행해 모두 통과(미확정 해소), 권한 행렬 OK 38. 권한 행렬 도구가 시험 데이터 번호를 고정해 DB 상태에 따라 실패하던 것을 고쳤다. 다음은 5-3 Flyway.
- 2026-11-24: 5-3 Flyway 구현·중간 검증. 계획의 8.5(BOM)는 Community가 MySQL 5.7을 거부해서 7.15.0으로 고정(위 "5-3 Flyway 상세"). 기존 DB 기준선·빈 DB(시드 있음/없음+초기 관리자)·스키마 일치·권한 행렬 OK 38 확인. 다음은 5-4. 아래 "다른 PC에서 이어서" 5번은 끝났다.

- 2026-11-24: 5-4 완료. R-044를 사용자 결정으로 포함(화면 오류 응답, 위 "5-4 상세"). R-046 리뷰 2건 처리. 런타임 아키텍처에 5-3 Flyway가 반영되지 않았던 것을 함께 고쳤다. 전체 회귀 통과(검증 기록 "5-4 결과"). R-044 영향으로 F15의 GET 차단 주소 기대값이 404 → 405·400. 아래 "다른 PC에서 이어서"는 모두 끝났다.

## 다른 PC에서 이어서
1. `git pull origin community` → Docker Desktop 실행 → `docker compose --profile app up -d` → `docker compose logs -f app`에서 `Started TasWikiApplication`, `curl -s localhost:8080/actuator/health`가 UP인지 본다. 앱 이미지가 JDK 8이면 `docker compose --profile app build app`.
2. Git Bash에서 docker 경로가 바뀌면 `MSYS_NO_PATHCONV=1`을 붙인다.
3. **브라우저 rest 다시 확인**: DB 백업 → `run.sh join` → `run.sh main` → 위키·회원 번호 조회 → `run.sh rest WIKI=… NEWUSER=…`를 깨끗한 데이터에서 한 번에(명령은 `99_toolchain/browser/README.md`). 끝나면 백업으로 되돌린다. 백업 파일은 처음 PC의 임시 폴더에만 있으므로 새로 만든다.
4. 권한 행렬 재확인: `bash sdd/99_toolchain/permission/all.sh <백업>`(OK 38, !! 0).
5. 그다음 5-3 Flyway: `flyway-core`(Boot 2.7 BOM 8.5.x, MySQL 5.7 지원), V1 = `table_definition_utf-8.sql` + `data_insert.sql` + `migration/` 적용 결과, `baseline-on-migrate: true`·`baseline-version: 1`, 빈 DB에서 초기 관리자 생성 확인, `schema-management.md` 갱신.
6. 5-4: `runtime-architecture.md`(Boot·데이터 폴더·필터 등록·타입 핸들러), CLAUDE.md 실행 문구, `04_verify/10_test/README.md` B2 판정(`Started TasWikiApplication`), 회귀 전체 → 대장 R-015·R-030·R-039·R-020 상태, 대시보드 갱신.
   - (2026-11-24 사용자 결정, R-046 시험 리뷰에서 발견. `04_verify/06_iac/25-subagents.md` "리뷰가 찾은 것") ① `WEB-INF/views/common/include/counter.jsp`: 실행형 WAR에서 null인 `application.getRealPath`를 쓰고 include하는 곳이 없다 → 지우거나 `TasWikiPaths`로 옮긴다(지우는 쪽이 기본안. 참조 검색에 `src/test` 포함). ② CLAUDE.md "꼭 지킬 것"의 비로그인 허용 문구(R-041)에 Docker 헬스 체크용 `/actuator/health`(GET) 예외를 적는다. `runtime-architecture.md`의 보안 설명도 같은 내용인지 확인한다.

## 검증 방법
`04_verify/03_architecture/24-spring-boot.md`에 기록한다.
