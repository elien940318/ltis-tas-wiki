<!--
title: [개선 보고서] R-011 Maven 도입
tags: 개선보고서, R-011, 1단계, Maven, 빌드
by: admin
stage: s02
req: R-011
summary: jar 74개를 Maven Central 의존성으로 바꾸고 표준 디렉터리로 옮김. 버전은 그대로, 업그레이드는 4·5단계
-->
# [개선 보고서] R-011 Maven 도입

| 항목 | 내용 |
|---|---|
| 요구사항 | R-011 (2026-11-22, 사용자 요청 1) |
| 단계 | 1단계 |
| 커밋 | `5e7592c` (780개 파일) |
| 작업 기록 | `sdd/*/03_architecture/07-maven.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
빌드 도구 없이 jar를 저장소에 넣어 두고 Eclipse가 컴파일했다.
### 원인
- 어느 jar가 어느 버전·출처인지 몰라 보안 업데이트·업그레이드를 할 수 없었다.
- 커밋된 `build/classes`의 매퍼 XML이 `src`와 내용이 달라 어느 쪽이 쓰이는지 헷갈렸다.
- HSQL 임베디드 DB 정의가 남아 있어 hsqldb jar를 빼면 기동이 실패했다(쓰는 곳 없음).

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 라이브러리를 `pom.xml` 한 곳에서 보고 바꾸고 싶다.
- 1단계 원칙: 버전은 기존 jar와 같게. 동작이 바뀌면 안 된다.

```mermaid
flowchart LR
  J["jar 74개"] -->|"대응표"| D["의존성: 런타임 63 + 테스트 4"]
  J -->|"Central에 없는 2개"| L["lib/repo (48에서 없어짐)"]
  B["build/classes, .classpath, .project, HSQL"] -->|"삭제"| X["없음"]
```

## 3. 수용 기준
- `mvn package`로 WAR가 만들어지고 기존과 같은 화면·기능이 동작한다.
- 앱 컨테이너가 `javac` 대신 Maven으로 빌드한다.

## 4. 검증 시나리오
1. 컨테이너에서 `mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target package` → 성공.
2. 로그인, 공간 보기, 위키 보기·저장, 첨부 → 전과 같다.

## 5. 기능 명세 및 설계
**개선 후** (`pom.xml` 첫 버전 머리)
```xml
<!-- 1단계(Maven 도입)의 원칙: 라이브러리 버전은 기존 WEB-INF/lib의 jar와 같게 둔다. 업그레이드는 로드맵 4·5단계. -->
<packaging>war</packaging>
<properties>
  <!-- Spring 3.0은 Java 8 바이트코드를 읽지 못한다. 4단계(Spring 5.3) 전까지 1.6 유지 -->
  <maven.compiler.source>1.6</maven.compiler.source>
  <spring.version>3.0.5.RELEASE</spring.version>
  <spring-security.version>3.0.5.RELEASE</spring-security.version>
</properties>
```
| 이전 | 이후 |
|---|---|
| `src/org/**/*.java` | `src/main/java/org/**` |
| `src/org/**`의 XML | `src/main/resources/org/**` |
| `WebContent/` | `src/main/webapp/` |
| `test/org/**` | `src/test/java/org/**` |

## 6. 성능 목표 및 성공 지표
- 지표: 저장소의 jar 74개 → 2개(Central에 없는 버전, 48에서 0개). 쿼리 변경 없음.

## 7. 관련 산출물
- `pom.xml`, `docker/app/Dockerfile`·`run.sh`, `README.md`, 검증 B1·B4
