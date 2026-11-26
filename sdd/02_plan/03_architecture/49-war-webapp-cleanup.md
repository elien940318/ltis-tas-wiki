# 49. 실행형 WAR 유지와 webapp 의존 정리 (9단계 9-5, 3/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015, R-019 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-5 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `48-jsp-sitemesh-removal`, `24-spring-boot`, `29-react-foundation` |
| 작성일 | 2026-11-26 |
| 구현 기록 | `03_build/03_architecture/49-war-webapp-cleanup.md` |
| 검증 기록 | `04_verify/03_architecture/49-war-webapp-cleanup.md` |

## 사용자 결정 (2026-11-26, 49 시작 때)
- 9-5를 나눌 때 49는 "실행형 JAR 전환"이었다. 시작하면서 다시 정했다.
  - **외장 Tomcat 배포(WAR)를 유지한다.** 그래서 JAR로 바꾸지 않고 **실행형 WAR 하나를 계속 만든다**(`java -jar`와 외장 Tomcat 둘 다).
  - 49에서는 webapp 폴더에 기대는 부분을 걷어 내어, 나중에 JAR로 바꿀 때 pom만 고치면 되게 한다.
- `src/main/webapp/WEB-INF/databases`의 원본 DB 참고 파일(ERMaster ERD 5개, 참고 SQL 3개)은 **sdd로 옮긴다**.

## 조사 결과 (지금 동작)
- 패키징은 `war`(`spring-boot-maven-plugin` repackage, 내장 Tomcat은 `provided`). `TasWikiApplication`이 `SpringBootServletInitializer`를 상속한다.
- React 빌드 결과는 `maven-war-plugin`의 `webResources`로 WAR 루트 `/app/`에 들어간다.
  - `FrontendController`는 `ServletContext.getResourceAsStream("/app/index.html")`로 읽는다.
  - `/app/assets/**`는 `ServletContextResource("/app/assets/")`에서 내려 준다.
- `application.yml`의 `server.servlet.register-default-servlet: true`는 JSP·정적 파일 때문이었다. 48에서 둘 다 없어졌다.
- `src/main/webapp`에 남은 것: `META-INF/MANIFEST.MF`(빈 매니페스트), `WEB-INF/databases`(앱이 쓰지 않는 원본 참고 파일).
- `docker/app/run.sh`는 `java -jar ltis-tas-wiki.war`로 실행한다. 이 부분은 그대로다.

## 범위
### A. 화면 빌드 위치
- `maven-resources-plugin`에 실행을 더해 React 빌드 결과(`${build.dir}/frontend-dist`)를 클래스패스 `app/`(WAR 안 `WEB-INF/classes/app/`)로 복사한다. `maven-war-plugin`의 `webResources`는 지운다.
- `FrontendController`: 시작 파일을 클래스패스 `app/index.html`에서 읽는다.
- `TasWikiWebConfig.frontendAssetResourceHandler`: `classpath:/app/assets/`에서 내려 준다(캐시 1년은 그대로).
- WAR 루트에 있던 `/app/index.html`·`/app/assets/*`가 없어진다. 따라서 외장 Tomcat의 기본 서블릿이 화면 파일을 보안 설정 밖에서 내려 줄 수 없다.

### B. webapp 정리
- `register-default-servlet: false`(내장 Tomcat).
- `src/main/webapp/WEB-INF/databases` → `sdd/01_planning/04_data/legacy-db/`(README로 "참고용, 스키마 기준은 Flyway"를 적는다).
- `src/main/webapp/META-INF/MANIFEST.MF`는 지운다(WAR 플러그인이 만든다). `src/main/webapp` 폴더가 없어진다.
- `SpringBootServletInitializer`는 남기고 주석에 사용자 결정을 적는다.
- 남은 주석 정리: `applicationContext-servlet.xml`의 `${webappRoot}`, `application.yml`.

### C. 외장 Tomcat 확인 도구
- `sdd/99_toolchain/war/external-tomcat.sh`(새): 앱 이미지(Tomcat 9 + JDK 11 + Maven) 안에서 WAR를 빌드해 Tomcat `webapps/ROOT.war`로 띄운다. 개발 DB(compose 네트워크)에 붙여 다음을 curl로 확인한다.
  - 헬스 200.
  - 로그인 화면 200, 화면 파일 200, 비로그인 다른 화면 302.
  - 오류 화면 HTML 404, 없는 API JSON 404.
  - WAR 루트 경로로 화면 파일을 직접 열 수 없다.

### D. 문서
- `runtime-architecture.md`(실행·빌드·프런트엔드 절), `local-dev-environment.md`(필요하면), 대장·로드맵(9-5 끝, 49 범위 변경), 회귀(F34), `CLAUDE.md`(스택 설명).
- 앞 작업 `이후 변경`: 24(WAR·기본 서블릿), 29(화면 빌드 위치).

## 완료 기준
- 실행형 WAR가 `java -jar`(Docker)와 외장 Tomcat 9 모두에서 뜨고, React 화면·화면 파일·오류 화면·API가 동작한다.
- `src/main/webapp`이 없다. 화면 파일은 `WEB-INF/classes/app/`에 있다.
- 검증 결과: B4 실패 0, 권한 행렬 `!!` 0, 브라우저 전 단계 FAIL 0, 외장 Tomcat 확인 통과.

## 회귀 범위
- B1·B2·B3·B4, S4, F11·F12·F16(보안: 화면 파일·로그인 전 화면), F13, F21~F33(React 화면 전부), 새 F34.
- 배포하지 않는다.

## 실행 체크리스트
- [x] A 화면 빌드 위치
- [x] B webapp 정리
- [x] C 외장 Tomcat 확인 도구
- [x] D 문서
- [x] 검증
- [x] 기록·커밋·푸시

## 메모
- 옛 `<resources mapping="/resource/**">`(할 일이 없어진 태그)도 B에서 지웠다. 이 태그가 `HttpRequestHandlerAdapter`를 등록하고 있어서 어댑터를 명시했다(외장 Tomcat 확인에서 찾음).
- 이 작업으로 9단계(나머지 화면 React 전환, JSP 제거)가 끝났다.
