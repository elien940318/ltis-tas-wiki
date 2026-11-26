# 운영용 Docker 이미지

최종 갱신: 2026-11-26 (`02_plan/06_iac/51-production-image.md`, R-020·R-028)

운영은 **앱 컨테이너 하나 + 밖의 MySQL**이다(2026-11-26 10단계 사용자 결정). 개발 환경(`docker-compose.yml`, `docker/app`)과 다른 파일을 쓴다. 배포 환경(DEV/PROD)은 아직 없어서 `05_operate`에는 기록하지 않는다.

## 구성
| 항목 | 내용 | 위치 |
|---|---|---|
| 이미지 | `eclipse-temurin:11.0.33_10-jre-jammy` + 실행형 WAR(`/app/app.war`, `java $JAVA_OPTS -jar`). 루트가 아닌 사용자 `taswiki`(uid 10001), `SPRING_PROFILES_ACTIVE=prod`, `TASWIKI_DATA_DIR=/data`(볼륨), `TZ=Asia/Seoul`, 헬스 체크 `curl /actuator/health` | `docker/prod/Dockerfile` |
| 빌드 | **WAR는 밖에서 빌드해 복사한다**(사용자 결정, 사내망에서 Maven·npm 접속이 막혀도 되게). `build.sh`는 WAR를 주면 그것으로, 안 주면 개발 앱 이미지로 `mvn package`(테스트 포함)를 돌려 만든다. 빌드 컨텍스트는 WAR 하나뿐이다(`.dockerignore`) | `docker/prod/build.sh` |
| 태그 | `ltis-tas-wiki:<pom 버전>-<git 짧은 해시>`(작업 중 변경이 있으면 `-dirty`, WAR를 주면 `<버전>-war`)와 `latest` | |
| 실행 | 운영 compose: 앱 서비스 하나, `env_file: .env`, 포트 `APP_PORT`, 볼륨 `taswiki-data:/data`, `restart: unless-stopped`, 헬스 체크 | `docker/prod/docker-compose.yml` |
| 확인 | 개발 compose 네트워크에서 새 빈 DB로 띄워 확인(시크릿 누락 시 기동 거부, 빈 DB 마이그레이션, 초기 관리자, 로그인, 업로드가 볼륨에, 재생성 뒤 데이터 유지) | `sdd/99_toolchain/prod/smoke.sh` |

## 환경 변수 (`docker/prod/.env`, 저장소에 올리지 않음)
예시는 `docker/prod/.env.example`. **(필수) 값이 없거나 비어 있으면 앱이 기동하지 않는다.** `application.yml`의 `prod` 프로필은 기본값 없는 자리 표시자로 막고, `ProdConfigCheck`는 빈 값과 32자 미만 키를 막는다. 메시지에는 이름만 나오고 값은 나오지 않는다.

| 이름 | 필수 | 설명 |
|---|---|---|
| `DB_HOST`·`DB_USERNAME`·`DB_PASSWORD` | 예 | 사내 MySQL 5.7. 계정은 이 DB에만 권한을 준다 |
| `DB_PORT`·`DB_NAME` | | 기본 3306·`glider` |
| `TASWIKI_REMEMBER_ME_KEY` | 예 | 자동 로그인 쿠키 서명 키, 32자 이상 무작위. 바꾸면 모든 자동 로그인이 풀린다 |
| `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD` | 처음만 | 회원이 한 명도 없는 DB에서 처음 기동할 때 1번 회원(관리자)을 만든다(`InitialAdminCreator`). 만든 뒤에는 비운다 |
| `TASWIKI_FORWARD_HEADERS` | | 앞단 프록시 뒤면 `native`(IP 차단 판정이 `X-Forwarded-For`를 따름) |
| `JAVA_OPTS` | | 기본 `-XX:MaxRAMPercentage=75` |
| `TASWIKI_IMAGE`·`APP_PORT` | | compose가 쓰는 이미지 태그·호스트 포트 |

## 절차
1. 이미지 만들기
   - 인터넷이 되는 곳에서 `bash docker/prod/build.sh`를 실행한다.
   - 사내망에서는 다른 PC에서 만든 WAR로 `bash docker/prod/build.sh <WAR>`를 실행한다.
   - 서버로 옮길 때는 `docker save … | gzip`으로 묶고, 서버에서 `docker load`로 푼다.
2. 서버에서 `docker/prod/` 폴더(`docker-compose.yml`, `.env.example`)를 둔다. `.env`를 채운 뒤 `docker compose up -d`를 실행한다. `docker compose ps`가 `healthy`면 뜬 것이다(prod는 앱 로그가 WARN이라 `Started TasWikiApplication` 줄은 없다. Tomcat의 `Tomcat started on port(s): 8080`은 남는다).
3. 처음 기동하면 Flyway가 빈 DB에 스키마(V1~)를 만들고 초기 관리자를 만든다. 개발 계정 시드는 운영 이미지에 없다. 관리자로 로그인해 비밀번호를 바꾸고, `.env`의 초기 관리자 값을 비운다.
   - 옛 GliderWiki 데이터를 옮기는 경우에는 그 DB를 붙이고 기동한다(Flyway가 V2~를 올린다). 그다음 문서 변환기(`converter/`)를 실행한다(R-017).
4. 업그레이드: 새 이미지 태그를 `.env`의 `TASWIKI_IMAGE`에 넣고 `docker compose up -d`를 실행한다. 스키마 변경은 기동할 때 Flyway가 적용한다. 되돌릴 때는 이미지를 이전 태그로 돌린다. 다만 이미 적용된 마이그레이션은 되돌리지 않으므로 업그레이드 전에 DB를 백업한다.

## 백업 대상
- DB(사내 MySQL 쪽에서 한다).
- 데이터 볼륨 `taswiki-data`(`/data`의 `real/`·`temp/`·`visitCountInfo.dat`).
- `.env`(시크릿). 이미지에는 시크릿이 없다.

## 시크릿 (R-028)
- 저장소와 이미지에 운영 시크릿이 없다. `docker/prod/.env`와 `docker/prod/*.war`는 `.gitignore`에 있다.
- git 이력에 남은 옛 값은 다시 쓰지 않는다(2026-11-26 사용자 결정). 모두 효력이 없다.
  - `we.active.key`·`activekey.txt`: 앱이 쓰지 않던 원본 설치 마법사 흔적이다(51에서 지움).
  - 옛 자동 로그인 키 `gliderWikiUser`: 서명에 회원별 저장 값이 들어가 무효다(R-018).
  - 메일 비밀번호: 원본 프로젝트의 Gmail 계정이다. 우리가 바꿀 수 없고 쓰지 않는다(R-033).
- 개발 compose의 DB 비밀번호(`pass`)와 개발 계정 비밀번호는 로컬 전용이다. 운영 `prod` 프로필은 이 기본값을 쓰지 않는다.
