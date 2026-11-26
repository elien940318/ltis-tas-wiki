# 51. 운영용 Docker 이미지와 시크릿 분리 (10단계) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-020, R-028 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 10단계 (`06-refactoring-roadmap.md` 4장) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `24-spring-boot`(실행형 WAR·환경 변수·데이터 폴더), `49-war-webapp-cleanup`(WAR 유지), `13-remove-web-installer`(초기 관리자) |
| 작성일 | 2026-11-26 |
| 구현 기록 | `03_build/06_iac/51-production-image.md` |
| 검증 기록 | `04_verify/06_iac/51-production-image.md` |

## 사용자 결정 (2026-11-26, 10단계 시작 때)
로드맵 7장에는 10단계 항목이 없었다. 10단계 표의 "실행형 JAR"가 49 결정(WAR 유지)과 맞지 않아 다시 정했다.
- 이미지: **JRE 11 + 실행형 WAR(`java -jar`)**, 컨테이너 1개.
- 빌드: **밖에서 WAR를 빌드해 이미지에 복사**한다. 사내망에서 Maven·npm 접속이 막혀도 WAR 파일만 가져가 이미지를 만들 수 있다.
- DB: 운영 compose에는 **앱만** 둔다. DB는 밖(사내 MySQL)에 환경 변수로 붙인다.
- git 이력: **다시 쓰지 않는다**. 남은 값이 효력이 없음을 기록한다.

## 조사 결과 (지금 동작)
- `config.properties`
  - 앱이 읽는 값은 `file.maxSize`(첨부 크기 MB) 하나뿐이다.
  - `we.active.key`·`we.email`·`server.domain`은 아무도 읽지 않는다. 원본 설치 마법사 흔적이다.
- 저장소 루트의 `activekey.txt`도 쓰는 곳이 없다.
- `application.yml`
  - DB 접속에 개발 기본값이 있다(`DB_HOST:127.0.0.1`, `DB_USERNAME:root`, `DB_PASSWORD:pass`). 운영에서 빠뜨리면 그 값으로 접속을 시도한다.
  - `prod` 프로필은 로그 수준만 바꾼다.
- 자동 로그인 키(`TASWIKI_REMEMBER_ME_KEY`)가 없으면 무작위 키를 만들고 WARN을 남긴다. 그러면 재시작할 때마다 자동 로그인이 풀린다.
- 초기 관리자(`InitialAdminCreator`)는 회원이 한 명도 없을 때 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`로 만든다.
- 개발 계정 시드(`docker/flyway-dev`)는 compose 앱 서비스의 `SPRING_FLYWAY_LOCATIONS`로만 더한다. WAR에는 없다.
- 개발 이미지(`docker/app`)는 Tomcat 9 + JDK 11 + Maven이고 실행할 때마다 소스를 빌드한다. 운영용이 아니다.
- 데이터 폴더(`TASWIKI_DATA_DIR`)와 헬스 체크(`/actuator/health`)는 5단계에서 준비됐다.

## 범위
### A. 시크릿 정리
- `config.properties`에서 쓰지 않는 `we.active.key`·`we.email`·`server.domain`을 지운다(`file.maxSize`만 남김). `activekey.txt`를 지운다.
- `prod` 프로필은 개발 기본값을 쓰지 않는다. `DB_HOST`·`DB_USERNAME`·`DB_PASSWORD`·`TASWIKI_REMEMBER_ME_KEY`가 없으면 기동하지 않는다(자리 표시자에 기본값 없음). `DB_PORT`(3306)·`DB_NAME`(glider)은 기본값을 둔다.
- 운영 시크릿은 저장소 밖 환경 변수 파일(`docker/prod/.env`, git 제외)로 넘긴다. 예시 파일 `docker/prod/.env.example`을 커밋한다(값 없음).
- git 이력의 옛 값이 효력이 없음을 `runtime-architecture.md`와 대장에 기록한다.

### B. 운영 이미지 (`docker/prod/`)
- `Dockerfile`
  - `eclipse-temurin:11.0.33_10-jre-jammy` 위에 `ltis-tas-wiki.war`를 `/app/app.war`로 복사한다.
  - 루트가 아닌 사용자(`taswiki`)로 실행한다. 데이터 폴더는 `/data`(볼륨), `SPRING_PROFILES_ACTIVE=prod`, `TZ=Asia/Seoul`.
  - `HEALTHCHECK`는 curl로 `/actuator/health`를 본다. 실행은 `java $JAVA_OPTS -jar`.
- `build.sh`
  - WAR 경로를 주면 그 WAR로 이미지를 만든다(사내망).
  - 주지 않으면 개발 앱 이미지로 `mvn package`(테스트 포함)를 돌려 WAR를 만든 뒤 이미지를 만든다.
  - 태그는 `ltis-tas-wiki:<pom 버전>-<git 짧은 해시>`와 `latest`.
- `docker-compose.yml`(운영): 앱 서비스 하나.
  - 이미지 태그, `env_file: .env`, 포트, 데이터 볼륨, `restart: unless-stopped`, 헬스 체크.
- `.dockerignore`·`.gitignore`: WAR·`.env`를 저장소에 넣지 않는다.

### C. 확인 도구 (`sdd/99_toolchain/prod/smoke.sh`)
- 운영 이미지를 개발 compose 네트워크에 붙여 새 빈 DB(`glider_prodcheck`)로 띄워 확인한다.
  - Flyway가 빈 DB에 V1~V11을 적용하고, 개발 계정 시드는 없다.
  - 초기 관리자를 환경 변수로 만들고, 그 계정으로 로그인 → `/api/me`.
  - 화면 파일, 오류 화면(HTML·JSON), CSRF 403, 업로드가 데이터 볼륨에 써진다(파일 첨부 API).
  - 실행 사용자는 루트가 아니고, 프로필은 `prod`다.
  - 시크릿이 빠진 설정은 기동하지 않는다(`DB_PASSWORD`·`TASWIKI_REMEMBER_ME_KEY` 없이 실행 → 종료, 이유 로그).
- 끝나면 컨테이너·DB·볼륨을 지운다.

### D. 문서
- `01_planning/06_iac/production-image.md`(새): 운영 이미지 빌드·실행·환경 변수·업그레이드·백업 범위. 배포 환경이 없어 `05_operate`는 채우지 않는다.
- `runtime-architecture.md`(실행·설정 값·시크릿), `local-dev-environment.md`(개발 이미지와 구분), `CLAUDE.md`(시크릿 줄), 회귀 F36, 대장·로드맵.
- 앞 작업 `이후 변경`: 24(운영 이미지·prod 프로필).

## 완료 기준
- `bash docker/prod/build.sh`로 운영 이미지가 만들어지고, 운영 compose로 앱 하나가 외부 DB에 붙어 뜬다.
- 시크릿이 이미지·저장소에 없다. 빠지면 기동하지 않는다.
- 검증 결과: B4 실패 0, 운영 확인 도구 `!!` 0, 개발 환경 회귀(권한 행렬 `!!` 0, 브라우저 전 단계 FAIL 0).

## 회귀 범위
- B1·B2·B4, S4, F11·F12(설정·보안), F13, 브라우저 전 단계(개발 환경이 그대로인지), 새 F36.
- 배포하지 않는다(운영 환경 없음).

## 실행 체크리스트
- [x] A 시크릿 정리
- [x] B 운영 이미지
- [x] C 확인 도구
- [x] D 문서
- [x] 검증
- [x] 기록·커밋·푸시

## 메모
- 자리 표시자만으로는 빈 값(`DB_PASSWORD=`)을 막지 못해 `ProdConfigCheck`(prod 프로필 시작 검사)를 더했다.
- prod는 앱 로그가 WARN 이상이라 기동 확인은 헬스 체크로 한다.
