# 스키마 관리와 새 DB 준비 (현재 기준)

최종 갱신: 2026-12-24 (R-100: V17 헤더 메뉴 공간생성하기·내가개설한공간 숨김, `02_plan/02_screen/100-hide-space-menus.md`. R-095: V16 `WE_WIKI` 추가 컬럼 9개, `02_plan/04_data/95-wiki-request-columns.md`. 이전: R-094: V15 SEMU 메뉴·메뉴-위키 연결·엑셀 공유 테이블, `02_plan/04_data/94-semu-menu-shared-sheets.md`. 이전: R-077: V14 위키 잠금 해제, `02_plan/01_feature/76-remove-wiki-lock.md`. 이전: R-019: V9 헤더 메뉴·V10 접근 제어 IP 칸, `02_plan/02_screen/46-admin-system-screens.md`. 이전: R-051: V8 삭제 플래그 칸 삭제, `02_plan/04_data/44-wiki-delete-columns.md`. 이전: R-051: V7 위키 삭제 플래그, `02_plan/01_feature/43-author-wiki-delete.md`. 이전: R-049: V6 원본 홍보 메뉴 삭제, `02_plan/02_screen/34-wiki-list-screens.md`. 이전: R-017: V5 변환기 백업 테이블·본문 컬럼 MEDIUMTEXT, `02_plan/01_feature/33-glider-converter.md`. 이전: R-016: V4 템플릿 형식, `02_plan/02_screen/32-markdown-wiki-extras.md`. 이전: R-016: V3 위키 문서 형식, `02_plan/01_feature/30-markdown-engine.md`. 이전: R-018: V2 비밀번호 BCrypt 변환, `02_plan/09_security/27-bcrypt-account.md`. 이전: R-039 Flyway 도입 `24-spring-boot` 5-3, R-023 웹 인스톨러 제거)

DB 스키마와 기본 데이터는 **Flyway**가 관리한다. 앱이 기동할 때 Spring Boot가 Flyway를 실행해 아직 적용하지 않은 스크립트를 적용한다. 따로 SQL을 실행하는 단계는 없다.

## 구성
| 항목 | 값 |
|---|---|
| 라이브러리 | `flyway-core` **7.15.0** (`pom.xml`에서 버전 고정). Boot 2.7 BOM의 8.5는 Community Edition에서 MySQL 5.7을 지원하지 않는다("Flyway Teams Edition or MySQL upgrade required"). 7.15는 MySQL 5.7을 지원하는 마지막 Community 버전이다. MySQL 8 전환(로드맵 11단계) 때 BOM 버전(8.5 + `flyway-mysql`)으로 올린다 |
| 스크립트 위치 | `src/main/resources/db/migration` (`spring.flyway.locations`) |
| 이력 테이블 | `flyway_schema_history` |
| 기준선 | `baseline-on-migrate: true`, `baseline-version: 1`. 테이블은 있고 이력 테이블이 없는 DB(Flyway 이전에 만든 DB)는 V1을 적용한 것으로 표시하고 V1을 실행하지 않는다 |
| clean | `clean-disabled: true` (모든 테이블을 지우는 명령을 막는다) |
| 설정 | `application.yml`의 `spring.flyway`. 환경 변수로 덮어쓴다(예: `SPRING_FLYWAY_LOCATIONS`) |

## 스크립트
| 파일 | 내용 |
|---|---|
| `db/migration/V1__baseline.sql` | **기준선**. 전체 테이블 DDL(utf8, 외래 키 없음) + 기본 데이터(메뉴, 기본 공간·그룹, 코드 값). 웹 인스톨러 시절의 `table_definition_utf-8.sql`과 `data_insert.sql`을 이어 붙였고, 그 뒤의 변경 SQL 2개(`migration/20261122_hide_alarm_menu.sql`, `20261123_approved_users_default_group.sql`)가 반영돼 있다. 원본 SQL 파일들은 지웠다(git 이력에 있음) |
| `com.ltis.taswiki.install.migration.V2__bcrypt_passwords` (자바) | **비밀번호 BCrypt 변환**(R-018, 2026-11-24). `WE_USER_PWD`를 `VARCHAR(100)`으로, `WE_USER_PWD_RESET_YN CHAR(1) NOT NULL DEFAULT 'N'`(관리자 초기화 뒤 변경 필요, R-034) 추가, 회원마다 키로 옛 암호문을 복호화해 BCrypt로 다시 저장, `WE_USER_KEY` 삭제. 비밀번호가 비었거나 복호화하지 못한 회원은 비밀번호를 비운다(로그인 불가, 관리자 초기화로 복구, 로그에 회원 번호). 스프링 빈(`@Component`)이라 Spring Boot가 Flyway에 넘긴다. MySQL DDL이라 트랜잭션 밖에서 실행된다(중간에 실패하면 `flyway_schema_history`의 실패 행을 정리하고 백업으로 되돌린 뒤 다시 기동) |
| `db/migration/V3__wiki_format.sql` | **위키 문서 형식**(R-016, 2026-11-25). `WE_WIKI`·`WE_WIKI_BAK`에 `WE_WIKI_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER'`(옛 태그 문서 `GLIDER`, 마크다운 `MARKDOWN`). 기존 행은 모두 `GLIDER`. 자체 ORM 엔티티에는 넣지 않고 매퍼(89부터 `WeWikiDEM`·`MarkdownWikiDQM`, 전에는 `MarkdownWiki.xml`)에서만 다룬다(`runtime-architecture.md` "마크다운 위키") |
| `db/migration/V4__template_format.sql` | **템플릿 형식**(R-016, 2026-11-25, 32). `WE_TEMPLATE`에 `WE_TEMPLATE_FORMAT VARCHAR(10) NOT NULL DEFAULT 'GLIDER'`. 기존 템플릿은 모두 `GLIDER`(옛 편집기 목록에만), React 작성 화면이 만드는 것은 `MARKDOWN`. `WE_WIKI_FORMAT`과 같은 이유로 엔티티(`WeTemplate`)에 넣지 않고 매퍼(89부터 `WeWikiDEM`·`MarkdownWikiDQM`, 전에는 `MarkdownWiki.xml`)에서만 다룬다 |
| `db/migration/V5__glider_backup.sql` | **옛 위키 변환기**(R-017, 2026-11-25, 33). 원문 백업 테이블 `WE_GLIDER_BACKUP`(대상 `WIKI`·`BAK`·`TEMPLATE`, 대상 키 유일, 변환 전 원문·HTML, 변환한 마크다운의 MD5). 앱은 읽지 않고 변환기(`converter/`)만 쓴다. 그리고 `WE_WIKI`·`WE_WIKI_BAK`의 `WE_WIKI_TEXT`·`WE_WIKI_MARKUP`, `WE_TEMPLATE`의 `WE_TEMPLATE_TEXT`·`WE_TEMPLATE_MARKUP`을 `TEXT` → `MEDIUMTEXT`(NULL 허용·주석은 V1 그대로). `TEXT`(65,535바이트)는 SQL 모드가 strict가 아니어서 긴 본문이 오류 없이 잘렸다(마크다운 API는 200,000자까지 받음) |
| `db/migration/V17__hide_space_menus.sql` | **헤더 메뉴 공간생성하기·내가개설한공간 숨김**(R-100, 2026-12-24, 100, 사용자 요구). 맨 위 M `/app/spaces/new`와 공간정보 아래 C `/app/spaces?scope=owned`를 `WE_USE_YN = 'N'`으로. V9·V11처럼 종류·주소로 찾고 지우지 않는다(관리자가 헤더 메뉴 화면에서 다시 켬). 공간 만들기는 공간 목록 단추, 개설한 공간은 공간 목록 탭 |
| `db/migration/V16__wiki_request_columns.sql` | **`WE_WIKI` 추가 컬럼 9개**(R-095, 2026-12-24, 95, 사용자 요구). 사내 DB의 `WE_WIKI`에 더해 쓰던 `svc_dmnd_id`·`CRLTN_YMD`·`DMND_CL_NM`·`STS_NM`·`DEV_PIC_NM`·`ANL_TICKET`·`DEV_TICKET`·`TEST_PIC_NM`(모두 `CHAR`, NULL)과 `STORY_POINT INT(3) NOT NULL DEFAULT 0`을 맨 뒤에. 자체 ORM 엔티티(`WeWiki`)·매퍼에 넣지 않는다. `WE_WIKI_BAK`은 그대로 |
| `db/migration/V15__semu_menu_shared_sheets.sql` | **SEMU 메뉴·메뉴-위키 연결·엑셀 공유 테이블**(R-094, 2026-12-24, 94, 사용자 요구). 사내 DB에서 쓰던 `WE_SEMU_MENU`(메뉴 트리, 기본 키 `MENU_ID`)·`WE_SEMU_MENU_WIKI`(메뉴-위키 연결, 키 없음)·`SHARED_SHEETS`(엑셀 공유, 기본 키 `sheet_id`)를 원래 DDL 그대로 만든다(문자셋 SEMU 2개 utf8mb4, `SHARED_SHEETS` utf8, `SHARED_SHEETS` 컬럼은 소문자). 테이블만, 데이터·앱 코드 없음 |
| `db/migration/V14__remove_wiki_lock.sql` | **위키 잠금 해제**(R-077, 2026-12-09, 76, 사용자 결정: 잠금 기능 삭제). 사용 중인 위키의 보호 코드 `2`(잠금)를 `0`(기본)으로. 지운 위키(`9`)와 리비전 백업(`WE_WIKI_BAK`)은 그대로 |
| `db/migration/V13__metanet_default_texts.sql` | **원본 기본 문구를 metanet으로**(R-032, 2026-11-26, 53, 사용자 요구). V1이 넣은 기본 공간 설명("GLiDER™ Wiki 기본 공간입니다…")과 기본 그룹 설명("글라이더 위키 기본 그룹(삭제불가)")이 원래 문구 그대로인 행만 바꾼다 |
| `db/migration/V12__drop_unused_tables.sql` | **쓰지 않는 테이블 삭제**(R-029, 2026-11-26, 52, 사용자 결정: 알림 관련은 남김). `WE_SEND_MAIL`·`WE_LICENSE`·`WE_PATCH`·`WE_BANNER`·`WE_FUNCTION`·`WE_MARKUP_TAG`·`WE_LOG`·`WE_USER_JOB`·`WE_USER_POSITION`·`WE_INSTALL_USER`·`WE_BBS_ATTACHMENT`·`WE_WIKI_VIEWER`·`WE_WIKI_GRAPH` 13개를 `DROP TABLE IF EXISTS`. 원본 이력은 백업하지 않는다. 남김: 알림(`WE_ALARM_INFO`·`WE_USER_ALARM`·`WE_META_INFO`, `WE_NOTI_CHECKED`), 변환기의 `WE_GLIDER_BACKUP` |
| `db/migration/V11__legacy_menu_names.sql` | **헤더 메뉴를 옛 이름·순서로**(R-052, 2026-11-26, 50, 사용자 결정). 맨 위 대시보드 숨김, 공간 만들기 → 맨 위 공간생성하기, 공간정보·위키관리·내 정보와 하위 메뉴의 옛 이름·순서. 주소는 React 화면 그대로. 종류·주소로 찾는다 |
| `db/migration/V10__access_ip_length.sql` | **접근 제어 IP 칸 45자**(R-019 9-4, 2026-11-26, 46). 차단 IP를 표준 문자열(IPv6 전체 형식 39자)로 저장하려고 `WE_ACCESS.WE_TARGET_IP`를 30자 → 45자 |
| `db/migration/V9__react_header_menus.sql` | **React 헤더 기본 메뉴 정리**(R-019 9-4, 2026-11-26, 46, 사용자 결정: 헤더가 메뉴 데이터를 읽음). 종류·이름·주소로 찾아: 대시보드(M) 추가, 묶음(공간·위키·내 정보)의 주소를 빈 값으로, 옛 M "공간생성하기"를 공간의 하위로, 하위 C 주소를 React 화면(`/app/…`)으로, 활동내역 숨김. T·S 메뉴는 그대로 |
| `db/migration/V8__drop_wiki_del_yn.sql` | **위키 삭제 플래그 칸 삭제**(R-051, 2026-11-26, 44). V7의 `WE_DEL_YN`을 지운다(사용자 결정: 삭제는 원래의 `WE_USE_YN='N'` + 보호 코드 9로 나타내고 지운 회원·시각만 추가). `WE_DEL_USER`·`WE_DEL_DATE`는 남긴다 |
| `db/migration/V7__wiki_delete_flag.sql` | **위키 삭제 플래그**(R-051, 2026-11-26, 43). `WE_WIKI`에 `WE_DEL_YN CHAR(1) NOT NULL DEFAULT 'N'`·`WE_DEL_USER`·`WE_DEL_DATE`. 지울 때 행을 남기고 플래그·지운 회원·시각을 적는다(관리자·글쓴이 구분 없음). 이미 지운 문서(사용 안 함 + 보호 코드 9)는 그때의 수정자·수정일로 채운다(공간 삭제로 숨은 위키는 그대로). 자체 ORM 엔티티(`WeWiki`)에 넣지 않는다 |
| `db/migration/V6__remove_promo_menus.sql` | **원본 홍보 메뉴 삭제**(R-049, 2026-11-25, 34). `WE_MENU`의 시스템 메뉴(종류 `S`) 중 원본 홍보·소개 메뉴 7개(`Wiki란`·`GLiDER소개`·`라이센스정책`·`다운로드`·`Wiki 100% 활용하기`·`Wiki 버전정보`·`후원하기`)를 종류와 이름으로 지운다(번호가 아니라서 원본 기본 데이터를 가진 사내 DB에서도 같은 행만). `둘러보기`(`/dashboard`)는 남긴다. 데이터만 바꾸고 스키마는 그대로 |
| `docker/flyway-dev/R__dev_seed.sql` | **로컬 개발 계정**(반복 마이그레이션). WAR에 들어가지 않고, 로컬 compose의 앱 서비스만 `SPRING_FLYWAY_LOCATIONS`로 이 폴더를 더한다. 내용은 `01_planning/06_iac/local-dev-environment.md` "개발 계정" |

기본 데이터는 1번 사용자를 공간·그룹을 만든 사람과 기본 그룹 회원으로 참조한다. 그래서 **관리자는 1번 사용자**여야 한다. 외래 키가 없어서 기본 데이터를 먼저 넣고 관리자를 나중에 만든다.

## 새 DB 준비 순서
1. 빈 DB를 만든다. 문자셋 utf8, `lower_case_table_names=1`(DDL은 대문자, 매퍼는 소문자 테이블 이름), `sql_mode`에 strict·`ONLY_FULL_GROUP_BY`를 넣지 않는다. 로컬 설정은 `01_planning/06_iac/local-dev-environment.md`와 같다.
2. 앱의 DB 접속 값(`DB_HOST`·`DB_PORT`·`DB_NAME`·`DB_USERNAME`·`DB_PASSWORD`)을 그 DB에 맞춘다.
3. 환경 변수 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`를 주고 앱을 시작한다. Flyway가 V1을 적용한 뒤, 사용자가 한 명도 없으므로 앱이 그 값으로 관리자(1번 사용자, 등급 9)를 만든다(`InitialAdminCreator`, `@DependsOnDatabaseInitialization`으로 Flyway 다음에 실행). 로그인해서 비밀번호를 바꾸고 환경 변수를 지운다.

로컬 Docker는 MySQL 컨테이너가 빈 `glider` DB만 만들고, 앱이 기동할 때 V1과 개발 계정(R)을 적용한다. 개발 계정이 있으므로 3의 환경 변수는 필요 없다.

## 이미 있는 DB
- Flyway 이전에 만든 DB(이력 테이블이 없음)는 처음 기동할 때 기준선 V1로 표시된다. 이 DB는 **V1과 같은 상태여야 한다**: 웹 인스톨러·initdb로 만들고 `migration/`의 변경 SQL 2개를 적용한 DB. 배포한 환경은 없고 개발 DB만 해당한다(2026-11-24 확인: 개발 DB와 빈 DB에서 만든 스키마의 `mysqldump --no-data`가 같음).
- 그 뒤로는 새 V 파일만 적용된다.

## 초기 관리자 자동 생성 (`com.ltis.taswiki.install.InitialAdminCreator`)
| 상황 | 동작 |
|---|---|
| `we_user`에 사용자가 있음 | 아무것도 하지 않는다 |
| 사용자가 없고 값도 없음 | 경고 로그만 남기고 앱은 그대로 뜬다 |
| 사용자가 없고 값이 있음 | `WE_USER_IDX=1`, 승인됨, 이름 "어드민", 닉네임 `ADMIN`, 등급 9인 관리자를 만든다(사용자·프로필을 한 트랜잭션으로) |
| `we_user`를 조회하지 못함 | 경고 로그만 남긴다 |

- 값은 환경 변수 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`, 없으면 JVM 시스템 속성 `taswiki.admin.id`·`taswiki.admin.password`에서 읽는다.
- 비밀번호는 회원 가입과 같은 방식(`PasswordService`, BCrypt)으로 저장한다(2026-11-24 R-018. 전에는 128자 키 + PBE). 아이디는 소문자로 저장한다(로그인이 소문자로 조회, R-034).
- 비밀번호는 로그에 남기지 않는다. 아이디는 남긴다.

## 스키마를 바꿀 때
1. `src/main/resources/db/migration/V<다음 번호>__<내용>.sql`을 새로 만든다(예: `V4__<내용>.sql`). SQL로 할 수 없는 변환(예: V2의 비밀번호 복호화)은 `com.ltis.taswiki.install.migration`에 `BaseJavaMigration`을 상속한 `@Component` 클래스 `V<번호>__<내용>`으로 만든다. 맨 위 주석에 요구사항 ID와 이유를 적는다. 번호는 정수로 이어서 붙인다.
2. 새 DB와 기존 DB가 같은 파일을 실행하므로 다른 SQL 파일을 같이 고칠 필요가 없다.
3. **이미 커밋한 V 파일은 고치지 않는다.** 체크섬이 바뀌면 그 파일을 적용한 DB에서 앱이 뜨지 않는다(Flyway 검증 실패). 고칠 것이 있으면 새 V 파일을 만든다.
4. 로컬 DB에 적용(앱 재시작)하고, 작업 문서(02_plan·04_verify)의 회귀 범위에 D2를 넣는다. 빈 DB에서도 기동해 본다.
5. 개발 계정 시드(`R__dev_seed.sql`)는 고치면 다시 실행되므로 두 번 실행해도 결과가 같게 쓴다.
