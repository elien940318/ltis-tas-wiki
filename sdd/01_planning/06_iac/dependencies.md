# 의존성·업그레이드 정책

최종 갱신: 2026-12-09 (R-073, `02_plan/03_architecture/72-maintenance-docs.md`)

## 1. 규칙
- **버전은 정확히 고정한다.** Maven은 `pom.xml`의 속성·버전, npm은 `frontend/package.json`의 정확한 버전과 `package-lock.json`(커밋)이다.
- **새 버전은 공개 후 2주가 지난 것만 쓴다**(npm·MCP 패키지 규칙, CLAUDE.md). Maven도 같은 기준을 따른다.
- 의존성은 모두 Maven Central·npm 레지스트리에서 받는다. 저장소에 jar를 넣지 않는다.
- 큰 화면 라이브러리(CodeMirror·Mermaid·highlight.js)는 그 화면에서만 불러온다(`import()`).
- 올릴 때는 그 라이브러리를 쓰는 기능의 회귀 항목(`02_plan/10_test/regression_verification.md`)과 B4를 돌린다.

## 2. 주요 버전과 고정한 이유

### 실행 환경
| 항목 | 버전 | 이유·메모 |
|---|---|---|
| Java | 11 | Java 17 + Boot 3 전환(R-031)은 보류(2026-12-07 사용자 결정, 당장 운영 문제 없음) |
| Spring Boot | 2.7.18 | 2.x 마지막. Boot 3은 Java 17·`jakarta.*`가 필요해 R-031과 함께 |
| Spring Framework / Security | 5.3.39 / 5.7.14 | Boot 2.7 계열. XML 설정을 `@ImportResource`로 가져온다 |
| 내장 Tomcat | 9(Boot 2.7 BOM) | 외장 Tomcat 9 배포도 유지(2026-11-26 사용자 결정) |
| MySQL 서버 | 5.7 | MySQL 8 전환(R-029)은 보류(2026-12-07 사용자 결정) |
| MySQL 커넥터 | `mysql-connector-j`(Boot BOM, 8.x) | 5.7 서버에 붙는다. URL 파라미터는 `configuration.md` |
| Flyway | **7.15.0** | Boot BOM의 8.5는 Community판에서 MySQL 5.7을 지원하지 않는다. MySQL 8 전환 때 BOM 버전 + `flyway-mysql`로 올린다 |
| 운영 이미지 기본 | `eclipse-temurin:11.0.33_10-jre-jammy` | 보안 패치는 이미지를 다시 빌드해야 반영된다(주기적으로 `docker/prod/build.sh`) |
| 개발 이미지 기본 | `tomcat:9.0-jdk11-temurin`, `maven:3.9.9-eclipse-temurin-11` | `docker/app/Dockerfile` |
| Node(빌드) | v26.13.1 | `frontend-maven-plugin`이 내려받는다(`pom.xml` `frontend.node.version`) |

### 서버 라이브러리
| 항목 | 버전 | 메모 |
|---|---|---|
| MyBatis / MyBatis-Spring | 3.5.16 / 2.1.2 | |
| flexmark | 0.64.8 | 마크다운 렌더러. **올리면 `converter/pom.xml`도 맞추고 F20을 돌린다** |
| OWASP Java HTML Sanitizer | 20261107.1 | 새니타이저. 허용 목록을 넓히면 `MarkdownRendererTest`의 XSS 사례도 늘린다. 올리면 변환기도 함께 |
| Jackson | 2.15.4 | |
| commons-fileupload / commons-io | 1.5 / 2.11.0 | commons-io 1.4는 fileupload 1.5와 맞지 않았다(R-050) |
| Gson | 2.1 | 옛 코드가 직접 쓴다. Boot의 Gson 자동 설정은 끈다 |
| 옛 라이브러리 | commons-lang 2.3, commons-collections 3.2, commons-beanutils 1.6, commons-codec 1.6, commons-net 3.0.1, guava 10.0.1 | 원본에서 온 오래된 버전이다. 쓰는 곳을 정리하면서 없애거나 올린다(보안 공지를 확인한다) |
| 테스트 | JUnit 4.13.2, Mockito 1.8.5(`mockito-all`) | Mockito 1.x는 `Map`·`Integer`를 돌려주는 메서드의 기본값이 빈 맵·0이라 "없음"을 명시해야 한다 |

### 화면 라이브러리 (`frontend/package.json`)
| 항목 | 버전 |
|---|---|
| React / React DOM / React Router | 19.3.1 / 19.3.1 / 7.18.5 |
| Mantine(core·hooks·notifications) | 9.8.0 |
| TanStack Query | 5.107.1 |
| CodeMirror(`@uiw/react-codemirror` 4.25.12, state 6.7.6, view 6.43.15, lang-markdown·language-data 6.5.2) | |
| Mermaid / highlight.js | 12.3.0 / 11.11.1 |
| 빌드·테스트: Vite 8.3.7, TypeScript 5.9.3, Vitest 5.1.0, jsdom 31.0.0, Testing Library | |

## 3. 보안 패치 확인 방법
- **Maven**: 분기마다 OWASP Dependency-Check 같은 도구로 `pom.xml`을 검사하거나, 주요 라이브러리(Spring, Jackson, commons-fileupload, MySQL 커넥터, 새니타이저)의 보안 공지를 확인한다. Boot 2.7은 공개 지원이 끝난 계열이라 Spring 쪽 패치는 Boot 버전이 아니라 개별 속성(`spring.version` 등)으로 올려야 할 수 있다.
- **npm**: `frontend`에서 `npm audit`(PC의 Node)로 확인한다. 올릴 때 2주 규칙을 지키고 `package-lock.json`을 커밋한다.
- **이미지**: 기본 이미지의 OS 패치는 다시 빌드해야 들어온다. 매월 다시 빌드하는 것을 권한다(`operations.md` 정기 점검).
- 결과와 조치는 요구사항 대장에 등록해 작업으로 처리한다.

## 4. 보류된 큰 전환
| 요구사항 | 내용 | 상태 |
|---|---|---|
| R-029 | MySQL 8 전환(Flyway 8.5 + `flyway-mysql`, 커넥터 설정 점검) | 보류(2026-12-07) |
| R-031 | Java 17 + Spring Boot 3(Spring 6, `jakarta.*`, Security 6 설정) | 보류(2026-12-07) |
| R-035 | 다른 프로젝트 로그인 계정 연동 | 접수(방식 미정) |
