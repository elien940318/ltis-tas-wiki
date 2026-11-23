# 24. Spring Boot 2.7.18 전환 (5단계) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015(5단계 몫), R-030, R-039, R-020(5단계 몫) |
| 계획 | `02_plan/03_architecture/24-spring-boot.md` |
| 검증 | `04_verify/03_architecture/24-spring-boot.md` |
| 구현일 | 2026-11-24 (진행 중: 5-1·5-2 구현, 5-3·5-4 남음) |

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

## Docker (5-4 일부)
| 파일 | 내용 |
|---|---|
| `docker/app/run.sh` | `mvn clean package -DskipTests` 뒤 `exec java … -jar /tmp/target/ltis-tas-wiki.war`. `TASWIKI_DEBUG=true`면 JDWP. `jdbc.properties`를 고치던 `sed` 제거 |
| `docker-compose.yml` | app: `TASWIKI_DATA_DIR: /data`, 볼륨 `app-data:/data`, healthcheck `curl -fs http://localhost:8080/actuator/health`(start_period 180s) |

## 남은 일
- 5-3 Flyway(R-039), 5-4 문서(`runtime-architecture.md`, CLAUDE.md 실행 문구, README B2 판정 문구 `Started TasWikiApplication`, 회귀 문서) — 계획 "다른 PC에서 이어서" 참고
