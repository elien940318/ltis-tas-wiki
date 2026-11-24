# 13. 웹 인스톨러 제거, 초기 관리자 자동 생성 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-023 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계 "Boot 이전 사전 정리"의 세 번째 작업. Flyway는 5단계(2026-11-23 사용자 결정) |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `24-spring-boot`(Flyway 도입: 스키마 원본 SQL과 인스톨러 SQL을 `V1__baseline.sql`로 합치고 지움, 초기 관리자를 Flyway 다음에 실행, `schema-management.md` 새로 씀), `27-bcrypt-account`(초기 관리자 비밀번호를 BCrypt로, 아이디 소문자 저장) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/06_iac/13-remove-web-installer.md` |
| 검증 기록 | `04_verify/06_iac/13-remove-web-installer.md` |

## 배경
웹 인스톨러(`/admin/install`)는 처음 설치할 때 화면에서 DB 접속 정보를 받아 `jdbc.properties`를 쓰고, 테이블을 만들고, 관리자 계정을 만든 뒤 `init.properties`를 `install.status=Y`로 바꾼다. 실행 중에 webapp 안의 파일을 고치는 방식이라 Docker 운영과 맞지 않고, 설치 전에는 인증 없이 열린다.

## 조사 결과 (2026-11-23)
- **저장소의 `init.properties`가 `install.status=N`이다.** 그래서 지금 로컬 앱에서도 `/admin/install`이 인증 없이 열린다(`curl` 200). 보안 설정은 `/admin/install`, `/admin/install/*`, `/admin/installUpload`를 `filters="none"`으로 둔다.
  - `GET /admin/install/jdbcConnection?jdbc_url=...`은 받은 값으로 `jdbc.properties`를 덮어쓴다. 다음 재시작부터 앱이 다른 DB에 붙는다.
  - `GET /admin/install/dropTables`는 앞 단계에서 받은 접속 정보로 테이블을 모두 지운다.
  - `POST /admin/installUpload`는 인증 없이 파일을 올리고, 리눅스면 업로드 폴더에 `chmod -R 755`를 실행한다.
  - 관리자 생성 단계는 원본 업체 서버(`gliderwiki.org`)에 설치 정보를 보낸다.
- `install.status`를 읽는 곳은 `InstallController`뿐이다. 다른 기능에는 영향이 없다.
- 인스톨러만 쓰는 클래스: `InstallController`, `SingleDatasourceDao`, `LoadTableData`, `MySQLVariable`, `ShellCommands`. `InstallPropertyUtil.CreateCionfigProperties`는 라이선스 키 화면(`PatchController`)도 쓴다.
- 관리자 계정은 반드시 **1번 사용자**여야 한다. 기본 데이터(`data_insert.sql`)가 1번 사용자를 공간·그룹의 만든 사람으로 쓰고, 1번 사용자를 기본 그룹(`we_group_user (1,1)`)에 넣는다. DDL에 외래 키가 없어서 기본 데이터를 먼저 넣고 사용자를 나중에 넣어도 된다.
- 로컬 Docker DB는 인스톨러 없이 initdb SQL로 만든다(`01-schema` → `02-dev-users`(관리자 1번 포함) → `03-base-data` → `04-dev-extras`).
- 이미 있는 DB용 변경 SQL을 모으는 폴더가 있다: `WEB-INF/databases/mysql/migration/` (`20261122_hide_alarm_menu.sql`).

## 결정
- **인스톨러 삭제**: 컨트롤러, 화면(`install.jsp`), 인스톨러 전용 클래스 4개, 보안 설정의 인스톨러 규칙, `init.properties`(`install.status`), 개발용 링크 목록(`list.jsp`)의 인스톨러 링크.
- **초기 관리자 자동 생성**: 앱이 시작될 때 `we_user`에 사용자가 **한 명도 없으면** 환경 변수 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`(없으면 JVM 시스템 속성 `taswiki.admin.id`·`taswiki.admin.password`)로 관리자를 1번 사용자로 만든다. 사용자가 한 명이라도 있으면 아무것도 하지 않는다(기존 데이터를 건드리지 않음). 사용자가 없는데 값도 없으면 경고 로그만 남기고 앱은 그대로 뜬다.
  - 관리자: `WE_USER_IDX=1`, 등급 9, 승인됨(`Y`), 이름 "어드민", 닉네임 `ADMIN`(인스톨러와 같음). 비밀번호 키는 가입과 같이 128자 난수, 암호화도 가입과 같은 방식(`SecretKeyPBECipher`). R-018(6단계)에서 BCrypt로 바꿀 때 함께 고친다.
  - 비밀번호는 로그에 남기지 않는다. 처음 로그인한 뒤 비밀번호를 바꾸고 환경 변수를 지우도록 안내한다.
  - 사용자 1명과 프로필 1건을 한 트랜잭션으로 넣는다. 기본 그룹 소속(`we_group_user (1,1)`)은 기본 데이터에 있다.
  - 클래스는 `com.ltis.taswiki.install.InitialAdminCreator`(`@Service`)에 둔다. 루트 컨텍스트에서만 만들어진다(서블릿 컨텍스트 스캔은 `@Service`를 제외).
- **스키마**: 지금처럼 SQL 파일로 만든다(Flyway는 5단계). 새 DB를 준비하는 순서와 변경 SQL 규칙을 `01_planning/04_data/schema-management.md`에 적는다. 그 사이의 스키마·데이터 변경은 `migration/YYYYMMDD_<내용>.sql`로 모으고, 5단계에서 Flyway 파일(V2, V3…)로 옮긴다.
- 인스톨러만 쓰던 SQL 파일(`table_definition_euc-kr.sql`, `table_definition_utf8_unicode_ci.sql`, `0.~4.*.sql`, `table_list.sql`)은 이번에 지우지 않는다. 5단계에서 Flyway 기준선(V1)을 만들 때 정리한다(문서에 "쓰지 않음"으로 적는다).
- `docker-compose.yml`의 앱에 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`를 넘긴다(기본값 빈 값). 로컬 개발은 시드(`02-dev-users.sql`)가 관리자를 만들기 때문에 평소에는 쓰이지 않는다.

## 범위
**포함**
- 삭제: `install/InstallController`, `install/SingleDatasourceDao`, `install/LoadTableData`, `install/MySQLVariable`, `install/ShellCommands`, `views/admin/install/install.jsp`, `WEB-INF/spring/properties/config/init.properties`
- `InstallPropertyUtil`: `CreateJDBCProperties`, `createInitProperties` 제거(`CreateCionfigProperties`는 `PatchController`가 써서 남김, R-028)
- `SystemConst.INIT_NAME`(다른 사용처가 없으면 제거)
- 보안 설정: 인스톨러 규칙 3줄 제거
- `views/list.jsp`: 인스톨러 링크 제거
- 추가: `install/InitialAdminCreator`
- `docker-compose.yml`, `docker/mysql/initdb/02-dev-users.sql`(주석)
- 문서: `01_planning/04_data/schema-management.md`(새로 만듦), `runtime-architecture.md`, `local-dev-environment.md`, `README.md`, 회귀 기준(F8 교체, D2 문구), 검증 시나리오(`04_verify/10_test/README.md`)

**제외**
- Flyway(5단계, R-023의 나머지)
- 라이선스 키 화면(`PatchController`)의 `config.properties` 쓰기, 원본 업체 서버 연동(`PatchServiceRest`, `WeInstallUser`) → R-028
- 인스톨러만 쓰던 SQL 파일 정리 → 5단계
- 관리자 로그인 화면(`adminLogin.jsp`)이 쓰는 `install.css`(이름만 install이고 로그인 화면이 씀)

## 완료 기준
- [x] B3: `src`(main·test)·`docker`·`pom.xml`에서 `InstallController|SingleDatasourceDao|LoadTableData|MySQLVariable|ShellCommands|admin/install|installUpload|install\.status|init\.properties|INIT_NAME|CreateJDBCProperties|createInitProperties` 0건
- [x] `/admin/install`, `/admin/install/dropTables`, `/admin/install/jdbcConnection`, `POST /admin/installUpload`가 더 이상 인스톨러로 동작하지 않음(404 또는 로그인 요구)
- [x] 초기 관리자: (1) 사용자가 있으면 아무것도 하지 않음, (2) 사용자가 없고 값이 없으면 경고 로그만, (3) 사용자가 없고 값이 있으면 1번 관리자가 생기고 그 비밀번호로 로그인·관리자 화면 진입
- [x] 로그에 관리자 비밀번호·키가 없음(F10)
- [x] B1, B2, B4(16건 실패 0), F1, F7, D1
- [x] 줄바꿈이 바뀐 파일 없음
- [x] 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B3·B4 | 클래스 삭제, 루트 컨텍스트에 시작 시 실행되는 빈 추가 |
| ✅ | F1 | 관리자 로그인(자동 생성한 계정 포함) |
| ✅ | F7 | 관리자 화면 진입, 보안 설정 변경 |
| ✅ | F8 | 인스톨러 제거 확인(항목을 "초기 관리자 생성"으로 교체) |
| ✅ | F10 | 관리자 비밀번호가 로그에 없는지 |
| ✅ | D1 | 매퍼 변경 없음 확인(새 코드는 JdbcTemplate) |
| ⛔ | D2 | 스키마 변경 없음 |
| ⛔ | S·F2~F6·F9 | 공통 레이아웃·위키·업로드·가입 코드는 바뀌지 않음 |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-023 진행, Flyway 시점 결정)
- [x] 2. 인스톨러 삭제
- [x] 3. 초기 관리자 자동 생성
- [x] 4. 문서(스키마 관리, 아키텍처, 로컬 환경, README, 회귀·시나리오)
- [x] 5. 검증
- [x] 6. sdd 기록, 커밋·푸시

## 현재 메모
- 2026-11-23: 조사 중 R-033의 회귀를 발견했다. 예전 인증 처리(`updateUserAuth`)는 인증한 회원을 기본 그룹(`we_group_user`, 그룹 1)에 넣었는데, R-033의 관리자 승인은 `WE_USER_AUTH_YN`만 바꾼다. 이 작업 범위가 아니므로 별도 요구사항(R-038)으로 등록했다. Flyway는 R-039(5단계)로 분리했다.

## 검증 방법
`04_verify/06_iac/13-remove-web-installer.md`에 기록한다.
