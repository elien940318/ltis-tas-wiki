# 07. Maven 도입 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-011 (`01_planning/01_feature/requirements.md`) |
| 이후 변경 | `21-spring5-java11`(라이브러리 버전, Tomcat 9), `24-spring-boot`(실행형 WAR), `29-react-foundation`(`pom.xml`에 React 화면 빌드 `frontend-maven-plugin`·WAR `webResources`, 앱 이미지에 `libatomic1`), `37-commons-io-upgrade`(commons-io 2.11.0), `48-jsp-sitemesh-removal`(flexjson과 `lib/repo` 삭제, 모든 의존성을 Central에서) |
| 계획 | `02_plan/03_architecture/07-maven.md` |
| 검증 | `04_verify/03_architecture/07-maven.md` |
| 날짜 | 2026-11-22 |

## 결과 요약
- 빌드는 Maven(`pom.xml`, `com.ltis:ltis-tas-wiki`, WAR)으로 한다. Java 소스·타깃 1.6, 라이브러리 버전은 기존 jar와 같다.
- 표준 디렉터리 구조로 옮겼다. 앱 컨테이너와 검증 명령이 Maven으로 빌드한다.
- 저장소의 jar는 `lib/repo`의 2개(Central에 없는 버전)와 런타임 데이터 `resource/data/patch/v101/framework-20130302.jar`(`PatchServiceRest`가 내려주는 파일)만 남았다.

## 디렉터리 이동
| 이전 | 이후 |
|---|---|
| `src/org/**/*.java` | `src/main/java/org/**` |
| `src/org/**`의 XML (매퍼 7개, 메시지 3개, 보안 설정 1개) | `src/main/resources/org/**` (클래스패스 경로는 같음) |
| `WebContent/` | `src/main/webapp/` |
| `test/org/**/*.java` | `src/test/java/org/**` |
| `test/org/**/*.html` (테스트 입력 3개) | `src/test/resources/org/**` |

## 삭제
| 대상 | 이유 |
|---|---|
| `WebContent/WEB-INF/lib/*.jar` 74개 | Maven 의존성으로 대체 |
| `build/classes` (매퍼·설정 XML 11개) | 커밋된 Eclipse 빌드 산출물. 내용이 `src`와 달랐음 |
| `.classpath`, `.project` | Eclipse 설정. IDE는 `pom.xml`을 불러온다. `.gitignore`에 추가 |
| `WEB-INF/databases/hsql/`, `databases/reference/hsql_info.sql` | HSQL 임베디드 DB 정의. 어디서도 쓰지 않음 |
| `applicationContext-jdbc.xml`의 `<jd:embedded-database id="hsqlDataSource">` | 위와 같음. hsqldb jar를 빼면 기동이 실패해서 함께 지움 (`MainController`의 HSQL 분기 주석은 그대로 둠) |

## jar → Maven 의존성 대응
기존 74개 → 런타임 `WEB-INF/lib` 63개 + 테스트 전용 4개.

| 기존 jar | Maven | 비고 |
|---|---|---|
| Spring 3.0.5 모듈 14개 (`spring-aop` … `spring-webmvc`, `spring-asm`, `spring-expression`, `spring-context-support`) | `org.springframework:*:3.0.5.RELEASE` | |
| `spring-oxm-3.0.6.RELEASE.jar` | `spring-oxm:3.0.5.RELEASE` | 다른 모듈과 버전을 맞춤 |
| `org.springframework.{aspects,jdbc,orm,transaction}-3.0.5` (OSGi 이름) | 없음 | jdbc·transaction은 `spring-jdbc`·`spring-tx`와 중복. aspects·orm은 쓰지 않음 |
| `spring-security-{core,web,config,taglibs}-3.0.5` | 같은 좌표 | core의 aspectj 전이 의존성 제외(기존에도 없었음) |
| `spring-security-acl-3.0.5` | 제외 | taglibs의 전이 의존성. acl 태그를 쓰지 않음 |
| `com.springsource.net.sf.cglib-2.1.3` | `cglib:cglib-nodep:2.1_3` | |
| `com.springsource.javax.validation-1.0.0.GA` | `javax.validation:validation-api:1.0.0.GA` | |
| `mybatis-3.0.6`, `mybatis-spring-1.0.2`, `mysql-connector-java-5.1.21-bin` | 같은 버전 | |
| `commons-{dbcp 1.4, pool 1.5.4, fileupload 1.2.1, io 1.4, lang 2.3, logging 1.1.1, net 3.0.1, codec 1.6, collections 3.2, beanutils 1.6}` | 같은 버전 | 전이 의존성 버전은 `dependencyManagement`로 고정 |
| `log4jdbc-remix-0.2.5` | `org.lazyluke:log4jdbc-remix:0.2.5` | |
| `log4jdbc4-1.2beta2` | 없음 | remix가 `net.sf.log4jdbc` 클래스를 모두 포함 |
| `dwr.jar` (3.0.0 RC2) | `org.directwebremoting:dwr:3.0.0-rc2` | **`lib/repo`** (Central에 없음) |
| `flexjson.jar` (1.9.2) | `net.sf.flexjson:flexjson:1.9.2` | **`lib/repo`** (Central에 없음) |
| `jackson-all-1.9.3` | `jackson-mapper-asl:1.9.3` (+`jackson-core-asl`) | 코드는 Spring 컨버터만 씀 |
| `json-lib-2.1-jdk15`, `ezmorph-1.0.4`, `gson-2.1`, `rome-1.0`, `jdom-1.1.3` | 같은 버전 | rome의 `jdom:jdom:1.0` 제외 |
| `sitemesh-2.4.2`, `jstl-1.2`, `javax.inject-1`, `guava-10.0.1`, `mail.jar`(1.4.3), `activation.jar`(1.1.1) | 같은 버전 | guava가 `jsr305-1.3.9`를 추가로 가져옴 |
| `httpclient`·`httpcore`·`httpmime`·`httpclient-cache`·`fluent-hc` 4.2.1 | 같은 버전 | |
| `poi`, `poi-ooxml`, `poi-ooxml-schemas`, `poi-scratchpad` 3.8 | 같은 버전 | `xmlbeans-2.3.0`, `dom4j-1.6.1`이 추가됨(아래). `xml-apis`, `stax-api`는 JRE에 있어 제외 |
| `poi-examples`, `poi-excelant`, `jodconverter-2.2.2`, `hsqldb` | 없음 | 참조 없음 |
| `log4j-1.2.15`, `slf4j-api`·`slf4j-log4j12` 1.6.4 | 같은 버전 | log4j pom의 jms·jmx 의존성 제외 |
| `junit-4.10`, `hamcrest-library-1.1`, `mockito-all-1.8.5`, `spring-test-3.0.5` | 같은 버전, `test` 범위 | 이제 WAR에 들어가지 않음 |
| `reflectionInjector.jar` (출처 불명, 테스트 전용) | 없음 | 테스트 4개 파일에서 Spring `ReflectionTestUtils.setField`로 대체 |
| (Tomcat 제공) 서블릿·JSP API | `javax.servlet-api:3.0.1`, `jsp-api:2.2`, `provided` | |

**새로 들어간 런타임 jar 3개**: `xmlbeans-2.3.0`, `dom4j-1.6.1`(POI가 XLSX를 처리할 때 필요. 기존 lib에는 없어서 관리자 사용자 일괄 등록에서 `.xlsx`를 쓰면 실패했을 것으로 보임), `jsr305-1.3.9`(guava의 어노테이션).

## 빌드·실행 구성
| 파일 | 내용 |
|---|---|
| `pom.xml` (신규) | 의존성, `build.dir` 속성(기본 `target`, 컨테이너에서는 `/tmp/target`), surefire는 `**/*Test.java`만 실행하고 실패해도 빌드를 멈추지 않음(기존 실패 6건이 있어서. `09-test-cleanup`에서 해제) |
| `lib/repo/` (신규) | Maven 디렉터리 구조의 파일 저장소. jar 2개와 최소 pom, `README.md` |
| `docker/app/Dockerfile` (신규) | `tomcat:7-jdk8` + `maven:3.9.9-eclipse-temurin-8`의 `/usr/share/maven` |
| `docker/app/run.sh` | `javac` → `mvn -B -q -DskipTests package`. 실패하면 `[taswiki] BUILD FAILED`로 종료. `/tmp/target/ltis-tas-wiki`를 ROOT로 복사. `GLIDER_DEBUG` → `TASWIKI_DEBUG`, 로그 접두어 `[taswiki]` |
| `docker-compose.yml` | app: `build: ./docker/app`, 이미지 `ltis-tas-wiki-dev-app`, volume `m2-cache:/root/.m2`. initdb 경로를 `src/main/webapp/...`로 |
| `.vscode/` | settings는 Maven 인식으로, 서블릿 jar 작업 삭제, 단위 테스트 작업 추가, launch `sourcePaths`는 `src/main/java` |
| `.gitignore` | `test/`(모순) 제거, `target/`, `.classpath`, `.project`, `.factorypath` 추가 |
| `EmployeeClient.java` | `main()`에서 쓰는 설정 파일 경로 문자열을 `src/main/webapp/...`으로 |

## 문서
`README.md`, `CLAUDE.md`, `01_planning/03_architecture/runtime-architecture.md`, `01_planning/06_iac/local-dev-environment.md`, `02_plan/10_test/regression_verification.md`, `04_verify/10_test/README.md`(B1·B2·B4를 Maven 명령으로), `03_build/06_iac/02-*`·`04-*`(이후 변경 메모).
