<!--
title: [개선 보고서] R-020 Docker 기반 운영(운영 이미지 JRE 11 + 실행형 WAR)
tags: 개선보고서, R-020, 10단계, Docker, 운영
by: admin
stage: s10
req: R-020
summary: 밖에서 빌드한 WAR를 JRE 11 이미지에 복사, 루트가 아닌 사용자·헬스 체크·데이터 볼륨, compose는 앱만(DB는 밖)
-->
# [개선 보고서] R-020 Docker 기반 운영(운영 이미지 JRE 11 + 실행형 WAR)

| 항목 | 내용 |
|---|---|
| 요구사항 | R-020 (5단계 몫 2026-11-24, 10단계 2026-11-26) |
| 단계 | 10단계 |
| 커밋 | `798f7c1` |
| 작업 기록 | `sdd/*/06_iac/51-production-image.md`, 규칙 `sdd/01_planning/06_iac/production-image.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
프로젝트의 최종 목표는 Docker 운영이다. 운영 서버에 올릴 이미지와 실행 파일을 만들었다.
### 원인 (결정)
- 사용자 결정: JRE 11 + 실행형 WAR(49에서 외장 Tomcat 배포도 유지하려고 JAR 대신 WAR), WAR는 밖에서 빌드해 복사(멀티스테이지 아님), 운영 compose는 앱만(DB는 밖).

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, 이미지 하나·`.env` 하나·볼륨 하나로 앱을 띄우고 상태를 헬스 체크로 보고 싶다.

```mermaid
sequenceDiagram
  participant O as 운영자
  participant B as build.sh
  participant D as Docker
  O->>B: bash docker/prod/build.sh
  B->>B: mvn package(앱 컨테이너 이미지로)
  B->>D: docker build(JRE + app.war)
  O->>D: docker compose up -d(.env)
  D->>D: HEALTHCHECK /actuator/health
```

## 3. 수용 기준
- 이미지는 JRE만, 사용자 `taswiki`(uid 10001), `/data` 볼륨, 헬스 체크.
- 스모크 도구가 기동·헬스·로그인·화면 파일을 확인한다.

## 4. 검증 시나리오
1. `bash docker/prod/build.sh` → 이미지 생성.
2. `.env` 채우고 `docker compose -f docker/prod/docker-compose.yml up -d` → healthy.
3. `bash sdd/99_toolchain/prod/smoke.sh` → 통과.

## 5. 기능 명세 및 설계
**개선 후** (`docker/prod/Dockerfile` 요지)
```dockerfile
FROM eclipse-temurin:11.0.33_10-jre-jammy
RUN groupadd --system --gid 10001 taswiki \
 && useradd --system --uid 10001 --gid taswiki --home-dir /app --shell /usr/sbin/nologin taswiki \
 && mkdir -p /app /data && chown taswiki:taswiki /data
COPY --chown=taswiki:taswiki ltis-tas-wiki.war /app/app.war
ENV SPRING_PROFILES_ACTIVE=prod TASWIKI_DATA_DIR=/data TZ=Asia/Seoul \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.security.egd=file:/dev/./urandom"
USER taswiki
VOLUME ["/data"]
HEALTHCHECK --interval=30s --timeout=5s --start-period=120s --retries=3 \
  CMD curl -fs http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.war"]
```

## 6. 성능 목표 및 성공 지표
- 기동 대기 120초 안에 healthy. 메모리는 컨테이너 한도의 75%.
- 배포 환경(DEV/PROD)은 아직 없다(배포하지 않음).

## 7. 관련 산출물
- `production-image.md`, `operations.md`(백업·복원·업그레이드), 운영 매뉴얼 공간
