# 운영 절차서 (안)

최종 갱신: 2026-12-24 (R-098 8장 메뉴별 위키 메뉴 옮기기 `02_plan/03_architecture/98-docs-refresh-semu.md`. 처음 R-073, `02_plan/03_architecture/72-maintenance-docs.md`)

> **운영 환경(DEV/PROD)이 아직 없다.** 이 문서는 첫 구축과 운영을 위해 미리 정리한 절차다. 실제 운영을 시작하면 확인한 내용으로 고쳐 `05_operate/01_runbooks`로 옮긴다(CLAUDE.md: 배포 전에는 `05_operate`를 채우지 않음).
>
> 이미지 만들기·`.env`·첫 기동은 `production-image.md`, 환경 변수는 `configuration.md`, 개발 환경은 `local-dev-environment.md`를 본다.

## 1. 구성 한눈에
- 앱 컨테이너 하나(`docker/prod/docker-compose.yml`)와 밖의 사내 MySQL 5.7
- 앱이 가진 상태
  - DB `glider`: 모든 데이터
  - 데이터 볼륨 `taswiki-data`(컨테이너 `/data`): 첨부·사진·로고 파일, 방문 수
  - `.env`: 시크릿(DB 계정, 자동 로그인 키)
- **셋을 함께 지켜야 한다.** DB와 볼륨이 어긋나면 그림·첨부가 404가 된다.

## 2. 일상 명령 (서버의 `docker/prod/` 폴더에서)

| 할 일 | 명령 | 확인 |
|---|---|---|
| 상태 | `docker compose ps` | `healthy`면 정상 |
| 헬스 체크 | `curl -s http://localhost:${APP_PORT}/actuator/health` | `{"status":"UP"}`(DB 연결 포함) |
| 로그 보기 | `docker compose logs --tail 200 app`, 따라가기 `-f` | prod는 앱 로그가 WARN 이상만 남는다 |
| 재시작 | `docker compose restart app` | 다시 `healthy` |
| 중지 / 시작 | `docker compose stop app` / `docker compose up -d` | |
| 데이터 볼륨 이름 | `docker volume ls`(compose 프로젝트 이름이 앞에 붙는다, 예: `prod_taswiki-data`) | |

## 3. 백업

### 3-1. 무엇을, 언제
| 대상 | 방법 | 주기(제안) |
|---|---|---|
| DB | 사내 MySQL에서 `mysqldump` | 매일 + 업그레이드 직전 |
| 데이터 볼륨 | 볼륨을 `tar`로 묶는다 | DB와 **같은 시점**에 |
| `.env` | 서버 밖 안전한 곳에 사본 | 바꿀 때마다 |

### 3-2. 명령 예
```bash
# DB (사내 DB 서버 또는 접속 가능한 곳에서)
mysqldump -h <DB_HOST> -u <DB_USERNAME> -p --single-transaction --routines --default-character-set=utf8 glider \
  | gzip > glider-$(date +%Y%m%d-%H%M).sql.gz

# 데이터 볼륨 (앱 서버, docker/prod 폴더). 앱을 잠깐 멈추면 DB와 시점이 맞는다
docker compose stop app
docker run --rm --user 0 -v <볼륨 이름>:/data:ro -v "$PWD":/backup --entrypoint tar <TASWIKI_IMAGE> \
  czf /backup/taswiki-data-$(date +%Y%m%d-%H%M).tgz -C /data .
docker compose up -d
```
- 앱 이미지(JRE 우분투)에 `tar`가 있어 따로 이미지를 받지 않아도 된다.
- 멈추지 않고 묶어도 되지만, 그 사이 올린 첨부가 DB에는 있고 묶음에는 없을 수 있다.

## 4. 복원
1. 앱을 멈춘다: `docker compose stop app`
2. DB를 되돌린다: `gunzip -c glider-….sql.gz | mysql -h <DB_HOST> -u <DB_USERNAME> -p glider`
3. 같은 시점의 볼륨 묶음을 푼다.
   ```bash
   docker run --rm --user 0 -v <볼륨 이름>:/data -v "$PWD":/backup --entrypoint sh <TASWIKI_IMAGE> \
     -c 'rm -rf /data/* && tar xzf /backup/taswiki-data-….tgz -C /data && chown -R 10001:10001 /data'
   ```
4. 앱을 띄운다: `docker compose up -d`. Flyway가 백업 시점보다 새 마이그레이션을 다시 적용한다.
- **주의**
  - 앱 버전보다 **새** 스키마의 백업을 옛 앱으로 되돌리지 않는다(옛 앱은 모르는 컬럼·마이그레이션 이력 때문에 기동하지 않을 수 있다).
  - V5보다 앞의 DB 백업을 V5 뒤에 되돌리지 않는다(`WE_GLIDER_BACKUP`이 남아 V5가 다시 실패한다).
  - 볼륨 안 파일의 소유자는 컨테이너 사용자 `taswiki`(uid 10001)다.

## 5. 업그레이드·되돌리기
1. DB와 볼륨을 백업한다(3장).
2. 새 이미지를 서버로 가져온다(`docker load`). `.env`의 `TASWIKI_IMAGE`를 새 태그로 바꾸고 `docker compose up -d`를 실행한다.
3. `healthy`가 되면 로그인, 위키 보기·저장, 첨부 내려받기를 직접 확인한다.
4. 문제가 있으면 `TASWIKI_IMAGE`를 이전 태그로 돌린다. **새 버전이 스키마를 바꿨다면**(Flyway 마이그레이션 추가) 이미지만 돌리면 안 된다. 1의 백업으로 DB를 함께 복원한다.
- 어떤 버전에 스키마 변경이 있는지는 `src/main/resources/db/migration`의 새 `V*.sql`과 요구사항 대장의 변경 이력으로 본다.

## 6. 장애 대응

| 증상 | 먼저 볼 것 | 흔한 원인과 조치 |
|---|---|---|
| 컨테이너가 계속 다시 시작·`unhealthy` | `docker compose logs app`의 첫 오류 | ① 필수 환경 변수 누락(`ProdConfigCheck`가 이름을 알려 줌) → `.env` 채우기 ② DB 접속 실패(`Communications link failure`, 접근 거부) → DB 주소·계정·방화벽 ③ Flyway 실패 → 아래 줄 |
| Flyway 마이그레이션 실패로 기동하지 않음 | 로그의 `Migration V… failed` | DB를 업그레이드 전 백업으로 되돌리고 이전 이미지로 띄운다. 원인(데이터·권한)을 고친 뒤 다시 올린다. `flyway_schema_history`를 손으로 고치지 않는다 |
| 로그에 `트랜잭션 누수` ERROR | 그 줄 앞의 요청 주소 | 코드 결함(R-040 규칙 위반)이다. 안전망 필터가 정리하므로 서비스는 계속된다. 주소와 시각을 개발에 넘긴다 |
| 일부 사용자의 저장이 반영되지 않음 | 위와 같은 로그, DB 잠금 | 트랜잭션 누수였던 적이 있다(R-040). 재시작하면 풀린다. 원인은 코드 수정 |
| 그림·첨부가 404 | 해당 파일이 볼륨에 있는지(`docker compose exec app ls /data/real/...`) | DB와 볼륨의 백업·복원 시점이 어긋났거나 볼륨 없이 컨테이너를 다시 만들었다. 같은 시점의 볼륨 묶음으로 복원 |
| 모든 사용자가 갑자기 403(막힘) | 관리자 화면 접근 제어 목록 | 프록시 뒤에서 `TASWIKI_FORWARD_HEADERS=native`가 꺼져 모든 요청이 프록시 주소로 보이는데, 그 주소를 막은 경우다. DB에서 `WE_ACCESS`의 해당 행을 `WE_USE_YN='N'`으로 바꾸고 재시작한 뒤 설정을 고친다 |
| 디스크 부족 | `docker system df`, 볼륨 크기 | 볼륨이 커진다(사진을 바꿔도 옛 파일은 남음, `known-issues.md`). 오래된 로그·이미지를 정리(`docker image prune`)하고 볼륨 위치의 디스크를 늘린다 |
| 자동 로그인이 모두 풀림 | `.env`의 `TASWIKI_REMEMBER_ME_KEY` | 키를 바꾸면 의도대로 모두 풀린다. 다시 로그인하면 된다 |
| 로그가 시끄러움(400·405 스택) | — | 잘못된 요청 값도 ERROR와 스택으로 남는다(전부터 같음, `known-issues.md`) |

## 7. 계정 관련 조치
- **회원이 비밀번호를 잊음**: 관리자 화면 → 회원 → 그 회원 → "비밀번호 초기화". 임시 비밀번호가 한 번만 보이며, 회원은 다음 로그인 때 바꾸게 된다.
- **관리자 비밀번호를 잊음**
  - 다른 등급 9 회원이 있으면 그 회원이 위처럼 초기화한다.
  - 등급 9가 아무도 없으면, DB에서 믿을 수 있는 회원 하나를 등급 9로 올린다: `UPDATE WE_PROFILE SET WE_GRADE = 9 WHERE WE_USER_IDX = <번호>;` 그 회원이 관리자 화면에서 원래 관리자의 비밀번호를 초기화한다. 끝나면 등급을 되돌린다.
  - 초기 관리자 환경 변수(`TASWIKI_ADMIN_*`)는 회원이 한 명도 없는 DB에서만 동작한다(복구 수단이 아니다).
- **가입 승인**: 관리자 화면 → 회원 → 승인 대기 → 승인(기본 그룹에 들어간다). 자세한 순서는 `02_screen/admin-guide.md`

## 8. 메뉴별 위키 메뉴 데이터 옮기기 (R-096)
대시보드 "메뉴별 위키"의 메뉴(`WE_SEMU_MENU`)는 관리 화면이 없어 DB로 넣는다. 사내 DB의 메뉴를 이 위키 DB로 옮기는 예다(테이블은 Flyway V15가 이미 만든다).
```bash
# 1. 사내 DB에서 메뉴 행만 내보낸다(테이블 정의 없이, 같은 키는 덮어쓰는 REPLACE 문으로)
mysqldump -h <사내 DB 주소> -u <계정> -p --no-create-info --skip-triggers --replace --default-character-set=utf8mb4 <사내 DB 이름> WE_SEMU_MENU > semu-menu.sql
# 2. 위키 DB를 백업한 뒤(3장) 넣는다
mysql -h <DB_HOST> -u <DB_USERNAME> -p --default-character-set=utf8mb4 glider < semu-menu.sql
```
- 앱을 다시 띄우지 않아도 된다(화면 새로고침).
- **연결(`WE_SEMU_MENU_WIKI`)은 같은 DB일 때만 옮긴다.** 위키 번호가 DB마다 달라 다른 DB의 연결을 넣으면 엉뚱한 문서를 가리킨다. 위키 DB가 사내 DB 자체이거나 위키를 함께 옮긴 경우가 아니면 메뉴만 넣고, 연결은 대시보드에서 저장한다(`02_screen/admin-guide.md` 9장).
- 메뉴를 지울 때는 그 메뉴의 연결 행도 지운다. 숨기기만 하려면 `USE_YN = 'N'`.

## 9. 정기 점검 (제안)
| 주기 | 할 일 |
|---|---|
| 매일 | 백업이 만들어졌는지, `docker compose ps`가 `healthy`인지 |
| 매주 | 로그의 ERROR(특히 `트랜잭션 누수`), 디스크 여유 |
| 매월 | 기본 이미지(`eclipse-temurin`) 보안 패치를 반영하려고 이미지를 다시 빌드(`dependencies.md`), 백업 복원 연습(시험 DB로) |
| 분기 | 승인 대기·탈퇴 회원, 쓰지 않는 그룹·공간 정리(관리자 화면) |
