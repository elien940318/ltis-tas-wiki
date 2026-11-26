# 24. Spring Boot 2.7.18 전환 (5단계) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015(5단계 몫), R-030, R-039, R-020(5단계 몫), R-044 |
| 계획 | `02_plan/03_architecture/24-spring-boot.md` |
| 검증 | `04_verify/03_architecture/24-spring-boot.md` |
| 이후 변경 | `27-bcrypt-account`(Flyway V2 자바 마이그레이션 추가, 개발 시드 `R__dev_seed.sql`을 BCrypt 값으로, 보안 XML의 remember-me 키, `application.yml`에 `taswiki.security.remember-me-key`), `29-react-foundation`(`TasWikiWebConfig`에 `/app/assets/**` 리소스 핸들러, `decorators.xml` 제외 `/app/*`, `run.sh`의 `TASWIKI_SKIP_FRONTEND`, 앱 이미지에 `libatomic1`), `45-admin-member-screens`(엑셀 양식 내려받기 `/common/download` 삭제), `48-jsp-sitemesh-removal`(SiteMesh 필터·JSP 오류 페이지·`tomcat-embed-jasper`·뷰 리졸버 삭제, 오류는 `ErrorPageController`), `49-war-webapp-cleanup`(화면 파일을 클래스패스로, 기본 서블릿 끔, `src/main/webapp` 삭제, 외장 Tomcat 확인 도구), `51-production-image`(운영 이미지 `docker/prod`, prod 프로필의 필수 환경 변수·`ProdConfigCheck`) |
| 구현일 | 2026-11-24 (5-1~5-4) |

## 5-1 Boot 기동 (R-015)
### 의존성 (`pom.xml`)
| 항목 | 내용 |
|---|---|
| BOM | `spring-framework-bom` 5.3.39 → `spring-security-bom` 5.7.14 → `jackson-bom` 2.15.4 → `spring-boot-dependencies` 2.7.18 순서로 import. 앞의 BOM이 이겨서 4단계 버전(Boot 기본 5.3.31·5.7.11보다 높음)을 유지한다 |
| 추가 | `spring-boot-starter-web`(tomcat 스타터 제외), `spring-boot-starter-tomcat`·`tomcat-embed-jasper`(provided: 실행형 WAR는 `WEB-INF/lib-provided`), `spring-boot-starter-jdbc`(HikariCP), `spring-boot-starter-actuator`, `com.mysql:mysql-connector-j`(커넥터 8) |
| 제거 | `servlet-api`, `commons-dbcp`·`commons-pool`, `log4jdbc`, `log4j` 1.2, `slf4j-log4j12`, slf4j 버전 고정 |
| 플러그인 | `spring-boot-maven-plugin` repackage, mainClass `com.ltis.taswiki.TasWikiApplication` |

### 시작 클래스와 설정
| 파일 | 내용 |
|---|---|
| `TasWikiApplication.java`(새) | `@SpringBootConfiguration` + `@EnableAutoConfiguration(exclude=…)` + `@ImportResource`(global-settings, servlet, web-security XML) + `@Import(TasWikiWebConfig)`. `SpringBootServletInitializer` 상속(외장 Tomcat에도 배포 가능). 끈 자동 설정: Security, UserDetailsService, ManagementWebSecurity(XML이 보안 정의), WebMvc(XML이 MVC 빈 선언), Multipart(XML의 Commons 유지), ErrorMvc(기존 JSP 오류 페이지), Transaction(XML의 `internalTransactionAdvisor`와 빈 이름 충돌), Gson(앱의 gson 2.1에 `setLenient` 없음) |
| `TasWikiWebConfig.java`(새) | `web.xml`을 옮김. 트랜잭션 안전망 필터(맨 앞), `OrderedHiddenHttpMethodFilter`, SiteMesh(order 0, REQUEST·FORWARD), `RequestContextListener`, `ErrorPageRegistrar`(400·403·404·500 → `/WEB-INF/views/error/*.jsp`), 업로드 파일 핸들러 매핑. 정적 `BeanFactoryPostProcessor`로 `org.springframework.security.*` 필터 빈과 `ipFilter`의 서블릿 필터 자동 등록을 끈다(켜져 있으면 보안 체인 밖에서 한 번 더 돌아 `security="none"` 정적 파일이 500). 보안 체인은 Boot가 `DelegatingFilterProxy`로 등록(-100) |
| Spring XML | `git mv src/main/webapp/WEB-INF/spring src/main/resources/spring`(classpath로). `jdbc.xml`: DBCP·log4jdbc·`PropertyPlaceholderConfigurer` 제거(DataSource는 Boot), MyBatis `configLocation`=`classpath:spring/mybatis/mybatis-config.xml`. `servlet.xml`: component-scan에서 `com.ltis.taswiki.TasWiki.*` 제외, `<mvc:default-servlet-handler />` |
| 지운 파일 | `WEB-INF/web.xml`, `log4j.xml`, `jdbc.properties`, `framework/util/CreateProperties.java`, `SystemConst.PROPERTY_FULL_PATH` |
| 로그 | log4j 1.x → logback(Boot 기본). `org.apache.log4j`를 쓰던 8개 파일(orm 빌더·`EntityManager`·`InsertSqlSource`·`ParserUtil`·`SessionUtil`·`EntityDaoImpl`·`WikiEngineServiceImpl`)을 slf4j로 |
| `LegacyDateTimeTypeHandler.java`(새) | 커넥터 8은 DATETIME을 `LocalDateTime`으로 알려 HashMap 결과에 그대로 담긴다 → JSP `fmt:formatDate`가 `ELException`(공간 메인, 가입 관리 500). `mybatis-config.xml`에 `javaType=java.time.LocalDateTime`으로 등록해 `Timestamp`로 돌려준다 |
| `MainController.home` | `BasicDataSource` 드라이버 이름으로 설치 여부를 보던 코드 제거(인스톨러는 R-023에서 지움) |
| 보안 XML | `/actuator/health` GET 비로그인 허용(`/**` 규칙 위) |

## 5-2 설정·데이터 폴더 외부화 (R-030)
| 파일 | 내용 |
|---|---|
| `application.yml`(새) | DataSource URL `jdbc:mysql://${DB_HOST:127.0.0.1}:${DB_PORT:3306}/${DB_NAME:glider}?zeroDateTimeBehavior=CONVERT_TO_NULL&useSSL=false&sendFractionalSeconds=false&characterEncoding=UTF-8&serverTimezone=Asia/Seoul`, `DB_USERNAME`/`DB_PASSWORD`. `spring.security.filter.dispatcher-types: request`, `server.servlet.encoding.force`, `session.tracking-modes: cookie`, `register-default-servlet: true`, `taswiki.data-dir: ${TASWIKI_DATA_DIR:./data}`, actuator는 health만, 로그 레벨, `prod` 프로필 |
| `TasWikiPaths.java`(새) | 데이터 폴더. 기동할 때 `temp/`·`real/`을 만든다. 정적 `tempRoot()`·`realRoot()`·`visitCacheFile()` |
| `getRealPath` 교체 | `ExcelFileController`, `FileController`, `GlobalRequestAttributesInterceptor`, `MyInfoController`, `UserProfileServiceImpl`, `WikiController`(download·htmlDownload·getHtmlFile), `WikiServiceImpl`, `VisitCounter`. 실행형 WAR에서는 `getRealPath`가 null이라 `/`가 404였다 |
| 업로드 주소 | `/resource/real/**`, `/resource/temp/**`는 그대로. `TasWikiWebConfig`의 `SimpleUrlHandlerMapping`(order 0) + `ResourceHttpRequestHandler`(데이터 폴더)가 내려준다(XML `mvc:resources`는 404여서 Java로). 권한은 보안 XML 규칙(로그인 필요) |
| `CommonInfoController /common/download` | 양식 파일(WAR 안 `/resource/data`)을 `ServletContext.getResourceAsStream`으로 스트림 전송 |
| `config.properties` | classpath(`spring/properties/config/`)로 옮기기만 함. 제거·환경 변수 분리는 R-028(10단계) |

## 5-3 Flyway (R-039)
| 파일 | 내용 |
|---|---|
| `pom.xml` | `org.flywaydb:flyway-core` **7.15.0**(버전 고정). Boot BOM의 8.5.13은 MySQL 지원이 `flyway-mysql` 모듈로 나뉘어 있고(없으면 `Unsupported Database: MySQL 5.7`), 모듈을 더해도 Community Edition이 거부한다(`FlywayEditionUpgradeRequiredException: ... MySQL 5.7 is no longer supported by Flyway Community Edition`). 7.15.0은 Boot 2.7.18 자동 설정(`FlywayAutoConfiguration`)으로 그대로 기동된다 |
| `src/main/resources/db/migration/V1__baseline.sql`(새) | 기준선. 머리 주석 4줄 + `table_definition_utf-8.sql`(DDL) + `data_insert.sql`(기본 데이터)을 그대로 이어 붙임. 테이블 43개 |
| `src/main/webapp/WEB-INF/databases/mysql/`(삭제) | 스키마·기본 데이터 원본, `migration/` 2개(V1에 반영됨), 인스톨러가 쓰던 SQL(`0.drop_table`~`4.index_create`, euc-kr·unicode_ci DDL, `table_list`). WAR에 SQL이 들어가지 않게 됨. `databases/reference/`(참고용 쿼리)는 남김 |
| `application.yml` | `spring.flyway`: `locations: classpath:db/migration`, `baseline-on-migrate: true`, `baseline-version: 1`, `baseline-description: baseline`, `clean-disabled: true` |
| `InitialAdminCreator` | `@DependsOnDatabaseInitialization` 추가. 빈 DB에서 Flyway가 V1을 적용한 뒤 `@PostConstruct`가 실행되어 관리자를 만든다(붙이지 않으면 DataSource만 주입받는 빈이라 Flyway보다 먼저 실행될 수 있음) |
| `docker/flyway-dev/R__dev_seed.sql`(새) | 개발 계정(회원 1 admin·2 user, 프로필, 회원 2의 기본 그룹 가입). 이전 `docker/mysql/initdb/02-dev-users.sql`·`04-dev-extras.sql`과 같은 값. 모든 INSERT를 `WHERE NOT EXISTS`로 바꿔 두 번 실행해도 같게 |
| `docker/mysql/`(삭제) | initdb 시드 2개 |
| `docker-compose.yml` | mysql: initdb 마운트 4개 제거(빈 `glider` DB만). app: `SPRING_FLYWAY_LOCATIONS` 기본값 `classpath:db/migration,filesystem:/src/docker/flyway-dev`(덮어쓸 수 있음) |
| `SecretKeyPBECipherTest` | 개발 계정 값 출처 주석만 새 경로로 |
| 문서 | `01_planning/04_data/schema-management.md`(새로 씀), `local-dev-environment.md`, 대장 R-039·R-029, 회귀 D2, `99_toolchain/permission/README.md`(시드 파일 구성), `README.md`, CLAUDE.md 스택 줄. 이전 작업 02·03·13·14의 헤더에 `이후 변경` |

## Docker (5-4 일부)
| 파일 | 내용 |
|---|---|
| `docker/app/run.sh` | `mvn clean package -DskipTests` 뒤 `exec java … -jar /tmp/target/ltis-tas-wiki.war`. `TASWIKI_DEBUG=true`면 JDWP. `jdbc.properties`를 고치던 `sed` 제거 |
| `docker-compose.yml` | app: `TASWIKI_DATA_DIR: /data`, 볼륨 `app-data:/data`, healthcheck `curl -fs http://localhost:8080/actuator/health`(start_period 180s) |

## 5-4 마무리 (R-020, R-044)
### R-044 화면 오류 응답
| 파일 | 내용 |
|---|---|
| `GliderwikiException` | `DEFAULT_VIEW_NAME` `/error` → `/ERROR`. 오류 처리기 prefix `/error`와 합쳐 `/error/ERROR` → `WEB-INF/views/error/ERROR.jsp`(전에는 `/error/error`라 실행형 WAR·리눅스에서 JSP를 찾지 못해 404) |
| `GliderwikiHandlerExceptionResolver` | 상태 코드 `httpStatusOf`: `GliderwikiException`(하위 포함)은 자기 값, 감싼 예외는 `isBadRequest`(타입 변환·필수 파라미터·`BindException`·본문 읽기·`IllegalArgumentException`) 400, `HttpRequestMethodNotSupportedException` 405, 그 밖 500(전에는 모두 `GliderwikiException` 기본값 400). `isBadRequest`는 API 오류 분류와 같이 씀(API에 `BindException`이 400으로 추가됨). **GET이 아닌 화면 요청은 예외 종류와 상관없이** 요청 속성 `message`에 안내 문구를 넣고 `sendError(상태)`(전에는 권한 거부·대상 없음만). 안내 문구는 `messageOf`(메시지 코드)로만 만든다. 쓰지 않게 된 `setHttpResponseStatus` 제거 |
| `SpaceAccessDeniedException` | 대소문자 문제를 피하려던 주석만 정리(`/ERROR403` 지정은 403 화면이라 유지) |
| `views/error/ERROR.jsp` | `javax.servlet.error.exception`의 원인 메시지·스택을 출력하던 스크립틀릿과 `javax.servlet.*` import 제거. `<c:out value="${empty message ? '기본 문구' : message}"/>`(이스케이프) |
| `views/error/space.jsp` | `${message}` → `${fn:escapeXml(message)}` |
| `TasWikiWebConfig` | `ErrorPageRegistrar`에 기본 오류 페이지(`ERROR.jsp`) 추가. 등록하지 않은 상태(GET 전용 주소에 POST한 405 등)가 Tomcat 기본 화면으로 나가던 것 |
| `views/error/INFO.jsp`, `EXCEPTION_INFO.jsp` | 삭제(참조 없음. `EXCEPTION_INFO`는 스택 출력) |
| `GliderwikiHandlerExceptionResolverTest`(새) | 5건: GET 서버 오류 → `/error/ERROR`·500·안내 문구, 요청 값 오류 400, `SpaceAccessDeniedException` → `/error/ERROR403`·403, `/space/**` → `/error/space`, POST → 빈 `ModelAndView`·`sendError`·요청 속성 `message` |

### R-046 리뷰 2건
| 파일 | 내용 |
|---|---|
| `views/common/include/counter.jsp` | 삭제. `application.getRealPath`를 쓰고 include하는 곳이 없었다(`src/main`·`src/test` 확인) |
| `CLAUDE.md` | "꼭 지킬 것"의 비로그인 허용에 `GET /actuator/health`(Docker 헬스 체크) 명시 |

### 문서 (현재 기준)
| 문서 | 내용 |
|---|---|
| `runtime-architecture.md` | 스택 표에 "스키마"(Flyway) 행, "DB 준비와 초기 관리자"를 Flyway 기준으로, 접근 제어의 비로그인 허용에 health, "Spring Boot 구성"에 "화면 예외 처리"(상태·뷰·GET 외 응답·스택 비노출), CSRF 절의 "POST 전용 주소의 GET" 응답(405·400) |
| `04_verify/10_test/README.md` | B4 기준선 38건·테스트 클래스 12개, F15의 GET 차단 주소 기대값(405·400), R-044 화면 오류 확인 명령 |
| README·CLAUDE.md·sdd README·로드맵 | 5단계 완료, 테스트 기준선 |
| 앞 작업 헤더 | `22-csrf`·`23-space-permission`의 02_plan·03_build에 `이후 변경`(화면 오류 응답) |
