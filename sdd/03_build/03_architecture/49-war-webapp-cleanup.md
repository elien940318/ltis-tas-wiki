# 49. 실행형 WAR 유지와 webapp 의존 정리 (9단계 9-5, 3/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015, R-019 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `48-jsp-sitemesh-removal`, `24-spring-boot`, `29-react-foundation` |
| 계획 | `02_plan/03_architecture/49-war-webapp-cleanup.md` |
| 검증 | `04_verify/03_architecture/49-war-webapp-cleanup.md` |
| 날짜 | 2026-11-26 |

## 결과 요약
사용자 결정에 따라 외장 Tomcat 배포를 유지하므로 JAR로 바꾸지 않고 실행형 WAR를 그대로 만든다. 대신 webapp 폴더에 기대던 부분을 걷어 냈다.

- React 화면 파일은 클래스패스 `app/`(WAR 안 `WEB-INF/classes/app/`)에서 내려 준다. 실행형 WAR·외장 Tomcat에서 같게 동작하고, 나중에 JAR로 바꿀 때 pom만 고치면 된다.
- `src/main/webapp`이 없어졌다. 원본 DB 참고 파일은 sdd로 옮겼다.
- 외장 Tomcat 9에 올려 확인하는 도구를 만들었다. 이 도구가 아래의 숨은 의존을 찾았다.

## A. 화면 빌드 위치
| 파일 | 내용 |
|---|---|
| `pom.xml` | `maven-resources-plugin`에 `copy-frontend-dist`(`process-resources`)를 더해 `${build.dir}/frontend-dist`를 `${project.build.outputDirectory}/app`으로 복사한다(`-Dskip.frontend=true`면 건너뜀). `maven-war-plugin`의 `webResources`(WAR 루트 `/app/`)를 지우고 `failOnMissingWebXml=false`만 둔다 |
| `web/frontend/FrontendController` | 시작 파일을 클래스 로더의 `app/index.html`에서 읽는다(전에는 `ServletContext.getResourceAsStream("/app/index.html")`). 시험용 생성자(클래스 로더)를 더했다 |
| `TasWikiWebConfig` | `/app/assets/**` 리소스 핸들러의 위치를 `ClassPathResource("app/assets/")`로. `ServletContext` 인자를 지웠다 |
| `FrontendControllerTest` | 임시 폴더만 보는 `URLClassLoader`로 시작 파일을 찾는다(2건 그대로) |

## B. webapp 정리
| 파일 | 내용 |
|---|---|
| `application.yml` | `server.servlet.register-default-servlet: false`(JSP·WAR 루트 정적 파일이 없다) |
| `applicationContext-servlet.xml` | 옛 `<resources mapping="/resource/**" location="/resource/">`(48에서 폴더가 없어져 할 일이 없음)를 지웠다. **이 태그가 `HttpRequestHandlerAdapter`를 몰래 등록하고 있었다.** 그래서 지우자 리소스 핸들러(`/app/assets/**`·`/resource/real/**`·`/resource/temp/**`)가 500 "No adapter for handler"였다. 외장 Tomcat 확인에서 찾았고 어댑터를 명시적으로 등록했다 |
| `src/main/webapp/WEB-INF/databases` | `sdd/01_planning/04_data/legacy-db/`로 옮겼다(`erd/*.erm` 5개, `reference/*.sql` 3개, `git mv`). README에 "참고용, 스키마 기준은 Flyway, 계정 예시를 운영에 쓰지 않음"을 적었다 |
| `src/main/webapp/META-INF/MANIFEST.MF` | 지웠다(빈 매니페스트, WAR 플러그인이 만든다). `src/main/webapp` 폴더가 없어졌다 |
| `TasWikiApplication` | `SpringBootServletInitializer`는 유지하고 주석에 사용자 결정과 확인 도구를 적었다 |

## C. 외장 Tomcat 확인 도구
- `sdd/99_toolchain/war/external-tomcat.sh`(새)와 README.
  - 앱 이미지 안에서 `mvn package` → `webapps/ROOT.war` → `catalina.sh start`. 개발 DB에 붙인다.
  - curl로 14가지를 확인하고, 끝에 ERROR·SEVERE 로그 수를 센다.

## D. 문서
- `runtime-architecture.md`(실행·빌드 표, 웹앱 폴더 경로, 프런트엔드 주소·빌드), `CLAUDE.md`(스택, `getRealPath` 규칙의 클래스패스).
- 회귀 F34, 대장(49 시작 결정·완료, R-019 9-5 완료), 로드맵(9-5 완료), `sdd/README.md`.
- 앞 작업 `이후 변경`: 24, 29.

## 메모
- 외장 Tomcat에서는 `application.yml`의 내장 Tomcat 전용 `server.*` 설정(포트·인코딩 강제·세션 추적 등)이 적용되지 않는다. 확인 도구에서는 이동 주소에 `jsessionid`가 붙지 않았다.
- 9단계(나머지 화면 React 전환, JSP 제거)의 하위 작업이 모두 끝났다.
