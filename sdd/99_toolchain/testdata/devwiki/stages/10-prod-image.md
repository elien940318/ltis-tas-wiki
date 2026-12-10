<!--
title: [단계 보고서] 10단계 시크릿 분리·운영용 Docker 이미지
tags: 단계보고서, 10단계, Docker, 운영, 보안
by: admin
key: s10
req: R-020·028
summary: JRE 11 + 실행형 WAR 운영 이미지(루트가 아닌 사용자, 헬스 체크), 시크릿은 저장소 밖 .env, prod는 빠지면 기동 거부
-->
# [단계 보고서] 10단계 시크릿 분리·운영용 Docker 이미지

| 항목 | 내용 |
|---|---|
| 기간 | 2026-11-26 |
| 요구사항 | R-020(운영 이미지), R-028(시크릿 분리·키 교체) |
| 로드맵 위치 | 최종 목표(Docker 운영)의 배포 단위 |
| 다음 단계 | 11단계 DB 정리 |

## 1. 개선 (단계 배경 및 목적)
### 개요
개발용 앱 컨테이너는 Tomcat 9 + JDK + Maven으로 소스를 매번 빌드한다. 운영에는 작고 고정된 이미지가 필요하다.
### 원인
- 개발 이미지는 크고(빌드 도구 포함), 루트로 돈다.
- 저장소에 원본의 키(`we.active.key`, `activekey.txt`)와 메일 비밀번호 흔적이 있었다(이력 포함).

## 2. 사용자 스토리 및 상세 요구사항 (단계 전후 구조)
- 운영자로서, WAR를 한 번 빌드해 이미지에 넣고 `.env`만 바꿔 띄우고 싶다. DB는 밖에 둔다.

```mermaid
flowchart LR
  subgraph 개발
    D1["tomcat 9 + JDK 11 + Maven"] -->|"기동마다 mvn package"| D2["java -jar"]
  end
  subgraph 운영
    B["build.sh: 밖에서 WAR 빌드"] --> I["eclipse-temurin 11 JRE + app.war, 사용자 taswiki"]
    E["docker/prod/.env(git 제외)"] --> I
    I --> V[("/data 볼륨")]
    I --> DB[("외부 MySQL")]
  end
```

## 3. 수용 기준 (단계 완료 기준)
- `bash docker/prod/build.sh` → 이미지, `docker/prod/docker-compose.yml` → 앱만 기동, `bash sdd/99_toolchain/prod/smoke.sh` 통과.
- `prod` 프로필은 DB 접속·자동 로그인 키가 없거나 비거나 짧으면 기동하지 않는다(메시지에 값 없이 이름만).
- 저장소·이미지에 시크릿이 없다.

## 4. 검증 시나리오 (단계 회귀)
1. `.env` 없이 기동 → "운영 설정이 빠졌습니다(prod 프로필): DB_HOST, …" 로 종료.
2. `.env`를 채우고 기동 → 헬스 체크 healthy → 로그인.
3. 컨테이너 안 프로세스 사용자 → `taswiki`(루트 아님).

## 5. 기능 명세 및 설계 (요구사항별 핵심)
| 요구사항 | 핵심 |
|---|---|
| R-020 | `docker/prod/Dockerfile`·`build.sh`·`docker-compose.yml`, 헬스 체크, 데이터 볼륨, 루트가 아닌 사용자 |
| R-028 | 쓰지 않던 키 삭제, `ProdConfigCheck`, `.env.example`, git 이력은 다시 쓰지 않고 무효 기록(사용자 결정) |

## 6. 성능 목표 및 성공 지표
- JVM 메모리는 컨테이너 한도의 75%(`-XX:MaxRAMPercentage=75`). 빌드 도구가 없는 JRE 이미지.

## 7. 관련 산출물
- `sdd/01_planning/06_iac/production-image.md`, 운영 절차서 `06_iac/operations.md`, 설정 표 `06_iac/configuration.md`

## 하위 보고서
{{children}}
