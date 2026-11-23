# 스키마 관리와 새 DB 준비 (현재 기준)

최종 갱신: 2026-11-23 (R-023: 웹 인스톨러 제거)

웹 인스톨러를 지운 뒤(R-023) DB 스키마를 만들고 바꾸는 방법이다. **Flyway는 5단계(Spring Boot 전환)에서 넣는다**(2026-11-23 사용자 결정). 그때까지는 이 문서의 SQL 파일과 순서를 따른다.

## SQL 파일
모두 `src/main/webapp/WEB-INF/databases/mysql/` 아래에 있다.

| 파일 | 쓰임 |
|---|---|
| `table_definition_utf-8.sql` | **스키마 원본**. 전체 테이블 DDL(utf8). 외래 키는 없다 |
| `data_insert.sql` | **기본 데이터 원본**. 메뉴, 기본 공간·그룹, 코드 값. 1번 사용자를 만든 사람·기본 그룹 회원으로 참조한다 |
| `migration/YYYYMMDD_<내용>.sql` | 이미 있는 DB에 적용할 변경 SQL. 날짜 순서대로 적용한다 |
| `table_definition_euc-kr.sql`, `table_definition_utf8_unicode_ci.sql`, `0.drop_table.sql`~`4.index_create.sql`, `table_list.sql` | 인스톨러가 쓰던 파일. **지금은 쓰지 않는다.** 5단계에서 Flyway 기준선을 만들 때 정리한다 |

## 새 DB 준비 순서
1. DB를 만든다. 문자셋 utf8, `lower_case_table_names=1`(DDL은 대문자, 매퍼는 소문자 테이블 이름), `sql_mode`에 strict·`ONLY_FULL_GROUP_BY`를 넣지 않는다. 로컬 설정은 `01_planning/06_iac/local-dev-environment.md`와 같다.
2. `table_definition_utf-8.sql`을 실행한다.
3. `data_insert.sql`을 실행한다.
4. `migration/`의 파일을 이름(날짜) 순서대로 실행한다. 새 DB에 이미 반영된 변경이면 실행해도 결과가 같게 쓴다(아래 규칙).
5. 앱의 `jdbc.properties`를 그 DB에 맞춘다(R-030에서 외부 설정으로 옮길 예정).
6. 환경 변수 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`를 주고 앱을 시작한다. 사용자가 한 명도 없으면 앱이 그 값으로 관리자(1번 사용자, 등급 9)를 만든다(`InitialAdminCreator`). 로그인해서 비밀번호를 바꾸고 환경 변수를 지운다.

로컬 Docker는 1~3을 MySQL initdb로 하고, 관리자는 시드(`docker/mysql/initdb/02-dev-users.sql`)로 만든다. 그래서 로컬에서는 6이 필요 없다.

> 관리자는 반드시 1번 사용자여야 한다. 기본 데이터가 1번 사용자를 참조하기 때문이다. 외래 키가 없어서 2·3을 먼저 하고 관리자를 나중에 만들어도 된다.

## 초기 관리자 자동 생성 (`com.ltis.taswiki.install.InitialAdminCreator`)
| 상황 | 동작 |
|---|---|
| `we_user`에 사용자가 있음 | 아무것도 하지 않는다 |
| 사용자가 없고 값도 없음 | 경고 로그만 남기고 앱은 그대로 뜬다 |
| 사용자가 없고 값이 있음 | `WE_USER_IDX=1`, 승인됨, 이름 "어드민", 닉네임 `ADMIN`, 등급 9인 관리자를 만든다(사용자·프로필을 한 트랜잭션으로) |
| `we_user`를 조회하지 못함(스키마 없음 등) | 경고 로그만 남긴다 |

- 값은 환경 변수 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`, 없으면 JVM 시스템 속성 `taswiki.admin.id`·`taswiki.admin.password`에서 읽는다.
- 비밀번호는 회원 가입과 같은 방식으로 저장한다(128자 키 + `SecretKeyPBECipher`). R-018(6단계)에서 BCrypt로 바꿀 때 함께 고친다.
- 비밀번호와 키는 로그에 남기지 않는다. 아이디는 남긴다.

## 스키마를 바꿀 때 (Flyway 전까지)
1. `migration/YYYYMMDD_<내용>.sql`을 새로 만든다. 맨 위 주석에 요구사항 ID와 이유를 적는다.
2. 새로 설치하는 DB에도 반영되도록 `table_definition_utf-8.sql`·`data_insert.sql`도 같이 고친다. 그래서 변경 SQL은 **두 번 실행해도 결과가 같게** 쓴다(`UPDATE`의 조건, `CREATE TABLE IF NOT EXISTS`, 컬럼 추가 전 확인 등). MySQL 5.7에는 `ADD COLUMN IF NOT EXISTS`가 없으니 필요하면 주석으로 "새 DB에는 실행하지 않는다"고 적는다.
3. 로컬 DB에 적용하고, 작업 문서(02_plan·04_verify)의 회귀 범위에 D2를 넣는다.
4. 이미 커밋한 변경 SQL은 고치지 않는다. 고칠 것이 있으면 새 파일을 만든다(5단계에서 Flyway 파일로 그대로 옮기기 위해).

## 5단계(Flyway)에서 할 일
- 그 시점의 스키마와 기본 데이터로 기준선 `V1__baseline.sql`을 만들고, 이미 있는 DB는 `baselineOnMigrate`로 V1을 적용한 것으로 표시한다.
- `migration/`의 파일 중 V1 이후의 것을 `V2__...`부터 옮긴다.
- 인스톨러가 쓰던 SQL 파일과 `table_definition_utf-8.sql`·`data_insert.sql`의 역할을 Flyway 파일로 넘기고 정리한다.
- 로컬 initdb(`docker-compose.yml`)도 Flyway로 바꿀지 정한다.
