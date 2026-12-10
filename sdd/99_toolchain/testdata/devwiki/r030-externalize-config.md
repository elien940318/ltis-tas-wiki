<!--
title: [개선 보고서] R-030 설정·업로드 경로 외부화(application.yml·환경 변수·데이터 폴더)
tags: 개선보고서, R-030, 5단계, 설정, Docker
by: admin
stage: s05
req: R-030
summary: WAR 안 properties의 DB 접속 정보를 환경 변수로, 웹앱 폴더에 쓰던 업로드를 데이터 폴더(Docker 볼륨)로
-->
# [개선 보고서] R-030 설정·업로드 경로 외부화

| 항목 | 내용 |
|---|---|
| 요구사항 | R-030 (2026-11-24) |
| 단계 | 5단계(5-2) |
| 커밋 | `9902d12`, `76e8219` |
| 작업 기록 | `sdd/*/03_architecture/24-spring-boot.md` "5-2" |

## 1. 개선 (개발 배경 및 목적)
### 개요
DB 접속 정보가 `jdbc.properties`에, 업로드 파일이 웹앱 폴더(`/resource/real`, `/resource/temp`)에 있었다.
### 원인
- 설정을 바꾸려면 WAR를 다시 만들어야 했다.
- 업로드 위치를 `ServletContext.getRealPath("/")`로 구했다. 실행형 WAR에서는 null이고, 컨테이너를 다시 만들면 파일이 사라진다.

## 2. 사용자 스토리 및 상세 요구사항
- 운영자로서, DB 주소·계정을 환경 변수로 넘기고 업로드 파일은 볼륨에 두고 싶다.
- 업로드 주소(`/resource/real/**`)는 그대로 둔다(이미 저장된 본문이 이 주소를 쓴다).

```mermaid
flowchart LR
  E["DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD"] --> Y["application.yml"]
  D["TASWIKI_DATA_DIR"] --> P["TasWikiPaths: temp/, real/"]
  P --> V[("Docker 볼륨 app-data")]
  R["/resource/real/** 요청"] --> H["ResourceHttpRequestHandler(데이터 폴더)"]
```

## 3. 수용 기준
- `jdbc.properties`가 없고 환경 변수로 접속한다. 기본값은 로컬 개발용.
- `getRealPath`를 쓰는 코드가 없다(CLAUDE.md 규칙). 업로드·임시 파일은 데이터 폴더.

## 4. 검증 시나리오
1. `DB_HOST`를 바꿔 기동 → 그 DB에 붙는다.
2. 첨부 업로드 → 데이터 폴더 `real/`에 생긴다 → 컨테이너 재생성 → 첨부가 열린다.

## 5. 기능 명세 및 설계
**개선 전** (`WikiController` 등 9곳)
```java
String realPath = request.getSession().getServletContext().getRealPath("/");
```
**개선 후**
```java
String filePath = TasWikiPaths.realRoot() + File.separator;
```
```yaml
spring:
  datasource:
    url: jdbc:mysql://${DB_HOST:127.0.0.1}:${DB_PORT:3306}/${DB_NAME:glider}?zeroDateTimeBehavior=CONVERT_TO_NULL&useSSL=false&...
```
- 지금은 첨부 주소가 `/api/files/{저장 이름}` 하나다(8단계, 권한 검사).

## 6. 성능 목표 및 성공 지표
- 해당 없음(설정·경로). 지표: 환경 변경 때 재빌드 0.

## 7. 관련 산출물
- `06_iac/configuration.md`(환경 변수 표), `runtime-architecture.md`, 운영 절차서 백업(DB + 데이터 볼륨)
