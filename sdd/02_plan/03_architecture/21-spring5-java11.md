# 21. Java 11 + Spring 5.3 / Security 5.7 (XML 설정 유지, Tomcat 9) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015 (4단계 몫) (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 4단계 두 번째 작업. 앞: R-042(원격 패치 기능 제거), 다음: R-026(CSRF) |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `22-csrf`(CSRF 다시 켬), `24-spring-boot`(Spring Boot), `37-commons-io-upgrade`(commons-io 1.4 → 2.11.0, fileupload 1.5와 맞춤) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/03_architecture/21-spring5-java11.md` |
| 검증 기록 | `04_verify/03_architecture/21-spring5-java11.md` |

## 배경
Spring 3.0.5·Security 3.0.5는 Java 8 바이트코드를 읽지 못해 소스를 1.6으로 컴파일하고 있다. 5단계(Spring Boot 2.7.18)로 가기 전에 프레임워크만 먼저 올린다. 설정은 XML 그대로 두고 Boot 전환과 분리해서, 문제가 생기면 원인을 좁힐 수 있게 한다(로드맵 4장).

## 조사 결과 (2026-11-23)
| 영역 | 깨지는 곳 |
|---|---|
| 실행 환경 | 앱 개발 이미지가 Tomcat 7 + JDK 8. JDK 11에서 JPDA는 `*:8000`처럼 주소를 써야 모든 인터페이스에 바인딩된다 |
| Java 11 | `javax.annotation.Resource`(20개 파일)·`@PostConstruct`가 JDK에서 빠짐. JAXB(예제)는 R-042에서 지움 |
| Spring MVC | `AnnotationMethodHandlerAdapter`·`DefaultAnnotationHandlerMapping`(5.0에서 삭제), `WebArgumentResolver`(`LoginUserWebArgumentResolver`), `MappingJacksonHttpMessageConverter`·`XmlAwareFormHttpMessageConverter`(삭제), `MultiActionController`(`ExcelFileController`가 상속만 함), `JdbcTemplate.queryForInt`(`InitialAdminCreator`), `Log4jConfigListener`(5.0에서 삭제) |
| Spring Security | `filters="none"`(3.1에서 삭제), 폼 파라미터 기본값 변경(`j_username`→`username`, 자동 로그인 `_spring_security_remember_me`→`remember-me`), `spring-security-redirect` 파라미터 기본 지원 없어짐(관리자 로그인·로그아웃이 씀), `AbstractAuthenticationTargetUrlRequestHandler.DEFAULT_TARGET_PARAMETER` 삭제, `GrantedAuthorityImpl` 삭제, `AffirmativeBased` 기본 생성자 없어짐, `createEvaluationContext`가 final(자체 `leastLevel()` 표현식 처리기), CSRF·보안 헤더(X-Frame-Options: DENY)가 기본으로 켜짐, `StrictHttpFirewall`이 `;jsessionid=` 주소를 거부 |
| MyBatis | mybatis-spring 1.2부터 `SqlSessionDaoSupport`가 `SqlSessionFactory`를 자동 주입하지 않음(DAO 22개), 자체 ORM이 쓰는 `SqlSourceBuilder.parse(sql, type)`가 3.5에서 인자 3개로 바뀜 |
| Jackson | 1.9(`org.codehaus`) → 2(`com.fasterxml`). `ApiResponses`와 메시지 변환기 |
| 화면 | 보안 태그는 `access=` 표현식만 써서 그대로(`ifAnyGranted` 등 삭제된 속성 없음). 파일 내려받기·업로드가 같은 출처 iframe을 씀 |

## 결정
- **버전**: Java 11(`maven.compiler.release=11`), Tomcat 9.0(JDK 11), Spring 5.3.39, Spring Security 5.7.x(최신 패치), MyBatis 3.5.x, mybatis-spring 2.1.x, Jackson 2.15.x, commons-fileupload 1.5, `javax.annotation-api` 1.3.2, Servlet 4.0·JSP 2.3(provided), JUnit 4.13.2. MySQL 커넥터는 5.1 최신(5.1.49)까지만 올린다(8은 5단계).
- **동작은 바꾸지 않는다.** 바뀐 기본값은 설정으로 기존 동작에 맞춘다.
  - 폼 파라미터 이름: `username-parameter="j_username"`, `password-parameter="j_password"`, `remember-me-parameter="_spring_security_remember_me"`(JSP는 그대로)
  - `spring-security-redirect`: 성공·로그아웃 처리기에 `targetUrlParameter`를 지정해 관리자 로그인·로그아웃을 유지(실패 처리기는 자체 파라미터라 그대로)
  - `filters="none"` → `<http pattern="…" security="none"/>`
  - MVC: `RequestMappingHandlerMapping`·`RequestMappingHandlerAdapter`를 직접 선언한다(`<mvc:annotation-driven>`은 예외 처리기·변환 서비스가 함께 등록돼 오류 화면과 바인딩이 달라짐). 접미사 패턴 매칭(`/x` = `/x.*`)은 3.0 기본값대로 켠다. 인자 처리기는 `HandlerMethodArgumentResolver`로 옮긴다.
  - DAO: `SqlSessionFactory`를 자동 주입하는 공통 부모 클래스를 두고 22개 DAO가 상속한다.
  - 로그: `Log4jConfigListener` 대신 `WebAppRootListener`(로그 파일 경로 `${myapp.root}` 유지) + `log4j.xml`을 클래스패스로 옮김. log4j 1.x → logback은 5단계 그대로.
- **CSRF는 이 작업에서 잠시 끈다**(`<csrf disabled="true"/>`). 바로 다음 작업 R-026에서 켠다. 프레임워크 교체와 토큰 추가를 한 번에 하면 문제의 원인을 가리기 어렵다.
- **보안 헤더는 기본값을 쓴다.** 단 같은 출처 iframe(내려받기·업로드) 때문에 `X-Frame-Options: SAMEORIGIN`.
- **세션 추적은 쿠키만**(`web.xml`의 `<tracking-mode>COOKIE</tracking-mode>`). `StrictHttpFirewall`이 `;jsessionid=` 주소를 거부하고, 주소에 세션 ID가 나가지 않게 한다. 세션 쿠키에 `HttpOnly`.

## 범위
**포함**: `docker/app`(Dockerfile, run.sh), `pom.xml`, Spring·Security·MyBatis XML, `web.xml`, 위 Java 클래스, `log4j.xml` 위치, 문서(아키텍처, 기준선, `CLAUDE.md` 스택, 회귀 시나리오)

**제외**: CSRF 토큰(R-026), Spring Boot·Hikari·Flyway·logback(5단계), 커넥터 8·MySQL 8(5·11단계), 운영 이미지(10단계), commons-dbcp 교체(5단계 Hikari)

## 완료 기준
- [x] 앱 이미지가 Tomcat 9 + JDK 11, `java -version` 11
- [x] B1·B2·B4: Java 11로 빌드, 테스트 24건 실패 0, 기동 오류 없음
- [x] 로그인(사용자·관리자, 실패, 자동 로그인), 관리자 로그인·로그아웃 이동 주소가 전과 같음
- [x] 접근 제어(F12)가 전과 같음: 비로그인 → 로그인 화면, 사용자 → `/admin/**` 403, `/api/**` 비로그인 401
- [x] 회귀 F1~F14 통과(화면 크롤링으로 전후 상태 코드 비교, JSP 오류 0, `트랜잭션 누수` 0)
- [x] 줄바꿈이 바뀐 파일 없음, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B4 | 런타임·빌드·라이브러리 전체 교체 |
| ✅ | S1·S2 | 기동, 레이아웃(SiteMesh) |
| ✅ | F1~F14 | 프레임워크가 모든 요청을 처리한다 |
| ✅ | D | MyBatis·자체 ORM 교체(스키마는 바뀌지 않지만 매퍼 동작 확인) |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-015 진행)
- [x] 2. 변경 전 기준 수집(화면 상태 코드 목록)
- [x] 3. Docker 이미지(Tomcat 9 + JDK 11)
- [x] 4. pom 버전, 컴파일 오류 수정
- [x] 5. XML 설정(MVC·Security·MyBatis·web.xml·로그)
- [x] 6. 기동, 회귀, 차이 수정
- [x] 7. sdd 기록, 커밋·푸시

## 검증 방법
`04_verify/03_architecture/21-spring5-java11.md`에 기록한다.
