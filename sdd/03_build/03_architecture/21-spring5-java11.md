# 21. Java 11 + Spring 5.3 / Security 5.7 (XML 설정 유지, Tomcat 9) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015 (4단계 몫) |
| 이후 변경 | `22-csrf`(CSRF 다시 켬), `24-spring-boot`(Spring Boot), `37-commons-io-upgrade`(commons-io 1.4 → 2.11.0, fileupload 1.5와 맞춤) |
| 계획 | `02_plan/03_architecture/21-spring5-java11.md` |
| 검증 | `04_verify/03_architecture/21-spring5-java11.md` |
| 구현일 | 2026-11-23 |

## 실행 환경
| 파일 | 변경 |
|---|---|
| `docker/app/Dockerfile` | `tomcat:7-jdk8` → `tomcat:9.0-jdk11-temurin`, Maven은 `maven:3.9.9-eclipse-temurin-11`에서 복사 |
| `docker/app/run.sh` | JPDA 주소 `*:8000`(JDK 9+는 포트만 쓰면 localhost에만 바인딩) |
| `jdbc.properties` | `useSSL=false`(커넥터 5.1.49가 SSL을 시도하고 JDK 11이 MySQL 5.7의 TLS를 거부), `sendFractionalSeconds=false`(밀리초를 보내면 DATETIME이 반올림해 저장해서, 저장한 값으로 다시 조회하는 가입 등이 행을 못 찾음). 둘 다 커넥터 5.1.21 때 동작 |

## 의존성 (`pom.xml`)
| 항목 | 전 | 후 |
|---|---|---|
| Java | 소스·타깃 1.6 | `maven.compiler.release=11` |
| Spring | 3.0.5 (`spring-asm`, `cglib-nodep` 포함) | 5.3.39 (둘 다 뺌, Spring에 내장) |
| Spring Security | 3.0.5 | 5.7.14 |
| MyBatis / mybatis-spring | 3.0.6 / 1.0.2 | 3.5.16 / 2.1.2 |
| Jackson | `org.codehaus.jackson` 1.9.3 | `com.fasterxml.jackson.core:jackson-databind` 2.15.4 |
| MySQL 커넥터 | 5.1.21 | 5.1.49 (8은 5단계) |
| commons-fileupload | 1.2.1 | 1.5 |
| Servlet / JSP API (provided) | 3.0.1 / 2.2 | 4.0.1 / 2.3.3 |
| 추가 | — | `javax.annotation-api` 1.3.2 (`@Resource`·`@PostConstruct`, JDK 11에서 빠짐) |
| 테스트 | JUnit 4.10, hamcrest 1.1 | JUnit 4.13.2, hamcrest 1.3 (spring-test 5.3 요구) |

## 설정
| 파일 | 변경 |
|---|---|
| `applicationContext-servlet.xml` | `AnnotationMethodHandlerAdapter`·`DefaultAnnotationHandlerMapping` → `RequestMappingHandlerAdapter`·`RequestMappingHandlerMapping`(order 2, `useSuffixPatternMatch=true`). 인자 처리기는 `customArgumentResolvers`, 변환기는 `AllEncompassingFormHttpMessageConverter`·`MappingJackson2HttpMessageConverter` |
| `applicationContext-web-security.xml` | 스키마 `spring-security.xsd`. `filters="none"` → `<http pattern security="none">` 2개. `form-login`에 `username-parameter="j_username"`·`password-parameter="j_password"`(성공 기본 주소는 처리기의 `defaultTargetUrl`로, `default-target-url` 속성 뺌). `remember-me`에 `remember-me-parameter="_spring_security_remember_me"`·`remember-me-cookie="SPRING_SECURITY_REMEMBER_ME_COOKIE"`. `<expression-handler ref="expressionHandler">`, `<headers><frame-options policy="SAMEORIGIN"/>`, `<csrf disabled="true"/>`(R-026에서 켬). 진입점은 생성자 인자 |
| `applicationContext-common-security.xml` | 스키마, 성공·로그아웃 처리기에 `targetUrlParameter="spring-security-redirect"`, `AffirmativeBased`는 생성자 인자 |
| `web.xml` | 3.1 스키마 + `metadata-complete="true"`, `Log4jConfigListener` → `WebAppRootListener`, `<session-config>`(쿠키 `http-only`, `tracking-mode` COOKIE) |
| `log4j.xml` | `WEB-INF/` → `src/main/resources/`(클래스패스) |
| `AdminManage.xml` | `getSpaceListMonth`의 `<if test="month != null and month != ''">` → `month != null`(MyBatis 3.3부터 Date와 `''` 비교는 예외) |

## Java
| 파일 | 변경 |
|---|---|
| `framework/mybatis/AutowiredSqlSessionDaoSupport` (새 파일) | `setSqlSessionFactory`에 `@Autowired`. DAO 22개가 `SqlSessionDaoSupport` 대신 상속 |
| DAO 20개 | `(List<X>) getSqlSession().selectList(…)`의 형변환 삭제(42곳, 3.5의 `selectList`는 제네릭) |
| `framework/orm/sql/builder/DynamicSqlBuilder`, `StaticSqlBuilder` | `SqlSourceBuilder.parse(sql, type, 추가 파라미터 맵)`(3.5 시그니처) |
| `web/system/argumentresolver/LoginUserWebArgumentResolver` | `WebArgumentResolver` → `HandlerMethodArgumentResolver` |
| `web/system/security/GliderwikiWebSecurityExpressionHandler` | `createEvaluationContext`(final) 대신 `createSecurityExpressionRoot`를 바꿈 |
| `GliderwikiUserDetailService`, `AuthenticationUtils` | `GrantedAuthorityImpl` → `SimpleGrantedAuthority`, `getAuthorities()` 반환형 `Collection<? extends GrantedAuthority>` |
| `UserAuthenticationFailureHandler` | 삭제된 `AbstractAuthenticationTargetUrlRequestHandler.DEFAULT_TARGET_PARAMETER` 대신 같은 값의 상수 |
| `ApiAwareAuthenticationEntryPoint` | 로그인 주소를 받는 생성자 |
| `api/ApiResponses` | Jackson 2 `ObjectMapper` |
| `web/filehandle/controller/ExcelFileController` | 쓰지 않던 `MultiActionController` 상속 제거 |
| `install/InitialAdminCreator` | `queryForInt` → `queryForObject(…, Integer.class)` |
| `framework/util/GliderWikiFunctions.urlEncode` | Spring 5 `UriUtils.encodeFragment`가 확인 예외를 던지지 않음 |
| `framework/filter/HttpHeadFilter` | 삭제(어디서도 쓰지 않았고 Servlet 3.1의 `ServletOutputStream` 추상 메서드를 구현하지 않음) |

## 문서
`runtime-architecture.md`(스택, "Spring 5 전환 메모"), `CLAUDE.md`·`README.md`·`sdd/README.md`(스택), `local-dev-environment.md`·검증 시나리오 README(이미지), `api-conventions.md`(PUT 규칙의 근거, 날짜 형식)
