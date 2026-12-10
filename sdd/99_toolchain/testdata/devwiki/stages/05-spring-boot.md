<!--
title: [단계 보고서] 5단계 Spring Boot 2.7.18(실행형 WAR·설정 외부화·Flyway·오류 응답)
tags: 단계보고서, 5단계, Boot, Flyway, Docker
by: admin
key: s05
req: R-015·030·039·044·020
summary: java -jar 하나로 뜨는 Boot 앱, 설정은 application.yml·환경 변수, 업로드는 데이터 폴더, 스키마는 Flyway, 헬스 체크
-->
# [단계 보고서] 5단계 Spring Boot 2.7.18

| 항목 | 내용 |
|---|---|
| 기간 | 2026-11-24 |
| 요구사항 | R-015(5단계 몫), R-030, R-039, R-044, R-020(5단계 몫) |
| 로드맵 위치 | 요청 2(Boot)의 뒤쪽. 5-1 기동 → 5-2 외부화 → 5-3 Flyway → 5-4 오류 응답·회귀 |
| 다음 단계 | 6단계 비밀번호 BCrypt·자체 계정 |

## 1. 개선 (단계 배경 및 목적)
### 개요
Docker 운영(최종 목표)에 맞게 "이미지 하나 + 환경 변수 + 데이터 볼륨"으로 뜨는 앱을 만들었다.
### 원인
- 설정이 WAR 안 properties 파일에 있어 환경마다 이미지를 다시 만들어야 했다.
- 업로드 파일을 웹앱 폴더(`getRealPath`)에 저장해 컨테이너를 바꾸면 사라졌다. 실행형 WAR에서는 `getRealPath`가 null이다.
- 스키마는 initdb SQL(첫 기동 한 번)뿐이라 기존 DB에 변경을 적용할 방법이 없었다.
- 리눅스(대소문자 구분)에서 오류 화면을 찾지 못해 404로 보였다.

## 2. 사용자 스토리 및 상세 요구사항 (단계 전후 구조)
- 운영자로서, 같은 이미지를 환경 변수만 바꿔 어디서든 띄우고, 업데이트하면 스키마가 자동으로 맞춰지길 원한다.

```mermaid
flowchart LR
  subgraph 전["단계 전"]
    T["외장 Tomcat 9"] --> W["WAR(web.xml, jdbc.properties)"]
    W --> U["webapp 폴더에 업로드"]
    I["initdb SQL(처음 한 번)"]
  end
  subgraph 후["단계 후"]
    J["java -jar app.war"] --> Y["application.yml + DB_* 환경 변수"]
    J --> V[("데이터 폴더 TASWIKI_DATA_DIR = 볼륨 app-data")]
    J --> F["Flyway V1.. 기동 때 적용"]
    J --> H["/actuator/health"]
  end
```

## 3. 수용 기준 (단계 완료 기준)
- `java -jar`로 기동, `Started TasWikiApplication`, `/actuator/health` UP(비로그인 허용은 이것만 추가).
- 업로드·임시 파일이 데이터 폴더에 저장되고 컨테이너를 다시 만들어도 남는다.
- 빈 DB에서 Flyway가 V1을 적용하고 초기 관리자가 생긴다. 기존 DB는 기준선으로 맞춘다.

## 4. 검증 시나리오 (단계 회귀)
1. `docker compose down -v` → `up` → Flyway V1·개발 시드 → 로그인.
2. 위키에 첨부를 올리고 앱 컨테이너를 다시 만든다 → 첨부가 남아 있다.
3. 없는 위키 번호 → 오류 화면(404 아님, 안내 문구).
4. 전체 회귀(5-4): 단위 테스트, F 시나리오.

## 5. 기능 명세 및 설계 (요구사항별 핵심)
| 요구사항 | 핵심 |
|---|---|
| R-015(5) | Boot 시작 클래스, `web.xml` → `TasWikiWebConfig`, XML은 `@ImportResource`, HikariCP·커넥터 8·logback·actuator |
| R-030 | `application.yml`·`DB_*`·`TASWIKI_DATA_DIR`, `TasWikiPaths`, `getRealPath` 교체 |
| R-039 | Flyway 7.15, `V1__baseline.sql`, 개발 계정은 반복 마이그레이션 `R__dev_seed.sql` |
| R-044 | 오류 뷰 이름 대소문자, 상태 코드(400·403·405·500), 스택 노출 제거 |
| R-020(5) | 헬스 체크, 데이터 볼륨(운영 이미지는 10단계) |

## 6. 성능 목표 및 성공 지표
- 커넥션 풀 DBCP → HikariCP. 기동 때 Flyway 검사(이미 적용된 버전은 체크섬만). 별도 부하 측정은 하지 않았다.
- 지표: 환경마다 다시 빌드하는 일 0, 컨테이너를 바꿔도 업로드 유지.

## 7. 관련 산출물
- `runtime-architecture.md` "Spring Boot 구성", `04_data/schema-management.md`, `06_iac/configuration.md`(R-073), `06_iac/local-dev-environment.md`

## 하위 보고서
{{children}}
