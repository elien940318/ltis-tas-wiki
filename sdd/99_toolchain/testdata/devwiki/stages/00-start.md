<!--
title: [단계 보고서] 0단계 출발점: 원본 정리와 로컬 개발 환경
tags: 단계보고서, 0단계, 개발환경, 정리
by: admin
key: s00
req: R-001·003·004·005·006
summary: 외부 서버 의존(Redis·socket.io)과 알림을 걷어 내고, Docker로 누구나 같은 환경에서 띄우게 함
-->
# [단계 보고서] 0단계 출발점: 원본 정리와 로컬 개발 환경

| 항목 | 내용 |
|---|---|
| 기간 | 2026-11-22 |
| 요구사항 | R-001, R-003, R-004, R-005, R-006 |
| 로드맵 위치 | 로드맵(R-010)을 세우기 전. 원본을 그대로 띄우고 막히는 것부터 정리 |
| 다음 단계 | 작업 체계(R-002 등), 1단계 Maven |

## 1. 개선 (단계 배경 및 목적)
### 개요
원본은 공개 위키 엔진(GLiDER Wiki, GPL-3.0)이다. Eclipse 프로젝트로 `WebContent/WEB-INF/lib`에 jar 74개를 넣어 Tomcat 7·JDK 6~8에서 돌리던 구조였다. 처음 받았을 때 바로 실행할 방법이 없었다.
- 로컬에서 띄우려면 MySQL·Redis·외부 socket.io 서버가 모두 있어야 했다.
- 알림이 생길 때마다 Redis 연결을 기다려 요청이 최대 2초 늦어졌다.
- MySQL 5.7에서 전체 공간 보기의 제목이 비어 나왔다.

### 원인
- 원본은 업체 서버(gliderwiki.org)와 실시간 알림 서버를 함께 운영하는 전제로 만들어졌다.
- 개발 환경 문서가 없고, 설정 파일(`jdbc.properties`)에 접속 정보가 박혀 있었다.

## 2. 사용자 스토리 및 상세 요구사항 (단계 전후 구조)
- 개발자로서, 저장소를 받으면 명령 하나로 DB와 앱을 띄우고 싶다.
- 사용자로서, 글을 저장할 때 외부 서버 때문에 기다리고 싶지 않다.

```mermaid
flowchart LR
  subgraph 전["단계 전"]
    E1["Eclipse + Tomcat 7"] --> M1[("MySQL")]
    E1 --> R1[("Redis")]
    R1 --> S1["socket.io 알림 서버"]
  end
  subgraph 후["단계 후"]
    D2["docker compose"] --> A2["app 컨테이너"]
    D2 --> M2[("mysql 컨테이너")]
    A2 --> M2
    V2["VS Code F5"] -.디버거.-> A2
  end
```

## 3. 수용 기준 (단계 완료 기준)
- `docker compose --profile app up -d` 한 번으로 http://localhost:8080 이 열리고 개발 계정으로 로그인된다.
- Redis·알림 관련 코드·설정·jar가 없고, 알림을 만들던 기능(저장·공감·즐겨찾기·인맥·가입)은 그대로 동작한다.
- 전체 공간 보기에 공간 제목이 나온다.

## 4. 검증 시나리오 (단계 회귀)
1. DB 볼륨을 지우고(`down -v`) 다시 띄운다 → 스키마·기본 데이터·개발 계정이 생긴다.
2. 위키를 저장하고 공감·즐겨찾기를 누른다 → 지연 없이 저장된다.
3. 전체 공간 보기 → 제목·개설자·글 수가 보인다.

## 5. 기능 명세 및 설계 (요구사항별 핵심)
| 요구사항 | 핵심 변경 |
|---|---|
| R-001 | `NotificationComponent`(Redis PUBLISH)·채널 암호화·redis 설정과 jar 삭제 |
| R-003 | `docker-compose.yml`(MySQL 5.7 + Tomcat), initdb로 스키마·기본 데이터·개발 계정 |
| R-004 | 알림 저장·배지·목록·수신 설정과 자바 13개 파일 삭제 |
| R-005 | `.vscode` 작업·디버그 설정, 컴파일 실패 시 기동 중단, JPDA |
| R-006 | 파생 테이블 컬럼에 소문자 별칭(MySQL 5.7 `derived_merge`) |

## 6. 성능 목표 및 성공 지표
- 알림을 만들던 요청의 Redis 대기(최대 2초)가 없어졌다.
- 새 PC에서 첫 실행까지 걸리는 일이 "명령 하나"가 됐다(이 단계의 성공 지표).

## 7. 관련 산출물
- `README.md` 로컬 실행 절, `sdd/01_planning/06_iac/local-dev-environment.md`
- 기준선 문서 `sdd/02_plan/03_architecture/00-refactoring-baseline.md`(R-008, 이 단계 직후의 상태)

## 하위 보고서
{{children}}
