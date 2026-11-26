# 07. Maven 도입 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-011 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 (2026-11-22) |
| 이후 변경 | `21-spring5-java11`(라이브러리 버전, Tomcat 9), `24-spring-boot`(실행형 WAR), `29-react-foundation`(`pom.xml`에 React 화면 빌드 `frontend-maven-plugin`·WAR `webResources`, 앱 이미지에 `libatomic1`), `37-commons-io-upgrade`(commons-io 2.11.0), `48-jsp-sitemesh-removal`(flexjson과 `lib/repo` 삭제, 모든 의존성을 Central에서) |
| 작성일 | 2026-11-22 |
| 로드맵 | `06-refactoring-roadmap.md` 1단계 |
| 기획 문서 | `01_planning/03_architecture/runtime-architecture.md`, `01_planning/06_iac/local-dev-environment.md` |
| 구현 기록 | `03_build/03_architecture/07-maven.md` |
| 검증 기록 | `04_verify/03_architecture/07-maven.md` |

## 배경
빌드 도구가 없어서 jar 74개를 `WEB-INF/lib`에 직접 넣고 Eclipse 설정(`.classpath`)에 의존한다. 테스트 실행, 버전 업그레이드(4·5단계), 운영 이미지 빌드(10단계)가 모두 빌드 도구를 전제로 하므로 Maven을 먼저 도입한다.
**이 단계의 원칙은 동작을 바꾸지 않는 것이다.** 라이브러리 버전은 지금 jar와 같게 맞추고, 업그레이드는 4·5단계에서 한다.

## 범위
**포함**
- `pom.xml` (WAR 패키징, groupId `com.ltis`, artifactId `ltis-tas-wiki`, Java 소스·타깃 1.6 유지)
- 표준 디렉터리로 이동: `src/<패키지>` → `src/main/java`(Java)·`src/main/resources`(매퍼 XML, 메시지, 보안 설정), `WebContent` → `src/main/webapp`, `test` → `src/test/java`·`src/test/resources`
- `WEB-INF/lib`의 jar를 Maven 의존성으로 바꾼다. Maven Central에 같은 버전이 없는 jar는 저장소 안의 파일 저장소(`lib/repo`, Maven 디렉터리 구조)에 둔다
- 쓰지 않는 것 정리: `build/classes`(커밋된 Eclipse 산출물), HSQL 임베디드 DB 정의와 `databases/hsql`, 코드에서 참조하지 않는 jar(jodconverter, hsqldb, poi-examples, poi-excelant, spring-security-acl, OSGi 이름의 중복 Spring jar, log4jdbc4)
- Eclipse 설정 제거(`.classpath`, `.project`). VS Code Java 확장은 `pom.xml`로 프로젝트를 인식한다
- 앱 컨테이너와 검증 명령(B1, B2, B4)을 Maven 기반으로 전환. Maven 로컬 저장소는 named volume으로 캐시
- `.gitignore`에서 `test/` 제거(테스트가 `src/test`로 옮겨 가므로 모순 해소), `target/` 추가
- README, `runtime-architecture.md`, `local-dev-environment.md`, 검증 README, 회귀 기준 갱신

**제외**
- 라이브러리 버전 업그레이드(4·5단계)
- 패키지 이름 변경(`08-rename-package`), 테스트 정리(`09-test-cleanup`)
- 운영용 Dockerfile(10단계)

## 가정
- 런타임은 지금처럼 Tomcat 7 + JDK 8이다. Spring 3.0은 Java 8 바이트코드를 읽지 못하므로 `maven.compiler.source/target`은 1.6을 유지한다.
- 서블릿·JSP API는 Tomcat이 제공한다(`provided`, Servlet 3.0.1 / JSP 2.2).
- Maven Central에 없는 jar: DWR 3.0.0-rc2(Central에는 rc3, 3.0.0 이후만 있음), flexjson 1.9.2(Central에는 2.0 이후만 있음). 둘 다 바꾸면 응답 형식이 달라질 수 있어서 같은 jar를 `lib/repo`에 둔다. DWR은 3단계에서, flexjson은 4단계(Jackson 2 전환)에서 없앤다.
- 테스트 전용 `reflectionInjector.jar`(출처 불명, Central에 없음)는 Spring의 `ReflectionTestUtils`로 바꾼다(테스트 5개 파일).

## 완료 기준
- [x] `mvn package`로 WAR와 펼친 웹앱 폴더가 만들어진다(B1)
- [x] 앱 컨테이너가 Maven으로 빌드해 기동되고, Spring 컨텍스트 3개가 초기화된다(B2)
- [x] `mvn test`가 기준선과 같다: 테스트 클래스 23개, 30건 실행, 기존 실패 6건(B4)
- [x] 저장소에 `*.jar`가 `lib/repo`의 2개 외에는 없다. `build/`, `WebContent/`, `test/`, `.classpath`가 없다(B3)
- [x] 패키징된 `WEB-INF/lib`와 기존 jar 목록의 차이를 표로 남긴다(추가된 전이 의존성 포함)
- [x] 로그인, 공통 레이아웃, 위키 등록·수정, DWR 공감, 즐겨찾기, 공간 가입이 동작한다(F1~F4, S1)
- [x] 배포 환경이 없으므로 배포하지 않는다

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B2, B3, B4 | 빌드 방식과 클래스패스 전체가 바뀜 |
| ✅ | S1, S2, S3 | SiteMesh·JSTL·Security taglib jar가 의존성으로 바뀜 |
| ✅ | F1~F5 | Security, MyBatis, DWR, JSON 응답(Jackson·flexjson·json-lib) jar가 바뀜 |
| ✅ | D1 | 매퍼 XML이 `src/main/resources`로 옮겨 감 |
| ⛔ | F6, F7, F8 | 기준선과 같은 이유로 로컬 확인 불가 또는 범위 밖(남은 위험으로 기록) |
| ⛔ | D2 | 스키마 변경 없음(HSQL 정의만 삭제) |

## 실행 체크리스트
- [x] 1. jar 버전 조사와 Maven 좌표 매핑
- [x] 2. 디렉터리 이동(git mv), 삭제 대상 정리
- [x] 3. `pom.xml`, `lib/repo` 작성
- [x] 4. 앱 컨테이너(Dockerfile, run.sh, compose)와 VS Code 설정 전환
- [x] 5. 검증(B1~B4, 시나리오), WEB-INF/lib 비교
- [x] 6. 문서 갱신, sdd 기록, 커밋·푸시

## 현재 메모
- 첫 기동에서 HSQL 임베디드 DB 정의가 hsqldb jar 없이 실패했다 → 정의를 지움. 전이 의존성으로 들어온 aspectj·jdom 1.0·xml-apis·stax-api는 exclusion으로 뺐다.
- 디버그 환경변수와 로그 접두어를 `TASWIKI_DEBUG`, `[taswiki]`로 바꿨다(run.sh를 다시 쓰는 김에. 기준선 7장 "이름" 항목의 일부).
- jar 조사 결과(2026-11-22): `jackson-all-1.9.3`은 코드에서 직접 쓰지 않고 Spring의 `MappingJacksonHttpMessageConverter`만 쓰므로 `jackson-mapper-asl` 1.9.3으로 대체한다. `log4jdbc-remix`가 `net.sf.log4jdbc` 클래스를 모두 포함하므로 `log4jdbc4` jar는 필요 없다.
- `poi-ooxml-schemas`는 `xmlbeans`가 있어야 하는데 기존 lib에 없었다(XLSX 처리 시 런타임 오류가 났을 것). Maven은 전이 의존성으로 넣는다.

## 검증 방법
`04_verify/03_architecture/07-maven.md`에 기록한다.
