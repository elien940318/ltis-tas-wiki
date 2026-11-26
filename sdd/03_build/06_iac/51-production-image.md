# 51. 운영용 Docker 이미지와 시크릿 분리 (10단계) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-020, R-028 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `24-spring-boot`, `49-war-webapp-cleanup`, `13-remove-web-installer` |
| 계획 | `02_plan/06_iac/51-production-image.md` |
| 검증 | `04_verify/06_iac/51-production-image.md` |
| 날짜 | 2026-11-26 |

## 결과 요약
운영용 이미지와 운영 실행 파일을 `docker/prod/`에 만들었다. 구성은 사용자 결정대로다.
- 이미지: JRE 11 + 실행형 WAR, 루트가 아닌 사용자.
- 빌드: 밖에서 빌드한 WAR를 복사한다.
- 실행: 앱 하나, DB는 밖.

쓰지 않던 키를 지웠다. 운영(`prod`) 프로필은 DB 접속·자동 로그인 키가 없거나 비거나 짧으면 기동하지 않는다. 운영 시크릿은 저장소 밖 `docker/prod/.env`로 넘긴다. git 이력은 다시 쓰지 않고 남은 값이 효력이 없음을 기록했다.

## A. 시크릿 정리
| 파일 | 내용 |
|---|---|
| `activekey.txt` | 지웠다(쓰는 곳 없음, 원본 설치 마법사 흔적) |
| `spring/properties/config/config.properties` | `file.maxSize`만 남겼다(`server.domain`·`we.active.key`·`we.email`은 아무도 읽지 않음) |
| `application.yml` `prod` 프로필 | DB URL·계정·비밀번호와 `taswiki.security.remember-me-key`를 기본값 없는 자리 표시자로 둔다(`DB_HOST`·`DB_USERNAME`·`DB_PASSWORD`·`TASWIKI_REMEMBER_ME_KEY`). `DB_PORT`(3306)·`DB_NAME`(glider)은 기본값을 둔다 |
| `web/system/ProdConfigCheck`(새, `@Profile("prod")`) | 위 4개가 비었거나 자동 로그인 키가 32자 미만이면 `IllegalStateException`으로 기동을 멈춘다. 메시지에는 이름만 넣는다. 자리 표시자만으로는 빈 값(`DB_PASSWORD=`)을 못 막고, 자동 로그인 키는 조용히 무작위 키로 넘어가서 넣었다 |
| `ProdConfigCheckTest`(새, 3) | 모두 있으면 통과, 없는 값·빈 값은 이름만 알림(값 없음), 짧은 키 |
| `.gitignore` | `docker/prod/.env`, `docker/prod/*.war` |

## B. 운영 이미지 (`docker/prod/`)
| 파일 | 내용 |
|---|---|
| `Dockerfile` | `eclipse-temurin:11.0.33_10-jre-jammy`(JDK 11.0.33, 2026-10-20 공개). 사용자 `taswiki`(uid·gid 10001), `/app/app.war`, `/data` 볼륨(소유자 taswiki), `SPRING_PROFILES_ACTIVE=prod`·`TASWIKI_DATA_DIR=/data`·`TZ=Asia/Seoul`·`JAVA_OPTS`(`MaxRAMPercentage=75`), `HEALTHCHECK curl /actuator/health`(시작 대기 120초), `exec java $JAVA_OPTS -jar` |
| `.dockerignore` | 빌드 컨텍스트에 WAR만(`*`, `!ltis-tas-wiki.war`). `.env`가 이미지에 들어가지 않는다 |
| `build.sh` | WAR 경로를 주면 복사해서, 안 주면 개발 앱 이미지로 `mvn clean package`(테스트 포함)를 돌려 WAR를 받아서 `docker build`. 태그 `<pom 버전>-<git 해시>`(변경 중이면 `-dirty`, WAR를 주면 `-war`)와 `latest`. `docker save`·`load` 안내 |
| `docker-compose.yml` | 프로젝트 이름 `taswiki-prod`, 앱 서비스 하나: `${TASWIKI_IMAGE}`, `env_file: .env`, `${APP_PORT}:8080`, 볼륨 `taswiki-data:/data`, `restart: unless-stopped`, 헬스 체크 |
| `.env.example` | 필수·선택 환경 변수와 설명(값 없음). 줄 끝 주석을 쓰지 않는다(compose가 값으로 읽을 수 있음) |

## C. 확인 도구 (`sdd/99_toolchain/prod/smoke.sh`)
- 운영 이미지를 만들고(`SKIP_BUILD=1`이면 있는 이미지로) 개발 compose 네트워크에서 개발 MySQL의 새 빈 DB `glider_prodcheck`로 띄운다. 끝나면 컨테이너·볼륨·DB를 지운다.
- 이미지 확인
  - `/app`에 WAR만 있다.
  - WAR 안에 화면이 있고, 개발 시드·옛 키·`.env`는 없다. 개발 이미지의 `jar`로 본다.
- 시크릿 누락 3가지는 종료해야 한다: 환경 변수 없음, 키 빈 값, 키 32자 미만. 로그에 값이 없어야 한다.
- 정상 기동 확인
  - 헬스, 설정한 키 사용, uid 10001.
  - Flyway V11, 회원은 초기 관리자 하나(개발 시드 없음).
  - 화면 파일, 비로그인 이동, 초기 관리자 로그인 → `/api/me`.
  - CSRF 403, 오류 화면 HTML·JSON.
  - 업로드 → 데이터 볼륨에 저장 이름으로 있음.
- 컨테이너를 새로 만든 뒤 확인: 다시 기동, 볼륨 파일 그대로, 초기 관리자를 다시 만들지 않음.
- Windows Git Bash에서 `MSYS_NO_PATHCONV=1`일 때 Windows용 curl·docker가 `/tmp/…` 경로를 못 읽는다. 그래서 임시 폴더를 `C:/…` 형식으로 잡는다.

## D. 문서
- 새 `01_planning/06_iac/production-image.md`: 구성, 환경 변수, 절차(빌드·옮기기·첫 기동·업그레이드), 백업 대상, 시크릿과 git 이력.
- `runtime-architecture.md`(설정 값 줄, 운영 이미지 절, 기술 부채의 시크릿 줄), `local-dev-environment.md`(운영 이미지 안내).
- `CLAUDE.md`(시크릿 규칙, 운영 이미지 명령), 회귀 F36, 대장(R-020·R-028 결정·상태).
- 앞 작업 `이후 변경`: 24.

## 메모
- 이미지 크기는 449MB다(JRE 기본 이미지 약 374MB + WAR).
- prod는 `com.ltis.taswiki` 로그가 WARN 이상이라 `Started TasWikiApplication` 줄이 없다. 기동은 헬스 체크(`docker compose ps` healthy)나 Tomcat 줄로 본다.
- 외장 Tomcat 배포(49 결정)는 그대로 된다(`99_toolchain/war/external-tomcat.sh`). 외장 Tomcat에서도 `prod` 프로필을 켜면 같은 필수 환경 변수가 필요하다.
