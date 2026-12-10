<!--
title: [개선 보고서] R-003 로컬 Docker 개발 환경(MySQL + 앱)
tags: 개선보고서, R-003, 0단계, Docker, 개발환경
by: admin
stage: s00
req: R-003
summary: docker compose 한 번으로 MySQL 5.7과 앱을 띄우고 개발 계정 2개를 만듦
-->
# [개선 보고서] R-003 로컬 Docker 개발 환경(MySQL + 앱)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-003 (2026-11-22) |
| 단계 | 0단계 출발점 |
| 커밋 | `ae9cc0a` |
| 작업 기록 | `sdd/*/06_iac/02-local-mysql-container.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
원본은 웹 인스톨러로 DB를 만들고 `jdbc.properties`를 직접 고쳐 쓰는 방식이었다. PC마다 MySQL 버전·문자셋·대소문자 설정이 달라 같은 결과를 내기 어려웠다.
### 원인
- 원본 DDL은 테이블 이름이 대문자, 매퍼 SQL은 소문자다 → 리눅스 MySQL에서는 `lower_case_table_names=1`이 꼭 필요하다.
- 5.7 기본 `sql-mode`(strict, `ONLY_FULL_GROUP_BY`)가 원본 쿼리와 맞지 않는다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 저장소만 받으면 같은 DB·같은 계정으로 앱을 띄우고 싶다.
- DB 볼륨을 지우면 언제든 처음 상태로 돌아가야 한다.

```mermaid
flowchart TB
  C["docker compose --profile app up -d"] --> M[("mysql 5.7")]
  M -->|"처음 한 번"| I1["01 스키마 43개 테이블"] --> I2["02 개발 계정"] --> I3["03 기본 데이터"] --> I4["04 기본 그룹 가입"]
  C --> A["app: tomcat 7 + 컴파일 + ROOT 배포"]
  A -->|"healthy 뒤 기동"| M
```

## 3. 수용 기준
- `docker compose --profile app up -d` 뒤 http://localhost:8080 에서 `admin@taswiki.local`·`user@taswiki.local`(비밀번호 `taswiki1234`)로 로그인된다.
- `down -v` 후 다시 띄우면 처음 상태로 돌아간다.

## 4. 검증 시나리오
1. `docker compose --profile app down -v` → `up -d` → `mysql`이 healthy가 된 뒤 앱이 뜬다.
2. 관리자 계정으로 로그인 → 관리자 메뉴가 보인다.
3. 일반 계정으로 로그인 → 기본 그룹 공간이 보인다.

## 5. 기능 명세 및 설계
**개선 후** (`docker-compose.yml` 첫 버전 요약)
```yaml
services:
  mysql:
    image: mysql:5.7
    command:
      - --character-set-server=utf8
      - --lower_case_table_names=1   # DDL은 대문자, 매퍼 SQL은 소문자 테이블 이름을 씀
      - --sql-mode=NO_ENGINE_SUBSTITUTION   # 5.7 기본 strict / ONLY_FULL_GROUP_BY는 레거시 쿼리와 맞지 않음
    volumes:
      - mysql-data:/var/lib/mysql
      - ./WebContent/WEB-INF/databases/mysql/table_definition_utf-8.sql:/docker-entrypoint-initdb.d/01-schema.sql:ro
      - ./docker/mysql/initdb/02-dev-users.sql:/docker-entrypoint-initdb.d/02-dev-users.sql:ro
  app:
    image: tomcat:7-jdk8
    profiles: ["app"]
    depends_on:
      mysql:
        condition: service_healthy
```
- 이후 바뀜: Maven 이미지(R-011), Tomcat 9·JDK 11(R-015), initdb 대신 Flyway(R-039), 실행형 WAR `java -jar`(5단계).

## 6. 성능 목표 및 성공 지표
- 새 PC 준비: Docker 설치 + 명령 하나. 쿼리 변경 없음(실행 계획 해당 없음).

## 7. 관련 산출물
- `README.md` 로컬 실행, `sdd/01_planning/06_iac/local-dev-environment.md`
