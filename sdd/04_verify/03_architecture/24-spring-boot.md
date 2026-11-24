# 24. Spring Boot 2.7.18 전환 (5단계) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-015(5단계 몫), R-030, R-039, R-020(5단계 몫), R-044 |
| 계획 | `02_plan/03_architecture/24-spring-boot.md` |
| 검증일 | 2026-11-24 (5-1~5-4 완료) |
| 환경 | 로컬 Docker(앱: JDK 11 + 내장 Tomcat 9, `java -jar`, MySQL 5.7). **배포하지 않음** |

## 결과 (5-1·5-2)
| ID | 확인 | 결과 |
|---|---|---|
| B1·B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | ✅ BUILD SUCCESS, 33건 실패 0 |
| B2 | `docker compose --profile app up -d app`, 로그 `Started TasWikiApplication` | ✅ 기동 오류 없음 |
| 헬스 | `curl -s http://localhost:8080/actuator/health` (비로그인) | ✅ `{"status":"UP"}`(DB 포함), compose healthcheck healthy |
| S·정적 | 로그인 화면 CSS·JS·이미지 | ✅ 200 (처음에는 500 → 보안 필터 빈 자동 등록 끄기로 해결) |
| 업로드 | `/resource/real/...` 로그인 200, 비로그인 302, `..` 경로 404. 파일은 볼륨 `/data/real`에 있음 | ✅ |
| F1~F16 curl | `04_verify/10_test/README.md` 시나리오 | ✅ 변경 전과 같음 |
| F10 | 로그에 SQL·비밀번호·키 | ✅ 0 |
| F16 권한 | `bash sdd/99_toolchain/permission/all.sh <백업>` | ✅ OK 38, !! 0, 읽기 표 R-043 때와 같음, 목록 누출 0 |
| 브라우저 join | `bash sdd/99_toolchain/browser/run.sh join` | ✅ 3건, 403 또는 토큰 없음 0 |
| 브라우저 main | `bash sdd/99_toolchain/browser/run.sh main` | ✅ 14건, 403 또는 토큰 없음 0. 콘솔 오류는 기존 1건뿐 |
| 브라우저 rest | `bash sdd/99_toolchain/browser/run.sh rest WIKI=… NEWUSER=…` | ✅ (2026-11-24 두 번째 PC) 아래 "재확인" 참고 |

## 재확인 (2026-11-24, 두 번째 PC)
커밋 `9902d12`를 받아 앱 이미지를 다시 만들지 않고 `docker compose --profile app up -d`로 기동했다(이미지는 Tomcat 9 + JDK 11 + Maven 그대로, `run.sh`가 `java -jar`로 실행).

| ID | 확인 | 결과 |
|---|---|---|
| B2·헬스 | 로그 `Started TasWikiApplication`, `/actuator/health` | ✅ 18.9초, `{"status":"UP"}` |
| B1·B4 | `mvn test` | ✅ 33건 실패 0 (`트랜잭션 누수` ERROR 한 줄은 안전망 필터 테스트가 일부러 낸 것) |
| 브라우저 | DB 백업 → `run.sh join` → `run.sh main` → `run.sh rest WIKI=23 NEWUSER=5`를 한 번에 | ✅ join 3건, main 14건, rest 10건 모두 "403 또는 토큰 없음 0". rest의 첨부 삭제·위키 수정·댓글·리비전 되돌리기·가입 승인·첫 화면 로그아웃·새 회원 로그인·토큰이 바뀐 뒤 AJAX 모두 OK. **첫 PC의 미확정(`ERR_ABORTED`, 첨부 삭제·리비전 되돌리기 시간 초과)은 다시 나지 않았다** → 같은 데이터로 여러 번 실행해 생긴 데이터 상태 문제로 본다 |
| 콘솔 | 대시보드의 404 | 사용자 2의 썸네일(`/resource/real/2/20261123/thumb/…png`). 데이터 폴더 이전(R-030) 전에 웹앱 폴더에 올라가 재배포 때 지워진 파일. DB 행만 남은 것이라 코드 문제 아님 |
| F16 권한 | `all.sh <시드 SQL>` (아래 메모) | ✅ OK 38, !! 0. 조회 표·목록 실측이 R-043 기록과 같음(`/user/myspace`의 stranger 칸은 본인 가입 신청 공간) |
| 되돌리기 | 시험 전 백업으로 복원 | ✅ 회원 3명, 공간 2개, 위키 21개, 열린 트랜잭션 0 |

권한 행렬 도구 메모: 이 PC의 개발 DB에는 예전 시험 데이터(회원 4번 `tester1`, 공간 2번)가 있어서 `setup.sql`의 회원 3~5번·공간 2번 삽입이 중복 키로 실패했다(시험 회원 로그인 `/user/null`). 시드 SQL을 이어 붙인 파일을 백업 인자로 주어 시드 상태에서 실행하고, 끝난 뒤 원래 백업으로 되돌렸다. 또 도구가 시험 위키를 3번, 가입 신청을 3번으로 고정하고 있어(첫 PC DB에 위키 2개·신청 2건이 있었음) 시드 DB에서는 404가 났다 → `all.sh`가 만든 번호를 조회해 넘기도록 고쳤다(`99_toolchain/permission`). `MSYS_NO_PATHCONV=1`을 켜면 쿠키 파일 경로가 어긋나 CSRF 토큰이 빠지는 것도 README에 적었다.

## 첫 PC의 미확정 기록: 브라우저 rest
1. **깨끗한 데이터(join → main 직후)에서 첫 실행**: 마지막 단계 "열려 있던 화면…"만 실패 — `page.goto: net::ERR_ABORTED at http://app:8080/`. 같은 상황(로그인 상태로 `goto('/')`)을 따로 실행하면 정상.
2. **같은 데이터로 두 번 더 실행**: 마지막 단계는 통과, 대신 "첨부 삭제 locator.click Timeout"과 "리비전 되돌리기 waitForURL Timeout" 실패. 첫 실행에서 첨부가 지워지고 리비전 번호가 바뀐 뒤라 **데이터 상태 때문일 가능성이 크다**(확인 안 됨). 나머지: 토큰 바뀜 true, 예전 화면 AJAX 200, 합계 8, 403 또는 토큰 없음 0.
3. 다음 확인: DB를 되돌린 뒤 join → main → rest를 한 번에 실행. `ERR_ABORTED`가 다시 나면 첫 화면(`/`)이 리다이렉트·다운로드로 응답하는지(응답 헤더, `Content-Type`) 앱 로그와 함께 본다.

## 5-3 Flyway (2026-11-24)
회귀 범위: B1~B4, D2(스키마 관리 방식 변경. 스키마 자체는 바꾸지 않음), F16 권한 행렬(시드 SQL 경로가 바뀜), 초기 관리자(R-023). D1(매퍼)은 매퍼를 바꾸지 않아 제외. 시험 전 개발 DB 백업: scratchpad `backup-before-flyway.sql`(회원 3, 공간 2).

| ID | 확인 | 결과 |
|---|---|---|
| 8.5 시도 | `flyway-core`(BOM 8.5.13)로 기동 | ❌ `FlywayException: Unsupported Database: MySQL 5.7` → `flyway-mysql` 추가 → ❌ `FlywayEditionUpgradeRequiredException: Flyway Teams Edition or MySQL upgrade required: MySQL 5.7 is no longer supported by Flyway Community Edition, but still supported by Flyway Teams Edition.` → 7.15.0으로 고정 |
| 기존 DB 첫 기동 | 개발 DB(glider, Flyway 이전)에서 `docker compose --profile app up -d app` | ✅ `Flyway Community Edition 7.15.0`, `Successfully baselined schema with version: 1`, `Migrating schema \`glider\` with repeatable migration "dev seed"`, `Successfully applied 1 migration`, `Started TasWikiApplication in 18.771 seconds`. 이력 `1 baseline BASELINE` / `R__dev_seed.sql SQL`. 데이터 그대로(회원 3) |
| 기존 DB 재기동 (verifier) | `docker compose restart app` | ✅ `Successfully validated 2 migrations`, `Schema \`glider\` is up to date. No migration necessary.`, `Started TasWikiApplication in 19.277 seconds`, `{"status":"UP"}`. R 재실행 없음 |
| 빈 DB + 개발 시드 | 빈 DB `fresh_seed`에 compose 기본 설정으로 기동(`docker compose --profile app run -d --rm --no-deps -e DB_NAME=fresh_seed app`) | ✅ `Migrating schema \`fresh_seed\` to version "1 - baseline"`, `... with repeatable migration "dev seed"`, `Successfully applied 2 migrations ... now at version v1`, `Started TasWikiApplication`. 테이블 44(we_ 43 + 이력), 회원 1 `admin@taswiki.local` `어드민` 등급 9·회원 2 `테스트사용자` 등급 1, 기본 그룹 1·2, 메뉴 `GLiDER소개`·`공간생성하기`(한글 정상). 컨테이너 안 curl: admin·user 로그인 `302 /dashboard`, health 200 |
| 빈 DB + 시드 없음 + 초기 관리자 | 빈 DB `fresh_admin`, `SPRING_FLYWAY_LOCATIONS=classpath:db/migration`, `TASWIKI_ADMIN_ID=owner@fresh.local`, `TASWIKI_ADMIN_PASSWORD` | ✅ 로그 순서 `Successfully applied 1 migration ... now at version v1`(12:56:37.272) → `초기 관리자: 관리자 계정 owner@fresh.local을(를) 만들었습니다`(12:56:37.501) → `Started`. 회원 1 등급 9, 기본 그룹 1. 로그인 `302 /dashboard`, `/dashboard` 200, 틀린 비밀번호 `302 /user/null`(기존 실패 동작) |
| 스키마 일치 | `mysqldump --no-data --skip-comments`(이력 테이블 제외, `AUTO_INCREMENT=` 제거)로 glider와 fresh_seed 비교 | ✅ `diff` 차이 없음(각 686줄) |
| B1·B4 | `mvn test` (메인 세션, verifier 각각) | ✅ `Tests run: 33, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` |
| B3 | 지운 경로(`databases/mysql`, `initdb`, `table_definition`, `data_insert.sql`, `02-dev-users`, `04-dev-extras`)를 `src`·`docker`·`pom.xml`·`docker-compose.yml`에서 검색 (verifier) | ✅ 실행 참조 0건. 이전 위치를 설명하는 주석 2건(`R__dev_seed.sql:8`, `docker-compose.yml:16`)과 V1 머리 주석 |
| F16 권한 | 시드 파일(we_ 테이블 `DROP` + V1 + R, 이력 테이블 유지)을 `all.sh` 인자로 (verifier) | ✅ `grep -c '^OK '` = 38, `^!!` 0줄, `DB를 백업으로 되돌림: 회원 2명, 공간 1개` |
| 되돌리기 | verifier가 시험 전 백업으로 복원 후 재기동 | ✅ 회원 3, 공간 2, 이력 2행 그대로, `Schema ... is up to date`, health UP, `트랜잭션 누수` 0건 |
| 줄바꿈 | `git ls-files --eol` | ✅ 인덱스 모두 `i/lf`(`core.autocrlf=true`). 작업 트리에서 섞여 있던 2개(03 작업 헤더)는 CRLF로 맞춤 |
| 규칙 리뷰 | sdd-reviewer | 위반 1(작업 목록 미갱신 → `build_index.py`로 다시 만듦), 의심 2(줄바꿈 → 위 행) |

남은 위험: Flyway 7.15.0은 2021년 버전이라 보안 수정이 더 나오지 않는다(로컬·사내 DB 접속에만 쓰고, MySQL 8 전환 R-029 때 BOM 버전으로 올림). Boot 2.7.18 자동 설정은 Flyway 8 기준이라 Flyway 8에만 있는 `spring.flyway.*` 속성을 쓰면 기동이 실패할 수 있다(지금 쓰는 속성은 7.15에도 있음).

## 5-4 결과 (2026-11-24, 전체 회귀)
커밋 `689e709`(5-3) 위에 5-4 변경(R-044 화면 오류 응답, `counter.jsp` 삭제, 문서)을 더해 `docker compose restart app`으로 다시 빌드·기동했다. 회귀 범위는 계획의 "회귀 범위"(B1~B4, S1~S4, F1~F16, D1·D2) 그대로.

| ID | 확인 | 결과 |
|---|---|---|
| B1·B4 | `mvn test` | ✅ `Tests run: 38, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (R-044 단위 테스트 `GliderwikiHandlerExceptionResolverTest` 5건 추가, 기준선 33 → 38) |
| B2·헬스 | 로그, `/actuator/health`, `docker compose ps` | ✅ `Started TasWikiApplication in 19.474 seconds`, `{"status":"UP"}`, app `healthy` |
| B3 | `getRealPath`, `/error/error`, `INFO.jsp`, `EXCEPTION_INFO`, `counter.jsp`, `printStackTrace(new java.io.PrintWriter(out))`, `javax.servlet.error.exception` (`src` main·test, `docker`, `pom.xml`) | ✅ 코드 참조 0 (주석 3줄: `CommonInfoController`·`TasWikiPaths`의 이전 방식 설명, 새 테스트의 이유 설명) |
| D1 | 매퍼·DAO | 해당 없음(매퍼 변경 없음) |
| D2 | 스키마 | ✅ 스키마 변경 없음(새 V 파일 없음). 시험 뒤 원래 개발 DB로 되돌리고 재기동: `Successfully validated 2 migrations`, `Schema glider is up to date` |
| R-044 화면 오류 | 관리자·사용자 로그인 curl | ✅ 아래 표 |
| F1~F16 curl | `04_verify/10_test/README.md` 시나리오 (스크립트로 실행, 아래 메모) | ✅ 아래 "달라진 기대값" 외에는 기대대로 |
| F10 | 시나리오 중 앱 로그의 SQL·비밀번호·키 | ✅ 0 |
| F13 | 실패 요청 뒤 열린 트랜잭션·`트랜잭션 누수` 로그 | ✅ 0, 0 |
| 브라우저 | 시드 상태 DB에서 `run.sh join` → `main` → `rest WIKI=1 NEWUSER=3` 한 번에 | ✅ join 3건, main 14건, rest 10건 모두 "403 또는 토큰 없음 0", 콘솔·페이지 오류 0 (S4) |
| F16 권한 | `all.sh <시드 SQL>` | ✅ `OK` 38, `!!` 0. 조회 표·목록 실측이 R-043 기록과 같음(공간 권한 403이 R-044 뒤에도 그대로) |
| 되돌리기 | 시험 전 백업으로 복원 | ✅ 회원 3명, 공간 2개, 위키 21개, Flyway 이력 2행, 열린 트랜잭션 0 |

### R-044 화면 오류 (변경 전 → 변경 후)
| 요청 | 변경 전 | 변경 후 |
|---|---|---|
| `GET /wiki/abc` (타입 오류) | 404 "찾을 수 없음" | ✅ 400, 레이아웃 안의 오류 안내("오류가 발생하였습니다…"), 화면에 `Exception`·스택 0 |
| `GET /wiki/999999` (대상 없음) | 404 | ✅ 404, "999999 자원이 존재하지 않습니다." |
| `POST /wiki/edit` (바인딩 오류) | 404, 레이아웃 있는 화면 | ✅ 400, 레이아웃 없는 오류 안내(로그아웃 링크 0) |
| `POST /wiki/replace/abc/2/1` | — | ✅ 400 |
| `GET /space/abc` | 400 공간 오류 화면 | ✅ 400, "공간 에러공지"(그대로) |
| 서버 오류(감싼 일반 예외) | 400 + 404 화면 | ✅ 500 + 오류 안내 (단위 테스트. 실제 예: 아래 `/upload`) |
| `POST /tempupload` (GET 전용 주소) | 405 Tomcat 기본 화면("HTTP Status 405") | ✅ 405, 오류 안내(`ERROR.jsp`, 기본 오류 페이지 추가) |

### 달라진 기대값 (R-044 영향)
- F15 "GET으로 상태를 바꾸던 주소는 GET으로 실행되지 않음": `/user/addfriend`, `/admin/group/adduser`, `/template/delete/1`, `/wiki/replace/1/1/1`은 **405**, `/wiki/removeFile`은 **400**(`/wiki/{번호}` 매핑과 겹쳐 타입 오류). 전에는 모두 404였는데, 오류 화면 JSP를 찾지 못한 404였다. 실행되지 않는 것은 같다. `GET /logout`은 404 그대로. `04_verify/10_test/README.md`의 기대값을 고쳤다.
- F4 가입 신청 `0`, 초대 `"FAIL"`: 개발 DB에 회원 2의 공간 1 가입 신청(`APPROVE`)과 초대가 이미 있어서 서비스가 중복으로 건너뛴 것이다(`SpaceService.joinRequest`의 `checkDuplicateJoinUser` → 0, `inviteRequest`의 `checkDuplicateInvitedUser` → `FAIL`. 데이터 상태). 브라우저 join·rest(가입 승인)와 권한 행렬(가입 승인)에서 동작을 확인했다.

### 시험 메모
- 시나리오는 README의 명령을 스크립트로 묶어 실행했다(위키 번호는 DB에서 조회. F14는 표시용 제목을 넣고 4개 화면에서 `<i>` 0 확인, 끝에 전체 백업으로 되돌림).
- 시험 중 Docker Desktop이 재시작되어 두 컨테이너가 종료(255)됐다. `docker compose --profile app up -d`로 다시 띄운 뒤 이어서 했다(앱 문제 아님).
- `POST /upload`(`CommonController.uploadFile`)는 500이다. 원본의 예제 코드라 작성자를 `bluepoet`로 고정하고 없는 테이블 `attachments`에 넣는다. 화면에서 부르는 곳이 없고(실제 업로드는 `/wiki/fileUpload`·`/user/profileUpload`, 브라우저 main에서 확인), 전에는 404 화면에 가려져 있었다. 이번 범위 밖(남은 위험).
- 화면 오류의 로그 레벨: 요청 값 오류(400)·지원하지 않는 방식(405)도 기존처럼 ERROR와 스택으로 남는다. 레벨 조정은 하지 않았다.

## 남은 위험
- `POST /upload` 예제 코드(위 메모). 지우거나 고칠지는 정하지 않았다.
- 오류 처리기의 뷰 이름과 JSP 파일 이름은 대소문자까지 맞아야 한다(`runtime-architecture.md` "화면 예외 처리"). 새 오류 화면을 만들 때 단위 테스트(`GliderwikiHandlerExceptionResolverTest`)에 뷰 이름을 추가한다.
- 운영용 이미지·시크릿 분리는 10단계(R-020·R-028). 배포하지 않음.
