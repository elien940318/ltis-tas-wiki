# 51. 운영용 Docker 이미지와 시크릿 분리 (10단계) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-020, R-028 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/06_iac/51-production-image.md` |
| 구현 | `03_build/06_iac/51-production-image.md` |
| 환경 | 로컬(Windows 11, Docker Desktop. 운영 이미지 `eclipse-temurin:11.0.33_10-jre-jammy`, 개발 MySQL 5.7). **배포하지 않음**(운영 환경 없음) |
| 날짜 | 2026-11-26 |

## 회귀 범위와 DB
- 회귀 범위는 계획의 "회귀 범위"를 따랐다: B1·B2·B4, S4, F11·F12, F13, 브라우저 전 단계, 새 F36.
- 스키마 변경은 없다(V11 그대로).
- 운영 확인은 개발 MySQL의 새 빈 DB `glider_prodcheck`에서 했다. 끝나고 컨테이너·볼륨·DB를 지웠다(남은 것 없음 확인).
- 개발 환경 회귀는 시드 `seed50.sql`에서 했다. 끝나고 사용자 DB를 시험 전 백업(`backup51pre.sql`)으로 되돌렸다(`공간 3, 회원 3, V11`).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4·B1 | 컨테이너 `mvn test`(화면 포함) | ✅ `Tests run: 153, Failures: 0, Errors: 0, Skipped: 0`(150 + `ProdConfigCheckTest` 3), 화면 `Test Files  17 passed (17)`·`Tests  95 passed (95)`, `BUILD SUCCESS` |
| F36(빌드) | `bash docker/prod/build.sh`(smoke.sh 안) | ✅ `[prod] 이미지 빌드 ltis-tas-wiki:0.1.0-SNAPSHOT-367b83d-dirty`, `[prod] ltis-tas-wiki:0.1.0-SNAPSHOT-367b83d-dirty 449MB`. `mvn package`(테스트 포함) 성공 |
| F36 | `SKIP_BUILD=1 bash sdd/99_toolchain/prod/smoke.sh` | ✅ `합계 OK 21, !! 0`. 판정 줄 원문은 아래에 적는다 |
| F36(compose) | `docker/prod`에서 `.env.example`을 `.env`로 복사해 `docker compose config --quiet` | ✅ `compose 문법 OK`(이미지 `ltis-tas-wiki:latest`, 볼륨 `taswiki-data`, `restart: unless-stopped`). 복사한 `.env`는 지웠다 |
| S4·B2 | 개발 앱 `docker compose restart app`(기본 프로필 `local`) | ✅ `/actuator/health` 200, `Started TasWikiApplication`. prod 전용 검사(`ProdConfigCheck`)는 개발에서 돌지 않는다 |
| F11·F12 | `bash sdd/99_toolchain/permission/all.sh seed50.sql` | ✅ `OK` 290, `!!` 0 |
| 브라우저 | 시드에서 전 단계(50과 같은 순서) | ✅ 모두 FAIL 0, 17단계 모두 "403 또는 토큰 없음 0". `OK` 수는 50과 같다: join 8, main 8, rest 6, account 5, legacy 3, system 5, members 6, admin 8, wikidelete 5, spaces 10, react 7, markdown 15, lists 8, dashboard 7, board 8, spacemanage 7, myinfo 6. 콘솔 404는 50과 같은 세 건 |
| F13 | 개발 앱 로그 | ✅ `트랜잭션 누수` 0. ERROR 7건은 50과 같이 권한 행렬이 일부러 보낸 요청이다 |

`smoke.sh` 판정 줄 원문:
- `== 이미지: taswiki SPRING_PROFILES_ACTIVE=prod TASWIKI_DATA_DIR=/data`
- `OK 기대 app.war 실제 app.war  이미지 /app에는 WAR만(시크릿·설정 파일 없음)`
- `OK 기대 1 0 실제 1 0  WAR에 화면 있음, 개발 계정 시드·옛 키·.env 없음`, `config.properties: file.maxSize=10`
- 시크릿 누락
  - `OK 기대 false/1 실제 false/1  DB_USERNAME·DB_PASSWORD·키 환경 변수 없음 → 종료`, 이유 `Could not resolve placeholder 'TASWIKI_REMEMBER_ME_KEY'`
  - `OK 기대 false/1 실제 false/1  TASWIKI_REMEMBER_ME_KEY 빈 값 → 종료`, 이유 `운영 설정이 빠졌습니다(prod 프로필): TASWIKI_REMEMBER_ME_KEY 없음`
  - `OK 기대 false/1 실제 false/1  TASWIKI_REMEMBER_ME_KEY 32자 미만 → 종료`
  - `OK 기대 0 실제 0  로그에 비밀번호·키 값 없음`
- 정상 기동
  - `OK 기대 200 실제 200  헬스 /actuator/health`, `기동: Tomcat started on port(s): 8080`
  - `OK 기대 0 실제 0  자동 로그인 키 경고 없음(설정한 키 사용)`, `OK 기대 10001 실제 10001  실행 사용자(루트 아님)`
  - `OK 기대 11 1 prodadmin 실제 11 1 prodadmin  Flyway V11, 회원은 초기 관리자 하나(개발 계정 시드 없음)`
  - `OK … 화면 파일 (비로그인)` 200, `OK … 다른 화면 (비로그인 → 로그인)` 302
  - `OK 기대 302 실제 302  초기 관리자 로그인`, `/api/me: "userId":"prodadmin" "admin":true "passwordChangeRequired":false`
  - `OK … 토큰 없는 POST (CSRF 403)`, `OK … 없는 화면 주소 (HTML 오류 화면)` 404, `OK … 없는 API 주소 (JSON)` 404
  - `OK 기대 200 실제 200  첨부 올리기 /api/uploads`, `OK 기대 1 실제 1  올린 파일(20261126197651710153903.png)이 데이터 볼륨(/data)에`
- 컨테이너 재생성 뒤: `OK … 다시 기동` 200, `OK 기대 1 실제 1  볼륨의 파일 그대로`, `OK 기대 1 실제 1  초기 관리자를 다시 만들지 않음(회원 1)`, `ERROR 로그: 0`
- `합계 OK 21, !! 0`

### 고친 것 (검증에서 찾음)
- 확인 도구가 처음에 `--env-file`·쿠키 파일을 열지 못했다. 원인은 `MSYS_NO_PATHCONV=1`이다. 이 설정 때문에 Windows용 curl·docker에 Git Bash 경로(`/tmp/…`)가 그대로 넘어갔다. 임시 폴더를 `C:/…` 형식으로 잡게 고쳤다(도구 문제, 이미지 문제 아님).
- 업로드 확인이 처음에 "2개"로 실패했다. 이미지 첨부는 썸네일도 저장되기 때문이다. 응답의 저장 이름으로 확인하게 고쳤다.
- 문서에 "로그에 `Started TasWikiApplication`"이라고 적었다. 그런데 prod는 앱 로그가 WARN 이상이라 그 줄이 없다. 기동 확인을 헬스 체크(`docker compose ps` healthy)로 바꿨다.

## 남은 위험
- 운영 이미지는 사내망에 반입해 실제 사내 MySQL로 띄운 적이 없다(운영 환경 없음). 첫 구축 때 `production-image.md` 절차를 따른다.
- 기본 이미지(`eclipse-temurin` jammy)의 보안 패치는 이미지를 다시 만들어야 반영된다. 주기적으로 다시 빌드한다.
- 외장 Tomcat으로 운영하면 `prod` 프로필과 같은 환경 변수를 Tomcat 쪽에서 넘겨야 한다.
- 배포하지 않았다.
