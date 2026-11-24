# 13. 웹 인스톨러 제거, 초기 관리자 자동 생성 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-023 (3단계 범위. Flyway는 5단계) |
| 계획 | `02_plan/06_iac/13-remove-web-installer.md` |
| 이후 변경 | `24-spring-boot`(Flyway 도입: 스키마 원본 SQL과 인스톨러 SQL을 `V1__baseline.sql`로 합치고 지움, 초기 관리자를 Flyway 다음에 실행, `schema-management.md` 새로 씀), `27-bcrypt-account`(초기 관리자 비밀번호를 BCrypt로, 아이디 소문자 저장) |
| 검증 | `04_verify/06_iac/13-remove-web-installer.md` |
| 구현일 | 2026-11-23 |

## 지운 것
| 파일 | 내용 |
|---|---|
| `install/InstallController` | 인스톨러 화면과 단계별 처리(`/admin/install`, `jdbcConnection`, `createTables`, `dropTables`, `loadData`, `mailSend`, `/admin/installUpload`), 원본 업체 서버에 설치 정보 등록 |
| `install/SingleDatasourceDao`, `LoadTableData`, `MySQLVariable`, `ShellCommands` | 인스톨러만 쓰던 DB 직접 연결·SQL 파일 실행·셸 명령(`uname`, `chmod`) |
| `views/admin/install/install.jsp` | 인스톨러 화면 |
| `WEB-INF/spring/properties/config/init.properties` | `install.status=N`(저장소 상태 그대로라 인스톨러가 열려 있었음) |
| `InstallPropertyUtil.CreateJDBCProperties`, `createInitProperties` | `jdbc.properties`, `init.properties` 쓰기. `CreateCionfigProperties`는 라이선스 키 화면이 써서 남기고, 그 안의 `install.status=Y` 쓰기만 지움 |
| `SystemConst.INIT_NAME`, `MYSQL_DB_PATH`, `MYSQL_DRIVER_NAME` | 인스톨러만 쓰던 상수 |
| 보안 설정 | `/admin/install`, `/admin/install/*`, `/admin/installUpload`의 `filters="none"` |
| `views/list.jsp` | 개발용 링크 목록의 인스톨러 링크 |

## 추가한 것
**`install/InitialAdminCreator`** (`@Service`, `@PostConstruct`)
- `SELECT COUNT(*) FROM we_user`가 0이면 환경 변수 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`(없으면 시스템 속성 `taswiki.admin.id`·`taswiki.admin.password`)를 읽는다.
- 값이 있으면 `we_user`(`WE_USER_IDX=1`, 이름 "어드민", 닉네임 `ADMIN`, 승인 `Y`)와 `we_profile`(등급 9)을 `TransactionTemplate` 안에서 `JdbcTemplate`으로 넣는다. 비밀번호 키는 `StringUtil.stringBuffersChars(128)`, 암호화는 `SecretKeyPBECipher.setUserPassword`(가입과 같음).
- 값이 없으면 경고 로그, 테이블 조회가 실패하면 경고 로그(예외 이름만). 어느 경우에도 앱 기동을 막지 않는다.
- 아이디는 앞뒤 공백을 지우고, 비밀번호는 받은 그대로 쓴다. 로그에는 아이디와 환경 변수 이름만 남긴다.
- 이 프로젝트의 slf4j(1.5 계열)는 인자 3개 이상을 가변 인자로 받지 못해 `Object[]`로 넘긴다(처음 버전이 컴파일 오류).
- 데이터소스는 `@Qualifier("dataSource")`(log4jdbc 프록시. 원본 `dataSource-common`과 둘이라 이름으로 고름).

**설정**
- `docker-compose.yml`: 앱에 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`를 넘긴다(기본 빈 값). MySQL initdb 주석을 새 DB 준비 문서로 연결.
- `docker/mysql/initdb/02-dev-users.sql`: 주석을 "관리자는 1번 사용자여야 한다, 운영은 `InitialAdminCreator`"로.

## 문서
- 새로 만듦: `01_planning/04_data/schema-management.md` (SQL 파일의 역할, 새 DB 준비 순서, 초기 관리자 동작, Flyway 전까지 변경 SQL 규칙, 5단계에서 할 일)
- `runtime-architecture.md`(DB 준비와 초기 관리자 절, 원본 업체 서버 연동 설명, 인스톨러 위험 항목 삭제), `local-dev-environment.md`(인스톨러 언급 교체, 메일 문구 정리), `README.md`, `sdd/README.md`, 회귀 기준(F8 → 초기 관리자, D2 문구), 검증 시나리오(F8 404 확인, "초기 관리자 확인" 절)
- 요구사항 대장(R-023 진행 → 완료, Flyway 5단계 결정), 로드맵(진행 현황, 7장 미결 사항)

## 회귀 범위
계획과 같다: B1·B2·B3·B4, F1, F7, F8, F10, D1. 공통 레이아웃·위키·업로드·가입(S, F2~F6, F9)은 코드가 바뀌지 않아 제외.

## 범위 밖으로 남긴 것
- Flyway(5단계), 인스톨러만 쓰던 SQL 파일 정리(5단계)
- 라이선스 키 화면의 `config.properties` 쓰기와 원본 업체 서버 연동(`PatchController`, `PatchServiceRest`, `WeInstallUser`) → R-028
- 관리자 로그인 화면이 쓰는 `install.css`(이름만 install)
