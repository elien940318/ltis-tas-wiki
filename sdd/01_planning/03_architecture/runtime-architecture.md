# 런타임 아키텍처 (현재 기준)

> 기능별 파일 경로는 `code-map.md`(기능 지도), 클래스·매퍼·화면 파일 하나하나의 설명과 상태는 `code-index.md`(자동 생성, R-072)를 본다.
> 서비스·데이터 계층의 구조(SVC·SVCImpl → BIZ → DEM·DQM → Mapper XML)와 이름 규칙은 `application-layering.md`(R-091)를 본다.
> 유지보수 문서(R-073): 권한 `09_security/permission-matrix.md`, 데이터 `04_data/data-dictionary.md`, 용어 `03_architecture/glossary.md`, 운영 `06_iac/operations.md`·`configuration.md`·`dependencies.md`, 알려진 제약 `08_nonfunctional/known-issues.md`, 관리자 안내 `02_screen/admin-guide.md`(모두 `sdd/01_planning` 아래).

최종 갱신: 2026-12-16 (R-092 기능 패키지마다 계층 폴더 svc·impl·biz·dao·vo `02_plan/03_architecture/92-layering-packages.md`. R-091 서비스·데이터 계층 표준 구조: 트랜잭션 경계 SVCImpl·남은 정리 `02_plan/03_architecture/91-layering-cleanup.md`, 서비스 계층 `90-layering-service-svc-biz.md`, 데이터 계층 `89-layering-data-mappers.md`, 규칙·매퍼 인터페이스 스캔·대시보드 시범 `88-layering-foundation.md`. R-090 마크다운 활용 안내 `02_plan/02_screen/87-markdown-guide.md`. R-078 다크 모드 토글 스위치 `02_plan/02_screen/77-color-scheme-switch.md`. R-077 위키 잠금 삭제 `02_plan/01_feature/76-remove-wiki-lock.md`. 위키 이동 R-066·R-067 `02_plan/01_feature/65-wiki-move.md`·`66-wiki-move-group-manager.md`; 지운 그룹·뺀 그룹 회원의 공간 권한 회수 R-068 `02_plan/09_security/67-inactive-group-access.md`; 표 붙여 넣기 R-069 `02_plan/02_screen/68-table-paste.md`; 코드 강조 R-070 `02_plan/02_screen/69-code-highlight.md`; 다크 모드 R-071 `02_plan/02_screen/70-dark-mode.md`; 회원 등급별 역할 정리. 이전 2026-11-25: 내 정보 화면 React 전환 R-019 9-3 `02_plan/02_screen/40-my-info-screens.md`; 대시보드 React 전환 R-019 9-3 `02_plan/02_screen/39-dashboard-screen.md`; 공간 게시판 React 전환 R-019 9-2 `02_plan/02_screen/38-space-board-screens.md`; 공간 관리 화면 React 전환과 그룹 공개 공간의 회원 권한 R-019 9-2 `02_plan/02_screen/36-space-manage-screens.md`; 공간 보기 화면 React 전환 R-019 9-2 `02_plan/02_screen/35-space-view-screens.md`; 위키 목록 화면 React 전환·원본 홍보 자료와 시험 주소 제거 R-019 9-1·R-049 `02_plan/02_screen/34-wiki-list-screens.md`; 옛 위키 문서 변환기 R-017 8-1 `02_plan/01_feature/33-glider-converter.md`; 마크다운 위키 첨부·템플릿·내보내기·하위 글·리비전 R-016 8단계 `02_plan/02_screen/32-markdown-wiki-extras.md`; React 위키 화면 R-016 8단계 `02_plan/02_screen/31-markdown-wiki-screens.md`; 마크다운 위키 엔진 `02_plan/01_feature/30-markdown-engine.md`; React 화면 기반 R-019 7단계 `02_plan/03_architecture/29-react-foundation.md`; 비밀번호 BCrypt·계정 R-018·R-034 `02_plan/09_security/27-bcrypt-account.md`; Spring Boot 2.7.18 실행형 WAR·Flyway·화면 오류 응답, 5단계 — `02_plan/03_architecture/24-spring-boot.md`)

## 스택
| 항목 | 버전·구성 | 근거 |
|---|---|---|
| 언어 | Java 11 (`maven.compiler.release=11`, 빌드·실행 JDK 11) | `pom.xml` |
| 실행 | **Spring Boot 2.7.18 실행형 WAR**(`java -jar ltis-tas-wiki.war`), 내장 Tomcat 9(JSP 없음, 2026-11-26 48에서 `tomcat-embed-jasper`와 함께 지움). 시작 클래스 `TasWikiApplication`. `SpringBootServletInitializer`를 상속해 **외장 Tomcat에도 배포할 수 있다**(`webapps/ROOT.war`. 2026-11-26 49 사용자 결정으로 유지, 확인은 `99_toolchain/war/external-tomcat.sh`). `web.xml`도 `src/main/webapp` 폴더도 없다(49) | `pom.xml`, `TasWikiApplication.java` |
| 프레임워크 | Spring 5.3.39, Spring Security 5.7.14, MyBatis 3.5.16 + mybatis-spring 2.1.2, Jackson 2.15.4(SiteMesh 2.4는 48에서 지움). Boot BOM보다 높은 4단계 버전을 BOM import 순서로 유지. **설정은 XML**(`classpath:spring/**`)을 `@ImportResource`로 가져온다. DWR은 2026-11-23 삭제(R-022) | `pom.xml`, `src/main/resources/spring` |
| 설정 값 | `application.yml`(프로필 `local` 기본·`prod`). DB 접속은 환경 변수 `DB_HOST`·`DB_PORT`·`DB_NAME`·`DB_USERNAME`·`DB_PASSWORD`, 데이터 폴더는 `TASWIKI_DATA_DIR`. 앱 설정 `config.properties`는 첨부 크기(`file.maxSize`)만 남았다(쓰지 않던 `we.active.key` 등은 2026-11-26 51에서 지움). **`prod` 프로필은 개발 기본값을 쓰지 않는다**: `DB_HOST`·`DB_USERNAME`·`DB_PASSWORD`·`TASWIKI_REMEMBER_ME_KEY`가 없거나 비면 기동하지 않는다(자리 표시자 + `ProdConfigCheck`, R-028). 운영 이미지·환경 변수는 `01_planning/06_iac/production-image.md` | `src/main/resources/application.yml` |
| DB 연결 | HikariCP(Boot) + MySQL 커넥터 8(`com.mysql:mysql-connector-j`). 접속 주소에 `useSSL=false`(JDK 11이 MySQL 5.7의 TLS를 거부), `sendFractionalSeconds=false`(밀리초를 보내면 저장 직후 같은 값으로 다시 조회하지 못함), `zeroDateTimeBehavior=CONVERT_TO_NULL`, `serverTimezone=Asia/Seoul` | `application.yml` |
| 스키마 | Flyway 7.15.0(MySQL 5.7을 지원하는 마지막 Community 버전). 앱이 기동할 때 `classpath:db/migration`의 `V<N>__*.sql`을 적용한다. 기준선 `V1__baseline.sql`(테이블 43개 + 기본 데이터), 이력 테이블이 없는 기존 DB는 V1로 표시(`baseline-on-migrate`), `clean-disabled`. 규칙은 `01_planning/04_data/schema-management.md` | `application.yml` `spring.flyway` |
| 로그 | logback(Boot 기본) + slf4j, 콘솔 출력. log4j 1.x·log4jdbc는 없다 | `application.yml` `logging.level` |
| 헬스 체크 | actuator `/actuator/health`(DB 포함)만 연다. 비로그인 GET 허용. 그 밖의 actuator 끝점은 꺼져 있다 | `application.yml`, 보안 XML |
| 빌드 | Maven, WAR 패키징(`ltis-tas-wiki.war`, `spring-boot-maven-plugin` repackage). 의존성은 모두 Maven Central에서 받는다(저장소 안 `lib/repo`의 flexjson은 48에서 쓰는 곳이 없어져 지움). React 화면은 같은 `mvn package` 안에서 `frontend-maven-plugin`이 Node 26.13.1로 빌드해 클래스패스 `app/`(WAR 안 `WEB-INF/classes/app/`, 49. 전에는 WAR 루트 `/app/`)에 넣는다(아래 "프런트엔드"). 패키징을 JAR로 바꿀 때는 pom만 고치면 된다 | `pom.xml` |
| 화면 | **React 19**(주소 `/app/**`, 2026-11-24 R-019 7단계부터 옮김. JSP·jQuery·SiteMesh는 2026-11-26 48에서 모두 지움): Vite 8, TypeScript 5.9, React Router 7, TanStack Query 5, Mantine 9. 버전은 정확한 값으로 고정 | `frontend/package.json`, `package-lock.json` |
| 마크다운 | flexmark 0.64.8(GFM 확장·각주) + OWASP Java HTML Sanitizer 20261107.1. 문서 형식 `GLIDER`/`MARKDOWN`(2026-11-25 R-016, 아래 "마크다운 위키") | `pom.xml`, `web/wiki/markdown` |
| Java 패키지 | `com.ltis.taswiki` (원본 `org.gliderwiki`에서 변경). 원본 이름이 붙은 클래스는 2026-11-26 53에서 `Metanet*`으로 바꿨다(사용자 요구, R-032). DB 이름 `glider`, 옛 위키 문법을 가리키는 값(`GLIDER`, `WE_GLIDER_BACKUP`, 변환기 `GliderToMarkdown`)은 원본 그대로(사용자 결정) | `src/main/java/com/ltis/taswiki` |
| 컨텍스트 경로 | `/`(ROOT). React 화면은 `/app/`, 업로드 파일은 `/resource/real`·`/resource/temp` 절대 경로를 쓴다 | `application.yml` |

> 2026-11-23 4단계(R-015)에서 Java 1.6·Spring 3.0.5·Tomcat 7에서 올렸다. 바뀐 프레임워크 기본값은 설정으로 기존 동작에 맞췄다(아래 "Spring 5 전환 메모"). 2026-11-24 5단계에서 외장 Tomcat에 펼친 WAR를 복사하던 구조를 Boot 실행형 WAR로 바꿨다(아래 "Spring Boot 구성").

## 런타임 구성 요소
```
[브라우저] ──HTTP──▶ [java -jar: 내장 Tomcat 9 + TAS Wiki 앱] ──JDBC(HikariCP)──▶ [MySQL]
                                   └── 데이터 폴더(TASWIKI_DATA_DIR: real/·temp/·방문 기록)
```
외부로 나가는 연결은 없다(gliderwiki.org 패치 서버 연동은 2026-11-23 R-042에서 제거).

| 구성 요소 | 필수 여부 | 설정 |
|---|---|---|
| MySQL 5.7 (커넥터 8) | 필수 | `application.yml`, 환경 변수 `DB_*` |
| 데이터 폴더 | 필수 (없으면 기동할 때 만듦) | `taswiki.data-dir`, 환경 변수 `TASWIKI_DATA_DIR`(기본 `./data`, Docker는 볼륨 `/data`) |
| ~~gliderwiki.org REST~~ | **제거됨** (2026-11-23, R-042. 관리자 패치·확장 기능·라이선스 화면, 업체 서버용 `/service/*`) | — |
| ~~Redis~~ | **제거됨** (2026-11-22) | — |
| ~~Gmail SMTP~~ | **제거됨** (2026-11-23, R-033) | — |

### MySQL 5.7+ 호환 규칙
2012년 개발 당시 기준은 MySQL 5.5였고, 로컬 환경은 5.7이다. 5.7에서 확인된 차이와 지켜야 할 규칙은 다음과 같다.
- **HashMap으로 결과를 받는 쿼리는 파생 테이블 컬럼에 별칭을 붙인다** (`a.we_space_name AS we_space_name`). 5.7+의 `derived_merge`가 켜져 있으면 별칭이 없을 때 결과 컬럼 이름이 테이블 정의의 대문자(`WE_SPACE_NAME`)가 되어, 소문자 키를 쓰는 JSP에서 값이 비어 보인다(`05-fix-space-list-title`). VO로 받는 쿼리는 MyBatis가 대소문자를 구분하지 않고 매핑하므로 영향이 없다.
- 테이블 이름은 DDL이 대문자, 매퍼가 소문자라 `lower_case_table_names=1`이 필요하다(`01_planning/06_iac/local-dev-environment.md`).

## 알림
- **알림 기능이 없다** (2026-11-22 제거). 실시간 팝업은 `01-remove-redis`에서, 알림 저장·배지·목록·수신 설정은 `03-remove-notification`에서 제거했다.
- 테이블 `WE_ALARM_INFO`, `WE_USER_ALARM`, `WE_META_INFO`와 컬럼 `WE_PROFILE.WE_NOTI_CHECKED`는 남아 있지만 쓰지 않는다. 스키마를 정리할 때 함께 제거할 대상이다.
- 다시 필요해지면 Spring을 업그레이드한 뒤 앱 안에서 새로 설계한다(외부 중계 서버는 두지 않음).

## 회원 가입과 로그인 (2026-11-23, R-033)
- **메일 기능이 없다.** 가입 인증 메일, 비밀번호 찾기, 관리자 메일 설정, Active Key 다운로드를 모두 제거했다(사내 내부망 전용). `javax.mail` 의존성도 없다.
- 가입(React `/app/join` → `POST /api/account/join`, 2026-11-26 41. 서버가 아이디 규칙·이름·닉네임 1~30자·아이디와 닉네임 중복(409)을 검사)하면 `WE_USER_AUTH_YN = 'N'`(승인 대기)으로 저장된다. 관리자가 회원 관리 화면의 회원 상세에서 "승인"을 누르면 `POST /admin/user/approve`가 `'Y'`로 바꾸고, 같은 트랜잭션에서 기본 그룹(1번)에 넣는다(보안 설정 `leastLevel(9)`과 컨트롤러의 등급 확인. 그룹 가입은 2026-11-23 R-038에서 추가).
- 승인 대기 계정이 로그인하면 `MetanetAuthenticationProvider`가 `DisabledException`으로 알리고, 첫 화면이 "관리자 승인을 기다리는 계정입니다"를 보여 준다.
- 비밀번호를 잊은 사용자는 관리자가 초기화한다(아래 "비밀번호와 계정"). 아이디 찾기(`POST /api/account/find-id`, 닉네임 + 비밀번호 → 가린 아이디 `{maskedId}`. 닉네임이 없을 때와 비밀번호가 틀릴 때 같은 404, 41)는 로그인 화면의 창에 남아 있다.
- 관리자 회원 상세는 승인 대기 회원도 보여 준다(`AdminMemberBIZ.user` → `AdminMemberDQM`). 승인된 회원만 읽던 옛 `CommonService.getUserInfo`는 없어졌다.
- 로그인 계정은 나중에 다른 프로젝트의 계정과 연동한다(R-035, 방식 미정).

## 비밀번호와 계정 (2026-11-24, R-018·R-034)
- **저장 방식**: Spring Security `DelegatingPasswordEncoder`(빈 `passwordEncoder`, 기본 BCrypt). 저장 값은 `{bcrypt}$2a$10$…`(68자, `WE_USER_PWD VARCHAR(100)`). 비밀번호를 만들고 비교하는 코드는 모두 **`PasswordService`**(`encode`·`matches`)를 쓴다. 저장 값이 비어 있으면(탈퇴 회원 등) 비교하지 않고 불일치. 전에는 회원별 키(`WE_USER_KEY`)로 `PBEWithMD5AndDES` 암호화해 복호화할 수 있었다. 기존 값은 Flyway `V2__bcrypt_passwords`가 변환했고 키 컬럼은 없다.
- **세션에는 비밀번호가 없다**: 세션 객체 `MemberSessionVo`에는 저장 값·키를 담지 않는다. 비교할 때는 `LoginBIZ.getLoginPassword(아이디)`(`LoginDQM.getLoginPassword`, 탈퇴하지 않은 회원)로 따로 읽는다.
- **자동 로그인(remember-me)**: `TokenBasedRememberMeServices`. 쿠키 서명 = 아이디·만료·**회원의 비밀번호 저장 값**·키. 키는 `rememberMeKey` 빈(환경 변수 `TASWIKI_REMEMBER_ME_KEY`, 32자 이상, 없으면 기동마다 무작위 + WARN → 재시작하면 자동 로그인이 풀림). 비밀번호를 바꾸면 기존 쿠키가 무효. 전에는 키 `gliderWikiUser` 하드코딩 + 모든 회원 같은 상수(`PASSWORD`)라 아이디만 알면 쿠키를 위조할 수 있었다.
- **아이디**: 형식을 강제하지 않고 허용 문자·길이만 검사한다(`PasswordService.USER_ID_PATTERN`: 영문 소문자·숫자·`.`·`_`·`-`·`@`, 4~50자. 2026-11-24 사용자 결정, 예상 형식 `meta_kcg_01`). 가입·중복 확인·초기 관리자는 **소문자로 저장**한다(엑셀 일괄 등록은 2026-11-26 45에서 지움)(로그인이 소문자로 조회). 프로필 이메일(`WE_USER_EMAIL`)은 아이디에 `@`가 있을 때만 채운다. 기존 이메일 아이디는 그대로 로그인한다.
- **관리자 비밀번호 초기화**: React 회원 관리 창(승인된 회원) "비밀번호 초기화" → 확인 → `POST /api/admin/users/{회원}/password-reset`(등급 9, 보안 설정과 컨트롤러 양쪽. 2026-11-26 45, 전에는 `POST /admin/user/resetPassword`). 12자 무작위 임시 비밀번호를 BCrypt로 저장하고 `WE_USER_PWD_RESET_YN='Y'`. 임시 비밀번호는 응답으로 한 번만 관리 창에 보이고 저장·로그하지 않는다. 로그는 대상·처리자 번호만(`AdminMemberBIZ`).
- **첫 로그인 때 변경 강제**: `WE_USER_PWD_RESET_YN='Y'`(세션 객체 `weUserPwdResetYn`)인 회원은 `PasswordChangeRequiredInterceptor`(MVC 인터셉터)가 막는다. 허용은 React 변경 화면 `GET /app/my/password`와 화면 파일 `/app/assets/**`, 그 화면이 부르는 `GET /api/me`·`POST /api/me/password`, 옛 주소 `GET /user/password`(이동), `/menu/**`(레이아웃 조각)뿐(2026-11-25 40). 그 밖의 GET 화면은 `/app/my/password`로 이동, `/api/**`는 403 `PASSWORD_CHANGE_REQUIRED`(React는 이것을 받으면 변경 화면으로), 그 밖의 요청은 403. 저장(`POST /api/me/password`: 현재 비밀번호 확인, 새 비밀번호 6자 이상·현재와 다름)하면 DB와 세션 객체의 플래그가 `N`이 된다. 엑셀 일괄 등록 회원도 초기 비밀번호 `1111`에 플래그 `Y`로 만든다.
- 비밀번호 규칙은 6자 이상(가입·프로필·변경 화면과 서버)만 있다. 다른 환경의 계정은 옮기지 않았다(사용자가 나중에 처리).

## 트랜잭션 (2026-11-23, R-040)
- 트랜잭션 관리자는 `DataSourceTransactionManager` 하나다. 업무 트랜잭션은 모두 선언 방식이고 경계는 `XxxSVCImpl`(클래스에 `@Transactional(rollbackFor = Throwable.class)`, 읽기만 하는 메서드는 `readOnly = true`)이다. BIZ에는 `@Transactional`을 달지 않고, BIZ가 다른 BIZ를 부르면 같은 트랜잭션이다(R-091 90). 앱 코드에 프로그램 방식(`tx.getTransaction()`)은 없다(90에서 가입·탈퇴·위키 관리자 삭제를 선언 방식으로 바꿈. 첫 기동 관리자 만들기 `InitialAdminCreator`는 `TransactionTemplate`). 실패를 삼키고 결과로 알리는 메서드는 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`로 롤백을 표시한다(`AdminWikiBIZ.entityDeleteWiki`).
- 이 관리자는 DB 연결을 **Tomcat 작업 스레드에 묶는다**. 프로그램 방식 트랜잭션을 커밋·롤백 없이 빠져나가면 연결이 스레드에 남고, 같은 스레드의 다음 요청들이 그 트랜잭션에 참여해 커밋되지 않는다(저장 유실, 행 잠금).
- 그래서 프로그램 방식을 다시 쓸 일이 생기면 본문을 `try { ... } finally { TransactionUtil.rollbackIfActive(tx, status); }`로 감싼다. 안에서 롤백할 때도 `rollbackIfActive`를 쓴다(이미 끝난 트랜잭션을 다시 롤백하면 `IllegalTransactionStateException`).
- 안전망: `TransactionLeakGuardFilter`(맨 앞 필터, `TasWikiWebConfig`)가 요청이 끝날 때 스레드에 남은 트랜잭션 자원을 롤백·반환·분리하고 ERROR 로그(`트랜잭션 누수: ...`)를 남긴다. 이 로그가 보이면 그 요청 경로의 서비스를 고친다.
- 선언 방식의 기본 설정은 `RuntimeException`·`Error`에서만 롤백하므로 SVCImpl은 `rollbackFor = Throwable.class`로 검사 예외에서도 롤백한다.

## 접근 제어 (2026-11-23, R-036)
- 보안 설정(`applicationContext-web-security.xml`)은 **기본 거부**다. 맨 끝 `/**`가 로그인 필요이고, 비로그인으로 열어 두는 경로만 위에 적는다. 먼저 맞는 규칙이 적용되므로 좁은 규칙(쓰기 화면)을 넓은 허용 규칙(보기)보다 위에 둔다.
- 비로그인 허용(R-041, 2026-11-23. 2026-11-24 Docker 헬스 체크 `GET /actuator/health` 추가, R-015 5단계. 2026-11-26 41에서 React 로그인·가입으로): 로그인·가입 React 화면 `GET /app/login`·`GET /app/join`과 **React 화면 파일 전체 `GET /app/assets/**`**(사용자 결정: 화면 파일에는 데이터·비밀 값이 없고 API는 로그인이 필요하다), 이동만 하는 `/`·`/index`(→ `/app/login`, 로그인했으면 `/app/dashboard`)·`GET /join`(→ `/app/join`), 로그인 전 계정 API `GET /api/account/home`(로그인 화면 통계: 방문·위키 수·태그 수. 개발 설정 `taswiki.dev-login-accounts`가 있을 때만 시험 계정·비밀번호 목록 `devAccounts`도 내려 준다, R-076. 개발 compose만 지정하고 운영 `prod` 프로필은 강제로 끈다)·`POST /api/account/join`·`POST /api/account/find-id`. 보안 필터 밖(`security="none"`) 경로는 없다(48에서 옛 화면 정적 파일 `/resource/glider/**`·`/resource/libs/**`를 지움). 다른 `/app/**` 화면은 로그인 필요. 옛 주소 이동과 업로드 파일(`/resource/real`, `/resource/temp`)은 로그인 필요. `/admin/**`·`/api/admin/**`는 등급 9(`/resource/data/**` 규칙은 48에서 예시 파일과 함께 지움)(`/sysinfo`·`/list` 규칙은 주소와 함께 2026-11-25 34에서 지움).
- 로그인 화면은 React(`/app/login`, 41)이고 배치는 옛 JSP 첫 화면과 같다(50, R-052: 파란 헤더, 회색 상자의 안내·LOGIN 그림·로그인 폼, "로그인이 안되나요?"(아이디 찾기)·"계정이 없으신가요?"(가입), 베스트·최신 Wiki 자리와 옛 아이콘 통계. 옛 그림은 `frontend/src/assets/legacy`). 로그인 처리는 서버 폼 처리 그대로다: 화면이 만든 폼을 `POST /user/login`(필드 `j_username`·`j_password`·`_spring_security_remember_me`, CSRF는 `_csrf` 필드)으로 보내 화면을 옮긴다. 실패하면 `UserAuthenticationFailureHandler`가 `/app/login?error=bad`(승인 대기면 `error=disabled`)로 보낸다. 폼의 `spring-security-fail-redirect`는 이 앱 안의 경로(`/`로 시작, `//`·역슬래시 없음)일 때만 따른다(전에는 바깥 주소로 보낼 수 있었다). 관리자도 이 화면으로 로그인한다(42에서 관리자 로그인 화면을 합침). 성공·로그아웃 뒤 이동 주소 파라미터(`spring-security-redirect`)는 읽지 않는다(42). 로그인한 사람이 `/app/login`·`/app/join`을 열면 대시보드로. 아이디 저장은 브라우저 저장소. 로그인 후에는 로그인 전에 보려던 주소(저장된 요청)로 돌아가고, 없으면 `/dashboard`로 간다(성공 처리기의 `defaultTargetUrl`). (42부터 이동 주소 파라미터는 읽지 않는다.)
- **IP 차단(접근 제어, 2026-11-26 46)**: `IPRestrictFilter`(보안 체인, `FILTER_SECURITY_INTERCEPTOR` 앞)가 로그인한 회원의 요청을 막는다. 판정 주소는 **`request.getRemoteAddr()`만** 쓴다(전에는 `X-Forwarded-For` 헤더를 그대로 믿어 헤더를 바꿔 보내면 피할 수 있었다). 프록시 뒤에서 운영하면 `TASWIKI_FORWARD_HEADERS=native`(`server.forward-headers-strategy`)로 켜서 Tomcat이 믿을 프록시(`server.tomcat.remoteip.internal-proxies`, 기본 사설·루프백 대역)에서 온 헤더만 접속 주소에 반영하게 한다. 차단 목록(`WE_ACCESS`, 사용 중만)은 `RestrictIpService`가 메모리에 두고 바뀌면 커밋 뒤 다시 읽는다. IP는 표준 문자열로 저장·비교한다(IPv6 전체 형식, V10에서 칸 45자).
- **새 경로를 만들면 기본으로 로그인이 필요하다.** 비로그인으로 열어야 하면 보안 설정에 명시하고 이유를 주석으로 적는다.
- 원본의 개발·시험용 주소는 지웠다(2026-11-25 R-049, 34): `/sysinfo`(관리자에게 JVM·OS·실행 계정·경로를 보여 줌), `/list`(관리자용 개발 링크 모음), `/syntax`, `/upload`(로그인한 누구나 파일 저장), `/calendar`, `/wiki/list/{공간}`. 원본 홍보 자료(하단·비로그인 헤더의 소개·라이선스·기술지원 팝업과 외부 링크, 첫 화면 About, 시스템 홍보 메뉴 V6, 저작권 줄)도 화면에서 지웠다.
- 거부: 비로그인은 로그인 화면(`/api/**`는 401 JSON), 로그인했지만 권한이 없으면 403. 화면 요청은 요청 방식과 상관없이 `sendError(403)` → 오류 화면(`/error`, 48), `/api/**`는 403 JSON.

## Spring Boot 구성 (2026-11-24, R-015 5단계 몫·R-030)
- **설정 XML은 그대로다.** `TasWikiApplication`이 `classpath:spring/` 아래 루트(global-settings → jdbc·트랜잭션·MyBatis)·서블릿(MVC)·보안 XML을 `@ImportResource`로 가져와 컨텍스트 하나로 합친다. Java 설정으로 옮기는 것은 React 전환 때 컨트롤러와 함께 한다. 새 빈은 지금처럼 XML 또는 `@Service`·`@Controller` 스캔으로 만든다.
- **끈 자동 설정**: Security·UserDetailsService·ManagementWebSecurity(XML이 보안 정의), WebMvc(XML이 핸들러 매핑·어댑터 선언), Multipart(XML의 `CommonsMultipartResolver`), ErrorMvc(자체 오류 화면 `ErrorPageController`, 48. 전에는 JSP), Transaction(XML 트랜잭션 빈과 이름 충돌), Gson(앱의 gson 2.1). DataSource는 Boot 것(HikariCP)을 쓴다.
- **필터·리스너**(`TasWikiWebConfig`, 옛 `web.xml`): 트랜잭션 안전망(맨 앞) → 인코딩(Boot, `force`) → `_method`(`OrderedHiddenHttpMethodFilter`) → 보안 체인(Boot `DelegatingFilterProxy`, -100, REQUEST만). SiteMesh 필터는 48에서 지웠다. `RequestContextListener`. **`Filter` 빈은 Boot가 서블릿 필터로 자동 등록한다** → 보안 필터 빈과 `ipFilter`는 `BeanFactoryPostProcessor`로 자동 등록을 끈다(켜져 있으면 보안 체인 밖에서 한 번 더 돌아 보안 필터 밖으로 연 정적 파일이 500이었다). 새 `Filter` 빈을 만들 때 이 점을 확인한다.
- **오류 화면**(2026-11-26 48, 전에는 JSP `WEB-INF/views/error/*.jsp`): `ErrorPageRegistrar`가 모든 오류 상태를 `/error`(`ErrorPageController`, 모든 요청 방식)로 보낸다. 원래 주소(`javax.servlet.error.request_uri`)가 `/api/**`이면 JSON 오류(`{"error":{code,message}}`, 처리기가 없는 API 주소의 404 등), 그 밖은 서버가 만든 HTML 한 장(상태·제목·안내 문구·"처음으로" 링크, 외부 자원 없음). 오류 디스패치에는 보안 체인이 없다(REQUEST만). 비밀번호 강제 변경 인터셉터는 `/error`를 막지 않는다. 뷰 리졸버(JSP·`json_`·`ajax_`)와 기본 서블릿(`mvc:default-servlet-handler`)은 없다. 없는 주소는 DispatcherServlet이 404로 오류 화면에 넘긴다.
- **화면 예외 처리**(R-044, 2026-11-24): `/api/**`가 아닌 요청의 예외는 `MetanetHandlerExceptionResolver`가 처리한다.
  - 상태: `MetanetException`(하위 포함)은 자기 값(기본 400, 권한 403, 대상 없음 404), 감싼 예외는 요청 오류(타입 변환·필수 파라미터·바인딩·`IllegalArgumentException`) 400, 지원하지 않는 방식 405, 그 밖은 500.
  - 화면 요청은 요청 방식과 상관없이 요청 속성 `message`에 안내 문구를 넣고 `sendError(상태)` → 오류 화면(`/error`, 48). 전에는 GET이면 레이아웃 안의 JSP, 그 밖은 레이아웃 없는 JSP였다.
  - 화면에는 메시지 코드의 안내 문구만 이스케이프해서 보인다. 예외 메시지·원인·스택은 앱 로그에만 남는다.
- **날짜 타입**: 커넥터 8은 DATETIME을 `LocalDateTime`으로 돌려준다. 옛 JSP의 `fmt:formatDate`가 HashMap 결과의 날짜를 처리하지 못해(500) 넣은 `LegacyDateTimeTypeHandler`(`mybatis-config.xml`)가 `Timestamp`로 바꾼다. VO의 `Date` 필드는 그대로 동작한다.
- **웹앱 폴더 경로**: 실행형 WAR에서는 `ServletContext.getRealPath`가 null이다. 파일 경로는 `TasWikiPaths`(데이터 폴더)로, 앱에 묶인 파일(React 시작 파일 `app/index.html`)은 클래스패스에서 읽는다(49). 기본 서블릿(`register-default-servlet`)은 끄고, WAR 루트에 내려 줄 파일이 없다. 새 코드에서 `getRealPath`를 쓰지 않는다.

## Spring 5 전환 메모 (2026-11-23, R-015 4단계 몫)
바뀐 기본값을 설정으로 Spring 3.0 때 동작에 맞췄다. 새 코드를 쓸 때 알아야 할 것:
- **MVC**: `<mvc:annotation-driven>`을 쓰지 않고 `RequestMappingHandlerMapping`·`RequestMappingHandlerAdapter`를 직접 선언한다(`applicationContext-servlet.xml`). 예외 처리기는 자체 `MetanetHandlerExceptionResolver` 하나다. `@LoginUser`는 `HandlerMethodArgumentResolver`. 접미사 패턴(`/x` = `/x.*`)은 켜 둔다.
- **DAO**: `AutowiredSqlSessionDaoSupport`를 상속한다(mybatis-spring 2는 `SqlSessionFactory`를 스스로 주입하지 않는다). `selectList`는 제네릭이라 `(List<X>)` 형변환이 필요 없다.
- **MyBatis 3.5 동적 SQL**: `Date` 값을 `''`와 비교하면 예외다. 날짜는 `!= null`만 확인한다.
- **Security 5.7**: 폼 파라미터는 `j_username`·`j_password`·`_spring_security_remember_me`(3.0 이름을 설정으로 유지), `spring-security-redirect`는 성공·로그아웃 처리기의 `targetUrlParameter`. 보안 헤더 기본값(`X-Frame-Options: SAMEORIGIN`, `X-Content-Type-Options: nosniff`, 보호된 응답의 `Cache-Control: no-store`). `leastLevel(n)`은 `MetanetWebSecurityExpressionHandler`(`<expression-handler>`, JSP `sec:authorize`도 사용). CSRF는 아래 "CSRF" 절(R-026에서 켬).
- **방화벽(`StrictHttpFirewall`)**: 주소에 `//`, `;`, `%2F`, `..` 등이 있으면 요청을 거부한다(500 화면). 화면에서 주소를 이어 붙일 때 `/`가 겹치지 않게 한다(경로 값 `thumbPath` 등은 `/`로 시작한다. 2026-11-23 프로필 사진 미리보기가 `//`로 깨진 것을 R-026 검증 중 고침).
- **`_method` 파라미터**: Spring 5의 `HiddenHttpMethodFilter`는 PUT·DELETE·PATCH만 바꾼다(3.0은 GET도 바꿨다). POST 폼에 `_method=get`을 넣지 않는다(옛 화면의 `$.form.get`은 48에서 `wiki.js`와 함께 지움).
- **세션**: 쿠키로만 추적한다(`application.yml` `server.servlet.session.tracking-modes`, 4단계에는 `web.xml`). 주소에 `;jsessionid=`가 붙지 않고, 붙은 주소는 `StrictHttpFirewall`이 거부한다.

## 출력 이스케이프 (2026-11-23, R-025 3단계 몫)
- 저장할 때는 이스케이프하지 않는다(DB에는 원문). **출력할 때 위치에 맞게 이스케이프한다.**
- 화면(React)은 값을 JSX로 넣는다(React가 이스케이프). HTML 문자열을 넣는 곳은 서버가 새니타이즈한 마크다운 HTML의 `MarkdownView`뿐이다(아래 "프런트엔드", "마크다운 위키"). 예외는 코드 강조(`markdown/highlight.ts`, 2026-12-09 R-070)로, 코드 글자(`textContent`)를 highlight.js가 이스케이프해 만든 강조 HTML만 그 코드 요소에 넣는다.
- 서버가 HTML을 직접 만드는 곳은 오류 화면(`ErrorPageController`, `HtmlUtils.htmlEscape`)과 HTML 저장 파일뿐이다. JSP 규칙(`fn:escapeXml`·`gf:js`)과 `GliderWiki.Utils.escapeHtml`은 2026-11-26 48에서 JSP·`wiki.js`와 함께 없어졌다.

## 공간 권한 (2026-11-23, R-043)
- 공간의 조회·수정 권한은 각각 `ALLGROUP`(로그인한 모두) / `GROUP`(지정 그룹) / `USER`(지정 회원)이고, 개설자는 `we_admin_idx`다. **서버가 판정한다**: `SpacePermissionService`(`web/space/service`). 화면은 API 응답의 권한 칸으로 버튼을 고를 뿐이다(옛 JS의 확인 주소 `/api/authority/wiki`·`/space/checkSearchSpaceInfo`는 48에서 지움).
  - 관리: 등급 9, 개설자 / 수정: 관리 + 수정 `ALLGROUP` + 수정 권한 행 / 조회: 수정 + 조회 `ALLGROUP` + 조회 권한 행. 권한 행: `GROUP`이면 그룹 행과 **회원 행**(가입 승인·초대 수락·설정에서 지정한 그룹 밖 회원, 2026-11-25 36 사용자 결정), `USER`이면 회원 행. **그룹 행은 사용 중인 그룹(`WE_GROUP_INFO.WE_USE_YN='Y'`)의 사용 중인 그룹 회원(`WE_GROUP_USER.WE_USE_YN='Y'`)만 인정한다**(2026-12-09 R-068, 67. 그룹 삭제·회원 빼기는 행을 사용 안 함으로 바꾸므로, 전에는 지운 그룹·뺀 회원도 권한을 계속 받았다). 판정(`checkGroupIntoMe`)·목록 조각(`viewableSpace`, `SpaceView.granted`)·구성원 표시·설정의 고른 그룹이 모두 같은 기준이다
  - 조회 권한: 보기, 내보내기, 첨부 내려받기, 즐겨찾기, 공감·신고, 위키 댓글·게시판 글·댓글 쓰기. 수정 권한: 위키 작성·수정·삭제, 첨부 삭제, 리비전 되돌리기. 관리: 공간 설정, 가입 관리, 초대, 권한 목록. 글·댓글 수정·삭제는 작성자·개설자·등급 9, 템플릿 삭제는 작성자·등급 9.
  - 위키 삭제·이동(공간 수정 권한이 먼저 필요): 삭제는 처음 쓴 사람 또는 등급 3·8·9(2026-11-26 R-051, 43). 이동은 처음 쓴 사람, 등급 9, 또는 원래 공간이 자기가 관리하는 그룹의 공간인 등급 3·8이고 옮길 공간에도 수정 권한이 필요하다(2026-12-08 R-066 65, 2026-12-09 R-067 66. 자세한 기준은 "마크다운 위키"의 "이동")
- **회원 등급**(`WE_GRADE`, 관리자 회원 화면에서 1·3·8·9만 고를 수 있다. 보안 역할은 `MetanetUserDetailService`): 등급과 공간 권한은 따로 판정한다. 등급 9만 모든 공간의 관리 권한을 자동으로 받는다.
  - 1 일반사용자(`ROLE_USER`): 가입 승인 뒤 기본 등급. 공간 권한 안에서 쓰고, 자기 위키는 지우고 옮긴다.
  - 3 그룹관리자(`ROLE_SPACE_ADMIN`): 공간 만들기, 그룹 관리자 후보(`WE_GROUP_OWNER`), 수정 권한이 있는 공간에서 남의 위키 삭제, 관리하는 그룹 공간의 남의 위키 이동.
  - 8 사이트운영자(`ROLE_MANAGER`): 지금은 3과 같다(코드가 3·8을 함께 또는 "3 이상"으로 검사한다).
  - 9 시스템어드민(`ROLE_SUPER_ADMIN`): 위 모두 + 관리자 화면 `/app/admin/**`·`/api/admin/**`, 모든 공간 관리, 남의 글·댓글·템플릿 수정·삭제, 남의 위키 이동. 처음 관리자(`InitialAdminCreator`)가 이 등급이다.
- **대상의 공간은 서버가 찾는다**(`spaceOfWiki`, `spaceOfBoard`, `wikiOfFile`). 폼이나 경로의 `spaceIdx`를 믿지 않는다. 게시판 경로의 공간과 글의 공간이 다르면 404. 위키 수정은 위키의 실제 공간으로 덮어쓴다.
- 거부는 `SpaceAccessDeniedException`(403). 화면 요청은 403 오류 화면(`/error`), `/api/**`는 403 `FORBIDDEN`. 없는 대상은 `ResourceNotFoundException`(404).
- **여러 공간을 가로지르는 목록**은 SQL 조각 `CommonSQL.viewableSpace`로 거른다(`<include refid="CommonSQL.viewableSpace"><property name="spaceCol" value="b.we_space_idx"/></include>`, 매퍼 인자 `viewerIdx` = 로그인 회원 번호). 적용: 대시보드·최근 업데이트·즐겨찾기·공감 목록, 검색. 태그 결과는 컨트롤러에서 거른다.
- 자체 ORM(`entityService.getRowEntity`)은 값이 있는 필드로만 조건을 만든다. 번호가 `null`이면 아무 행이나 돌아올 수 있으니 조회 전에 확인한다.

## CSRF (2026-11-23, R-026)
- GET·HEAD·OPTIONS·TRACE 외의 **모든 요청에 토큰이 필요하다**. 예외 경로는 없다(로그인·가입·아이디 찾기도). 없거나 틀리면 403(`/api/**`는 `CSRF_INVALID` JSON, 그 밖은 403 오류 화면).
- 토큰은 쿠키 `XSRF-TOKEN`(`CookieCsrfTokenRepository`, JS가 읽도록 HttpOnly 끔)에 있다. 헤더 `X-XSRF-TOKEN` 또는 파라미터 `_csrf`로 보낸다. 로그인하면 토큰이 바뀐다. 화면(React, `frontend/src/api/client.ts`)은 요청을 보낼 때마다 쿠키를 읽어 헤더에 넣으므로 다른 탭에서 다시 로그인해도 열려 있던 화면이 동작한다. 로그인 폼(`POST /user/login`)은 `_csrf` 필드로 보낸다.
- 48 전에는 옛 화면의 `wiki.js`가 jQuery AJAX 헤더와 폼 `_csrf` 필드를 붙였다(지움).
- **업로드(multipart)는 `fetch`(XHR)로 헤더에 토큰을 넣어 보낸다**. CSRF 필터가 multipart 본문의 `_csrf`를 읽지 못해서 네이티브로 제출하는 multipart 폼은 403이 된다. 주소에 토큰을 붙이지 않는다(로그·Referer로 샌다).
- **상태를 바꾸는 요청은 GET으로 만들지 않는다**(CSRF 필터는 GET을 검사하지 않는다). R-026에서 그룹 회원 추가·인맥 추가·첨부 삭제·템플릿 삭제·리비전 되돌리기를 POST로 바꿨다. 화면 주소에 POST 매핑만 있으면 GET은 실행되지 않고 405 오류 화면이다(같은 접두사의 `/{번호}` 매핑과 겹치면 타입 오류 400).
- **로그아웃은 POST `/logout`만** 처리된다. 화면은 React 헤더의 로그아웃(`client.ts`의 `logout`, 48 전에는 옛 화면의 `GliderWiki.logout`). 로그아웃은 세션과 remember-me 쿠키를 함께 지운다.
- JS 없이 부르는 클라이언트(curl 등)는 먼저 GET으로 쿠키를 받고 그 값을 헤더로 보낸다(`04_verify/10_test/README.md`의 `pc`).

## 프런트엔드 (React, 2026-11-24 R-019 7단계)
- **별도 서버 없이 Spring Boot 앱에 묶는다**(사용자 결정). 같은 주소·포트라 CORS 설정이 없고, 세션 쿠키·CSRF 쿠키 토큰·보안 규칙(기본 거부)을 그대로 쓴다. 컨테이너는 앱 하나다.
- 주소: React 화면은 `/app/**`(React Router `basename="/app"`). `/app/assets/**`(해시 이름의 JS·CSS)는 `TasWikiWebConfig`의 리소스 핸들러(`classpath:/app/assets/`, 1년 캐시. 실행 어댑터 `HttpRequestHandlerAdapter`는 `applicationContext-servlet.xml`에 명시, 49), 그 밖의 `GET /app`·`/app/**`는 `FrontendController`가 클래스패스 `app/index.html`을 돌려준다(`Cache-Control: no-cache`, 빌드 결과가 없으면 404와 WARN).
- 보안: 비로그인에게 여는 것은 `/app/login`·`/app/join`과 화면 파일 `/app/assets/**`뿐이다(2026-11-26 41, 사용자 결정). 관리자 화면 `/app/admin`·`/app/admin/**`는 등급 9(2026-11-26 42, 그 밖의 회원은 403 오류 화면). 그 밖의 `/app/**`는 맨 끝 `/**` 규칙(로그인 필요)이라 비로그인은 로그인 화면으로 가고, 로그인 뒤 저장된 요청으로 원래 화면에 돌아온다. 관리자가 비밀번호를 초기화한 회원은 `PasswordChangeRequiredInterceptor`가 `/app` 화면을 `/app/my/password`로, `/api/**`를 403 `PASSWORD_CHANGE_REQUIRED`로 막는다.
- 옮긴 화면의 옛 주소는 남기고 `/app/...`로 이동시킨다(메뉴 `we_menu`·북마크·문서 안 링크가 옛 주소를 쓴다). 2026-11-26 48부터 JSP 화면은 없다.

| React 화면 | 옛 주소(이동) | 데이터 |
|---|---|---|
| `/app/dashboard` 대시보드(39, `/app` 첫 화면. 최근 위키·최근 공간·전체 위키와 수·최근 공지사항·최근 업데이트·랭킹 3종·키워드, 목록은 5건씩 더 보기) | `/dashboard`(로그인 성공 기본 주소·헤더 로고·메뉴 "둘러보기") | `GET /api/dashboard`, `GET /api/dashboard/{section}?page=`, `GET /api/tags`, 즐겨찾기·인맥 추가 API |
| `/app/my/profile` 프로필(이름·닉네임·사이트·사진, 탈퇴), `/app/my/password` 비밀번호, `/app/my/spaces` 공간 가입 신청·받은 초대, `/app/my/friends` 내 인맥(40), `/app/my/groups` 내 그룹(82, 그룹 관리자가 자기 그룹 회원을 넣고 뺌, 메뉴는 등급 3 이상) | `/user/profile`, `/user/password`, `/user/myspace`, `/user/connection`(활동 내역 `/user/action`은 `/app/my/wikis`로) | `GET·PUT /api/me/profile`, `POST·DELETE /api/me/photo`, `POST /api/me/password`, `POST /api/me/away`, `GET /api/me/space-joins`·`PUT /api/space-joins/{번호}`, `GET /api/me/friends`·`POST /api/friends`·`DELETE /api/friends/{회원}` |
| `/app/favorites` 내 즐겨찾기 | `/user/favorite` | `GET /api/me/favorites`, `DELETE /api/favorites/{SPACE\|WIKI}/{idx}` |
| `/app/wikis/:idx` 위키 보기(마크다운 문서, 2026-11-25 R-016. 옛 형식 문서는 변환 안내·원문, 2026-11-26 47) | `/wiki/{idx}`·`/wiki/pdf/{idx}`·`/wiki/fullscreen/{idx}`(47부터 모든 문서) | `GET /api/wikis/{idx}`, `POST …/views`·`…/favorite`·`…/agree`·`…/report`, `DELETE /api/wikis/{idx}`, 댓글 `…/comments`, 첨부 `…/files`, `POST /api/friends` |
| `/app/wikis/:idx/edit` 위키 수정 | `/wiki/edit/{idx}`(마크다운 문서만) | `GET /api/wikis/{idx}`, `PUT /api/wikis/{idx}`, `POST /api/markdown/render`, `POST /api/uploads`, 템플릿 `/api/markdown/templates` |
| `/app/spaces/:spaceIdx/wikis/new` 위키 작성(`?parent=`이면 하위 글, 32) | `/wiki/new/{spaceIdx}`, `/wiki/new/{spaceIdx}/{parentIdx}`(새 문서는 모두 마크다운) | `POST /api/spaces/{idx}/wikis`, `POST /api/markdown/render`, `POST /api/uploads`, 템플릿 |
| `/app/wikis/:idx/revisions` 리비전 기록(32) | `/wiki/engine/{idx}`·`/wiki/diff/…`(47부터 모든 문서) | `GET /api/wikis/{idx}/revisions`·`…/revisions/{rev}`, `POST …/revisions/{rev}/restore` |
| `/app/my/wikis` 내 위키 목록(34) | `/wiki/mywiki` | `GET /api/me/wikis` |
| `/app/search?q=` 위키 검색(34, 제목+본문) | `/search?qry=`(JSP 헤더 검색창) | `GET /api/search/wikis?q=` |
| `/app/tags`, `/app/tags?tag=` 키워드(34) | `/space/tag`, `/space/tag/{태그}`(대시보드 태그 구름) | `GET /api/tags`, `GET /api/tags/wikis?tag=` |
| `/app/templates`, `/app/templates/:idx`, `/app/templates/new`, `/app/templates/:idx/edit` 템플릿(34, 마크다운. 수정 81) | `/template/list`, `/template/view/{idx}`, `/template` | `/api/markdown/templates`, 수정은 `PUT /api/markdown/templates/{idx}`(작성자·관리자), 보기 본문은 `POST /api/markdown/render` |
| `/app/spaces`(`?scope=joined\|owned`) 공간 목록(35) | `/space`, `/space/entryList`, `/space/openList` | `GET /api/spaces?scope=`, `POST /api/spaces/{idx}/favorite`, `DELETE /api/favorites/SPACE/{idx}` |
| `/app/spaces/:spaceIdx` 공간 메인(35, 위키 트리 맨 위 문서를 고른 개수 단위로 56·57, 하위 문서는 처음에 접고 단추로 한 단계씩 펼침 80, 볼 권한이 없으면 가입 신청) | `/space/main/{idx}` | `GET /api/spaces/{idx}`, `GET /api/spaces/{idx}/wiki-tree?page=&size=`, `POST /api/spaces/{idx}/join-requests` |
| `/app/spaces/:spaceIdx/info` 공간 정보(35) | `/space/{idx}` | `GET /api/spaces/{idx}` |
| `/app/spaces/new` 공간 만들기(36, 등급 3 이상) | `/space/form` | `POST /api/spaces`, `GET /api/space-members/groups`·`users?q=` |
| `/app/spaces/:spaceIdx/settings` 공간 설정(36, 권한 3종·로고) | `/space/{idx}/form` | `GET /api/spaces/{idx}/settings`, `PUT /api/spaces/{idx}`, `POST`·`DELETE /api/spaces/{idx}/logo` |
| `/app/spaces/:spaceIdx/members` 가입 관리(36, 승인·거절·초대) | `/space/joinManage/{idx}` | `GET /api/spaces/{idx}/joins`, `PUT …/joins/{joinIdx}`, `POST …/invites` |
| `/app/spaces/:spaceIdx/board`(`?page=`) 게시판 목록, `…/board/new` 쓰기, `…/board/:postIdx` 보기(댓글), `…/board/:postIdx/edit` 수정(38, 본문은 일반 글자) | `/space/{idx}/board`, `/space/{idx}/board/form`, `/space/{idx}/board/{글}`, `/space/{idx}/board/{글}/form` | `GET·POST /api/spaces/{idx}/posts`, `GET·PUT·DELETE …/posts/{글}`, `POST …/posts/{글}/views`, `GET·POST …/posts/{글}/comments`, `PUT·DELETE …/comments/{댓글}` |
| `/app/admin` 관리자 첫 화면(수·방문·최근 30일 공간·위키), `/app/admin/spaces` 공간(찾기·수정·관리자 바꾸기·삭제), `/app/admin/wikis` 위키(찾기·상태·관리자 삭제), `/app/admin/keywords` 키워드, `/app/admin/posts` 게시판(42, 등급 9. 접근 제어는 아직 JSP) | `/admin/index`, `/admin/space`, `/admin/wiki`, `/admin/keyword`, `/admin/board`(관리자 로그인 `/admin/wikiadminlogin`은 `/app/login`으로) | `/api/admin/overview`·`spaces`·`wikis`·`keywords`·`posts`(전용 VO, `AdminContentApiController` → `AdminContentSVC` → `AdminContentBIZ` → `AdminContentDQM`) |
| `/app/admin/users` 회원(찾기·등급·전문사용자·포인트·승인·비밀번호 초기화), `/app/admin/groups` 그룹(만들기·고치기·지우기, 그룹 회원 넣기·빼기)(45, 등급 9. 엑셀 일괄 등록은 지움, 사용자 결정) | `/admin/user`, `/admin/group` | `/api/admin/users`·`groups`(전용 VO, `AdminUserApiController` → `AdminMemberSVC` → `AdminMemberBIZ` → `AdminMemberDQM`) |
| `/app/login` 로그인(아이디 저장·자동 로그인·실패 안내·아이디 찾기 창·통계), `/app/join` 가입(41, 비로그인. 공통 레이아웃 없음) | `/`, `/index`, `/join` | `POST /user/login`(서버 폼 처리. 실패 안내는 LOGIN 그림 아래 늘 있는 두 줄 자리 `.tw-login-msg`에 보여 아래 요소가 밀리지 않는다, 2026-11-27 60), `GET /api/account/home`, `POST /api/account/join`, `POST /api/account/find-id` |
| 공통 레이아웃(헤더. 원본 홍보 링크·저작권 줄 없음, R-049). **옛 JSP 화면처럼 파란 2단 헤더**(2026-11-26 50, R-052 사용자 결정): 윗줄은 로고(→ 대시보드)·주 메뉴(`|` 구분, 마우스를 올리거나 누르면 말풍선 펼침)·검색창과 "검색" 버튼, 아랫줄(오른쪽 정렬)은 내 닉네임·관리자(관리자만)·로그아웃만. 색·크기는 옛 CSS 값(`frontend/src/layout/legacy.css`), 본문은 Mantine 카드 그대로이고 폭만 980px. 주 메뉴는 메뉴 데이터(`WE_MENU`의 맨 위 M과 하위 C, 사용 중·등급 이하)로 그리고 하위가 있으면 펼침 메뉴(2026-11-26 46, 사용자 결정). 기본 메뉴는 옛 이름·순서(V11: 공간생성하기·공간정보·위키관리·내 정보, 주소는 React 화면). `/app/…` 주소는 화면 안 이동, 그 밖의 사이트 안 주소는 일반 링크, 안전하지 않은 주소는 링크로 그리지 않는다(서버·화면 모두) | — | `GET /api/me`, `GET /api/menus`, `POST /logout` |
| `/app/admin/menus` 헤더 메뉴(맨 위·하위 만들기·고치기·숨기기·지우기), `/app/admin/access` 접근 제어(IP 막기·풀기, 내 접속 주소 안내)(46, 등급 9. 관리자 JSP 화면은 모두 없어짐) | `/admin/menu`, `/admin/filter` | `/api/admin/menus`·`access`(전용 VO, `AdminSystemApiController` → `MenuManageSVC`·`AccessControlSVC` → 각 BIZ → `AdminSystemDQM`) |

- 서버 호출은 `frontend/src/api/client.ts`(`api.get/post/put/del`)로만 한다: 같은 출처 쿠키, GET 외에는 쿠키 `XSRF-TOKEN` → 헤더 `X-XSRF-TOKEN`, 응답 `{data}`·`{error}` → `ApiError`(상태·코드·문장), 401이면 화면을 다시 열어 서버가 로그인 화면으로 보내게 한다(Vite 개발 서버에서는 `/`), `PASSWORD_CHANGE_REQUIRED`면 `/app/my/password`.
- 서버 데이터는 TanStack Query(조회 키는 `src/api/*.ts`, 4xx는 다시 시도하지 않음), 화면 부품은 Mantine(`AppShell`·`Modal`·알림). 전역 상태 라이브러리는 없다.
- XSS: React는 문자열을 이스케이프해 출력한다. `dangerouslySetInnerHTML`은 **`frontend/src/markdown/MarkdownView.tsx` 한 곳에서 서버가 새니타이즈한 `html`에만** 쓴다(2026-11-25 R-016, R-025). 응답의 원문(`markdown`)·제목·댓글은 글자로 출력한다. Mermaid SVG는 mermaid가 `strict` 모드에서 거른 결과를 그 블록 자리에만 넣는다(`markdown/mermaid.ts`).
- 여러 공간을 가로지르는 목록(내 위키·검색·키워드, 34)은 `WikiListApiController` → `WikiListSVC` → `WikiListBIZ` → `WikiListDQM`이고 쿼리마다 `CommonSQL.viewableSpace`를 넣는다(R-043). 옛 내 위키 쿼리(`MemberManage.getMyWikiLogAction`, 지금은 `/user/action`만 씀)와 옛 태그 구름(`CommonManage.getTagList`, 지금은 대시보드만 씀)은 공간 권한을 보지 않는다(9-3에서 정리). 키워드는 지금 리비전의 태그만 센다(R-045). 목록의 위키 링크는 화면 안 보기(`/app/wikis/{idx}`)로 걸고, 옛 형식 문서는 보기 화면이 JSP로 보낸다.
- 공간 보기(35)는 `SpaceApiController` → `SpaceViewSVC` → `SpaceViewBIZ` → `SpaceViewDQM`. 목록은 `viewableSpace`로 거르고, 공간 하나는 `requireView`로 검사한 뒤 읽는다. 가입 신청만 볼 권한 없이 받는다(볼 수 없는 공간 메인의 403 안내에서 신청, 응답에 공간 내용 없음). 위키 트리는 옛 게시판 답글 방식 저장(`we_wiki_parent_idx` = 글타래 번호, `we_wiki_order_idx` = 글타래 안 순서, `we_wiki_depth_idx` = 깊이)을 `WikiTree`가 묶고 맨 위 문서 10개 단위로 나눈다. 공간 설정·가입 관리·초대는 React(36), 게시판은 37까지 JSP(React 메인의 버튼이 JSP 화면을 연다). 옛 메인의 최근 업데이트·최근 업로드 상자는 옮기지 않았다(2026-11-25 사용자 결정).
- 공간 관리(36)는 `SpaceSettingsApiController` → `SpaceSettingsSVC` → `SpaceSettingsBIZ` → `SpaceSettingsDQM`·DEM. 만들기는 등급 3 이상(서버가 검사, React 화면은 안내), 설정·로고·가입 관리·초대는 `requireManage`. 권한 행은 옛 저장과 같은 모양(조회 행 view 1·insert 0·edit 0, 수정 행 view 0·insert 1·edit 1)으로 받은 목록으로 바꾼다. 가입 승인·초대 수락은 회원 조회 행을 넣는다(`grantViewIfAbsent`). 초대 수락(`PUT /api/space-joins/{번호}`)은 기록의 공간 번호를 쓴다(전에는 요청 값으로 덮어썼다). 로고는 `ImageIO`로 그림인지 확인하고 데이터 폴더 `real/space/{공간}/`에 저장한다. 옛 공간 저장·초대·승인 주소와 JSP·`spaceService.js`는 지웠고, 남은 `/space/addFavorite`·`/space/checkSearchSpaceInfo`는 대시보드 JSP용(9-3)이다.
- 공간 게시판(38)은 `SpaceBoardApiController` → `SpaceBoardSVC` → `SpaceBoardBIZ` → `SpaceBoardDQM`·DEM. 모두 `requireView`(글쓰기도 조회 권한, 사용자 결정), 글·댓글 수정·삭제는 작성자 또는 `canManage`. 글은 늘 경로의 공간 번호와 함께 찾아 다른 공간의 글·지운 글은 404, 댓글은 그 글의 것만. 작성자 번호·이름은 세션. 조회수는 보기 화면이 `POST …/views`로 올린다(GET에서 상태를 바꾸지 않음). 본문·댓글은 일반 글자(저장 값은 원문, 화면은 글자로). 댓글 화면은 위키와 같은 `components/CommentThread`(`api/comments.ts`, 두 댓글 API는 모양이 같다). 첨부 테이블(`WE_BBS_ATTACHMENT`)은 쓰지 않는다
- 내 정보(40)는 `MyInfoApiController` → `MyInfoSVC` → `MyInfoBIZ` → `MyInfoDQM`·DEM. 회원 번호를 받지 않고 모두 세션 회원에게 한다(옛 프로필 저장은 폼의 회원 번호로 남의 프로필을 고칠 수 있었다). 닉네임은 다른 회원과 겹치면 409, 저장하면 세션의 이름·닉네임도 바꾼다. 사진은 공간 로고와 같은 검사(`api/UploadedImage`: png·jpg·jpeg·gif, 2MB, 실제 그림)를 거쳐 데이터 폴더 `real/profile/{회원}/`에 새 이름으로 두고 프로필의 원본·작은 그림 칸을 그 파일로. 탈퇴는 비밀번호 확인 뒤 옛 처리(`updateAwayUser`)와 로그아웃(세션·자동 로그인 쿠키)
- 대시보드(39, 88에서 표준 계층으로)는 `DashboardApiController` → `DashboardSVC`·`DashboardSVCImpl` → `DashboardBIZ` → `DashboardDQM` → `DashboardDQM.xml`. 공간이 있는 목록·수는 모두 `viewableSpace`로 거른다(옛 공지사항 쿼리는 공개 범위별 UNION이었고 수는 전체를 셌다). 공지사항은 대시보드 공개(`WE_SPACE_EXPOSED`) 공간의 게시판 새 글. 활동포인트 랭킹만 공간과 무관. 목록은 5건씩(`useInfiniteQuery` 더 보기·접기). 회원 이름은 `components/UserNameMenu`(인맥 추가)
- 큰 라이브러리는 그 화면에서만 불러온다: 작성·수정 화면·새 템플릿 화면(CodeMirror, `React.lazy`), Mermaid(다이어그램이 있는 본문에서 `import()`). 첫 화면 묶음 JS 약 524KB(2026-11-25).
- 빌드(`pom.xml`): `frontend/`를 빌드 폴더로 복사(`initialize`, 컨테이너의 소스 마운트가 읽기 전용) → Node 설치·`npm ci`·`npm run build`(`generate-resources`, 출력 `${build.dir}/frontend-dist`, Node·npm 캐시는 Maven 로컬 저장소 = 볼륨 `m2-cache`) → `npm test`(`test`) → `maven-resources-plugin`(`copy-frontend-dist`, `process-resources`)이 클래스패스 `app/`로 복사(49. 전에는 WAR `webResources`로 WAR 루트 `/app/`). `-Dskip.frontend=true`(앱 컨테이너는 `TASWIKI_SKIP_FRONTEND=true`)면 모두 건너뛰고 `/app`은 404. `-DskipTests`면 화면 테스트도 건너뛴다. Node 26은 `libatomic`이 필요해 앱 이미지에 넣었다.
- 개발: PC의 Vite 개발 서버(`frontend/`에서 `npm run dev`, `http://localhost:5173/app/`). `/app` 밖의 요청은 모두 앱(8080)으로 넘기고 Host를 바꾸지 않아 로그인 뒤 이동도 5173에 머문다. 사용법은 `01_planning/06_iac/local-dev-environment.md`.
- **다크 모드**(2026-12-09 R-071, 70): 헤더 아랫줄 맨 오른쪽, 메뉴 뒤 옅은 세로선 너머의 토글 스위치(`AppLayout`의 `ColorSchemeToggle`, `role="switch"` 이름 "어둡게 보기", 켜짐 = 어둡게. 트랙 양쪽에 해·달, 흰 손잡이가 고른 쪽을 덮는다. 2026-12-09 R-078 77에서 글자 버튼 "어둡게 보기"/"밝게 보기"를 바꿈). 처음은 PC 설정(`defaultColorScheme="auto"`), 고른 값은 브라우저 `localStorage`(`taswiki-color-scheme`, Mantine `localStorageColorSchemeManager`)에만 둔다. 로그인·가입(`/app/login`·`/app/join`)은 옛 화면 그림 때문에 `forceColorScheme="light"`, 인쇄하는 동안(`beforeprint`~`afterprint`)은 밝게, HTML 저장은 자체 밝은 CSS. 어두운 색은 `legacy.css`(헤더·말풍선 메뉴)와 `markdown.css`(표·알림·코드 강조·diff·버튼)의 `[data-mantine-color-scheme='dark']` 선택자로 정하고, Mermaid 그림(밝은 테마)과 확대 창은 흰 바탕 상자에 둔다. 화면 파일(TSX)에는 고정 색을 쓰지 않는다(Mantine 색 변수·컴포넌트가 모드를 따른다).
- **마크다운 활용 안내**(2026-12-14 R-090, 87): 헤더 아랫줄 로그아웃 왼쪽 단추 "마크다운 활용"(운영 서비스의 "위키마크업활용" 자리, 메뉴 데이터가 아니라 코드)이 오른쪽 안내 창(`components/MarkdownGuide.tsx`, `aside` 이름 "마크다운 활용 안내")을 열고 닫는다(`aria-expanded`). **모달이 아니다**: 뒤를 어둡게 하지 않고 포커스를 가두지 않아 연 채로 편집기에 쓸 수 있고, 닫기 단추와 창 안의 Esc로 닫는다(창 밖의 Esc는 편집기 등과 겹치지 않게 무시). 내용(제목 h1~h6, 글자 꾸미기, 줄바꿈, 목록·링크·인용·코드·표, 알림 5종·Mermaid·접기·각주·첨부)은 렌더러·새니타이저·코드 강조 언어가 지원하는 것만 화면 코드에 고정해 적고, 예시는 JSX 글자로만 넣는다. 렌더러 확장이나 새니타이저 허용 목록을 바꾸면 이 안내도 맞춘다.
- 목록 페이지 나눔(2026-11-27 56, R-055): 페이지를 나누는 목록은 모두 `frontend/src/components/ListPager.tsx`의 `ListPager`(페이지 번호와 그 오른쪽의 "한 번에 볼 개수" 선택 상자, 10·20·50·100)를 쓴다. 건수가 10 이하면 둘 다 숨긴다. 처음은 20건이고, 어느 목록에서든 마지막으로 고른 값 하나를 `localStorage`(`taswiki.pageSize`, 읽기·쓰기 try/catch)에 두어 모든 목록이 쓴다(2026-11-27 57, 사용자 결정. `useSyncExternalStore`로 같은 화면의 다른 목록·다른 탭도 따름).
  - 서버가 전부 주는 목록(내 위키·공간 목록·검색·키워드의 위키·즐겨찾기·템플릿·관리자 공간·위키·게시글·회원)은 `useClientPaging`으로 화면에서 나눈다(검색어·탭·조건이나 개수가 바뀌면 첫 페이지). API와 권한 거름(R-043)은 그대로다.
  - 게시판·위키 트리는 서버가 나눈다(`size`, 없거나 정한 값 밖이면 20, `PageSizes`). 대시보드 상자·관리자 키워드는 "더 보기"라 그대로, 짧은 목록(그룹·가입 신청·인맥·리비전·차단 IP·메뉴)은 나누지 않는다.
- 테스트: Vitest + jsdom + Testing Library(`frontend/src/**/*.test.ts(x)`). `mvn test`(B4)에 들어간다.

## 마크다운 위키 (2026-11-25 R-016 8단계: 30 서버, 31 화면, 32 첨부·템플릿·내보내기·하위 글·리비전, 33 옛 문서 변환기)
- **문서 형식 두 가지**: `WE_WIKI.WE_WIKI_FORMAT`(V3) `GLIDER`(옛 자체 태그 문서, 기존 문서 전부)·`MARKDOWN`. 리비전 백업 `WE_WIKI_BAK`도 형식을 남긴다. 옛 문서는 변환 도구(8-1, R-017)로 바꾼다. 앱은 옛 형식을 그리지 않는다(47에서 태그 파서 삭제, 원문만 보여 줌).
- **형식 컬럼은 자체 ORM 엔티티(`WeWiki`)에 넣지 않는다.** 자체 ORM은 INSERT·UPDATE에 모든 컬럼을 넣으므로 엔티티에 있으면 형식을 모르는 옛 경로(조회수 증가 등)가 값을 덮어쓴다. 매퍼(`WeWikiDEM`·`MarkdownWikiDQM`, R-091 89 전에는 `MarkdownWiki.xml`)에서만 읽고 쓰고(2026-11-25 34부터 여러 공간 목록 쿼리 `WikiList.xml`이 읽기만 한다), 옛 경로의 INSERT는 기본값 `GLIDER`가 된다.
- **삭제**(2026-11-26 R-051, 43): 공간 수정 권한 + (등급 3·8·9 또는 그 문서를 처음 쓴 사람 `WE_INS_USER`, 남이 고친 리비전이 있어도). `WikiDeleteBIZ`가 작성자를 위키 번호로 찾는다. 행은 지우지 않고 원래의 사용 여부 `WE_USE_YN='N'`과 보호 코드 9로 표시하고(모든 조회는 `WE_USE_YN='Y'`만), 지운 회원 `WE_DEL_USER`·시각 `WE_DEL_DATE`(V7, 2026-11-26 44에서 따로 만든 삭제 플래그 `WE_DEL_YN`은 V8로 지움)를 남긴다. 관리자 삭제(42)와 같은 처리(`AdminManage.updateWeWikiByAdmin`, 구분하지 않음). 하위 글은 지우지 않고 위키 트리가 위 단계로 올려 보여 준다. 보기 화면은 하위 글이 있으면 확인 창에 알린다. 삭제 이력은 관리자 위키 관리의 "삭제된 위키". 지운 회원·시각 칸도 `WE_WIKI_FORMAT`처럼 자체 ORM 엔티티에 넣지 않는다. 삭제 이력은 사용 안 함 + 보호 코드 9(공간 삭제로 숨은 위키는 보호 코드가 그대로라 빠진다)
- **이동**(2026-12-08 R-066, 65): 처음 쓴 사람(`WE_INS_USER`), 등급 9, 또는 원래 공간이 자기가 관리하는 그룹의 공간인 등급 3·8(2026-12-09 R-067, 66. 관리자 `WE_GROUP_OWNER`가 나인 사용 중 그룹이 그 공간의 지금 공개 범위에 맞는 그룹 권한 행 `WE_SPACE_GROUP`에 있을 때, `WikiMoveDQM.managesSpaceGroup`. 전체 공개 공간은 해당 없음)이, 원래 공간과 옮길 공간 양쪽에 수정 권한이 있을 때 문서를 다른 문서 아래나 공간의 맨 위로 옮긴다(`WikiMoveBIZ`, API `/api/wikis/{idx}/move`·`move/spaces`·`move/parents`, 보기 화면 "이동" 창). 하위 글(같은 글타래에서 뒤에 이어지는 더 깊은 사용 중인 문서, 삭제·트리와 같은 기준)이 함께 간다. 다른 문서 아래로 옮기면 그 문서의 마지막 하위 글 다음(하위 글 쓰기와 같은 계산, 뒤 순서는 옮긴 수만큼 민다), 맨 위로 옮기면 자기 번호가 새 글타래 번호다. 상대 깊이는 유지한다. 두 글타래의 맨 위 행을 번호 순으로 잠그고 한 트랜잭션으로 고친다. 첨부·댓글·태그·리비전은 위키 번호로 이어져 그대로 따라오고, 공간 번호를 가진 `WE_WIKI`·`WE_FAVORITE`(위키 행)·`WE_ALARM_INFO`만 고친다. 수정 시각·리비전은 바꾸지 않는다. 지운 문서는 옮기지 않는다(원래 글타래에 남아도 보이지 않음)
- **원문 보존**: 마크다운 문서의 `WE_WIKI_TEXT`는 받은 그대로 저장한다(서버가 고치지 않음). `WE_WIKI_MARKUP`에는 새니타이즈한 HTML을 두고(옛 목록 요약용. JSP 보기는 47에서 지움), API는 읽을 때마다 원문을 다시 렌더링한다.
- **렌더링** `MarkdownRenderer`(`web/wiki/markdown`, 빈 `markdownRenderer`): flexmark 0.64.8, CommonMark + GFM(표·취소선·작업 목록·자동 링크) + 각주 + 제목 id + GitHub 알림 블록(`> [!NOTE]` 등, flexmark에 없어 직접 확장 → `div.markdown-alert`). ```` ```mermaid ```` 블록은 `<pre><code class="language-mermaid">`로 두고 화면이 그린다. 원문 최대 200,000자.
- **새니타이저** `MarkdownHtmlPolicy`(OWASP Java HTML Sanitizer, 허용 목록): 렌더링 결과 전체를 거른다. 원문 HTML은 `sup`·`sub`·`u`·`details`·`summary` 등 허용 목록만 남고 스크립트·이벤트 속성·`javascript:`·`iframe`·임의 `style`(표 정렬 `text-align` 말고)·임의 `class`(렌더러가 만드는 것 말고)는 지운다. 링크는 `http`·`https`·`mailto`·상대 주소, 모든 링크에 `rel="nofollow noopener"`. **화면에 넣어도 되는 HTML은 이 결과뿐이다.**
- **파생 데이터**: 구문 트리에서 제목 → `WE_WIKI_SUMMARY`(`h1`~`h6`), 링크 → `WE_WIKI_LINK`(새니타이저와 같은 스킴만, 같은 주소 한 번, `we_link_text`는 이스케이프해 만듦), 각주 → `WE_WIKI_NOTE`. 수정하면 이전 리비전 행은 `N`, 새 리비전으로 다시 넣는다. `WE_WIKI_GRAPH`는 쓰지 않는다.
- **저장** `MarkdownWikiBIZ`(트랜잭션은 `MarkdownWikiSVCImpl`, R-040·R-091): 작성은 공간의 맨 위 글 또는 하위 글(32, `parentIdx`. 부모는 같은 공간의 사용 중인 위키, 자리는 옛 하위 글 저장과 같은 계산: 글타래 = 부모의 `WE_WIKI_PARENT_IDX`, 부모 뒤의 첫 같은·얕은 깊이 글 자리에 끼우고 뒤를 한 칸씩 밀거나 글타래 끝, 깊이 = 부모 + 1. 글타래 맨 위 글을 `FOR UPDATE`로 잠근다). 수정은 `SELECT … FOR UPDATE`로 잠그고 편집을 시작한 리비전(`baseRevision`)이 지금과 다르면 409 `CONFLICT`(늦게 저장한 쪽이 앞 저장을 덮어쓰지 않음). 이전 본은 `insertSelectedWikiBak`, 작성·수정 기록(`WE_WIKI_LOG` I·U)과 포인트는 옛 저장과 같다.
- **첨부**(32): 올리면 임시 폴더 + `WE_FILE`(올린 사람), 위키를 저장할 때(`uploads`) 실제 폴더로 복사하고 `WE_WIKI_FILE`(그 리비전)에 넣고 임시 행을 지운다(`MarkdownFileBIZ`). **본문 주소는 저장 이름 하나 `/api/files/{saveName}`**라 저장 전·뒤에 같고, 서버는 원문의 주소를 고치지 않는다. 그 주소는 위키 첨부면 그 위키 조회 권한, 임시 파일이면 올린 사람만(남은 404). 허용 확장자에 HTML·SWF가 있어서 이미지(png·jpg·jpeg·gif·bmp)만 바로 보이고 나머지는 늘 `application/octet-stream` 내려받기, 모두 `nosniff`·`Content-Security-Policy: sandbox`. 옛 `/resource/real/**`(로그인만 확인)은 옛 문서용으로 남는다. 수정하면 지금 첨부는 새 리비전으로 옮긴다(옛 수정과 같음).
- **템플릿**(32): `WE_TEMPLATE.WE_TEMPLATE_FORMAT`(V4) `GLIDER`/`MARKDOWN`. 형식 컬럼은 엔티티(`WeTemplate`)에 넣지 않는다(위와 같은 이유). 옛 편집기의 목록 쿼리는 `GLIDER`만, React 작성 화면·템플릿 화면은 `MARKDOWN`만(`MarkdownTemplateBIZ`). 공간에 딸리지 않고, 지우기는 작성자·등급 9. 2026-11-25(34): 템플릿 목록·보기·작성 화면은 React(`/app/templates`), 옛 템플릿 화면 JSP는 지웠다. 옛 저장·삭제·불러오기(`POST /template/new/save`, `POST /template/delete/{idx}`, `GET /template/call/{idx}`)는 옛 편집기와 변환기 검증(F20)이 써서 9-5까지 남는다.
- **리비전**(32): 목록은 지금 본(`WE_WIKI`) + 백업(`WE_WIKI_BAK`, 리비전마다 마지막 백업). 비교는 화면이 두 리비전의 원문을 줄 단위로 비교한다(`frontend/src/markdown/lineDiff.ts`, LCS, 새 패키지 없음). 되돌리기는 그 리비전의 제목·원문으로 새 리비전을 만든다(수정과 같은 리비전 충돌 검사, 태그는 지금 것).
- **내보내기**(32, 사용자 결정: Mermaid는 그림으로): HTML 저장은 화면이 그린 본문(Mermaid SVG 포함)을 복제하고 같은 출처 이미지를 data URI로 바꿔 파일 하나로 내려받는다(`frontend/src/markdown/exportHtml.ts`, 스크립트 없음). PDF는 브라우저 인쇄("PDF로 저장", 인쇄용 CSS). 서버에 헤드리스 브라우저를 넣지 않는다. 옛 서버 PDF(`/wiki/export/pdf`, wkhtmltopdf·고정 경로)는 Docker에서 동작하지 않는다(옛 문서용, 고치지 않음).
- **옛 문서 변환기**(2026-11-25 R-017, 33): 앱과 따로 실행하는 jar(`converter/`, 별도 Maven 모듈). 앱의 `MarkdownRenderer`·`MarkdownHtmlPolicy` 소스를 함께 컴파일해 화면과 같은 HTML을 만든다. 사내 환경은 새 서비스를 기존 DB에 연결해 띄운 뒤(Flyway V2~V5) 그 DB에서 `report` → `convert`. 형식이 `GLIDER`인 위키·리비전 백업·템플릿만 바꾸고(다시 실행해도 안전) 원문은 `WE_GLIDER_BACKUP`(V5), `restore`는 변환 뒤 고치지 않은 것만 되돌린다. 첨부 주소(`/resource/real/…`)·파생 데이터·태그·리비전 번호는 그대로. 규칙은 `02_plan/01_feature/33-glider-converter.md`, 운영 방법은 `converter/README.md`. 렌더러·새니타이저의 의존성(flexmark·OWASP)을 바꾸면 `converter/pom.xml`도 맞춘다. **사내 구축 때 변환기 실행은 필수 절차다**(2026-11-25 사용자 결정): 9단계 9-5에서 옛 태그 파서·JSP 보기를 지우면 형식이 `GLIDER`인 문서는 앱에서 볼 수 없다.
- **옛 위키 화면 제거**(2026-11-26 47, R-019 9-5): 옛 JSP 위키 화면(보기·편집기·전체 화면·PDF 화면)·리비전 비교 화면·옛 저장 경로(`POST /wiki/new`·`/wiki/edit`·`/wiki/sub`, 첨부·댓글·즐겨찾기·내보내기, `/wiki/replace`, `/wikiPreviewTag`, `/exp/pdf`, 옛 템플릿 저장·삭제·불러오기)와 **옛 태그 파서**(`GliderTagParser`·`util/parser`)를 지웠다. 옛 주소 `GET /wiki/{idx}`·`/wiki/pdf/{idx}`·`/wiki/fullscreen/{idx}`·`/wiki/edit/{idx}`·`/wiki/new/{공간}[/{부모}]`·`/wiki/editor/{공간}`·`/wiki/engine/{idx}`·`/wiki/diff/{idx}/…`는 권한 검사 없이 React 화면으로 이동만 한다(대상 화면의 API가 검사).
- **옛 형식(GLIDER) 문서**(47, 사용자 결정): 조회 API는 원문 `source`만 내고 HTML은 만들지 않는다. React 보기는 "변환이 필요한 문서" 안내와 원문을 글자로 보여 준다(HTML 저장·전체 화면 없음). 수정 화면은 원문을 마크다운 편집기에 넣고, 저장(`PUT /api/wikis/{idx}`)하면 형식이 `MARKDOWN`이 된다(`MarkdownWiki.updateWiki`가 형식을 바꾼다. 옛 본은 `WE_WIKI_BAK`에 형식과 함께 남는다). 옛 형식 리비전 되돌리기는 400. 사내 구축 때는 변환기를 먼저 돌린다(R-017).
- **잠금 없음**(R-077, 2026-12-09 사용자 결정): 원본의 위키 잠금(보호 상태 `2`, 등급 3 이상만 수정)은 버튼·API·검사·관리자 상태와 함께 지웠다. 잠겨 있던 문서는 V14가 기본(`0`)으로 되돌렸다. 수정은 공간 수정 권한만 본다. 수정 API의 `SELECT … FOR UPDATE`(`MarkdownWiki.lockWiki`)는 동시 저장을 막는 행 잠금이라 남는다.
- **화면**(31): 편집기는 CodeMirror 6(`@uiw/react-codemirror` + `@codemirror/lang-markdown` GFM, 코드 블록 언어는 `@codemirror/language-data`가 필요할 때 불러옴) + Mantine 툴바(`markdown/markdownCommands.ts`의 순수 함수로 문법을 넣는다). 미리보기는 입력이 0.5초 멈춘 뒤 `POST /api/markdown/render`. 수정은 편집을 시작한 리비전으로 저장하고 409면 안내(쓴 내용은 화면에 남김). 보기는 목차(본문 안 id로 이동), 태그, 공감·즐겨찾기·관심인맥·신고·하위 글 쓰기·리비전 기록·인쇄·PDF·HTML 저장·전체 화면(Fullscreen API)·잠금·삭제, 첨부 목록, 댓글. 편집기는 툴바 "첨부"·끌어 놓기·붙여 넣기로 파일을 올려 커서 자리에 `![이름](/api/files/…)`·`[이름](/api/files/…)`를 넣고(32), 템플릿 고르기·저장, 전체 화면 편집. 미리보기는 높이가 고정이고 안에서 스크롤한다(분할 보기에서는 편집기 칸과 아래 끝을 맞춤). 넓은 화면(62em 이상)에는 보기 방식(분할 보기·편집만·미리보기만, `localStorage` `taswiki.editorView`)이 있고, 숨긴 칸은 지우지 않으며(편집기의 되돌리기 기록 유지), 편집만이면 미리보기를 요청하지 않는다. 좁은 화면은 편집·미리보기 탭이다(2026-11-27 58, R-056). 분할 보기에서는 미리보기가 편집기 커서 쪽으로 부드럽게 스크롤된다. 미리보기 HTML에 원문 줄 번호가 없어 화면이 원문의 제목 줄·코드 펜스와 미리보기의 `h1`~`h6`·`pre`·`.mermaid-block`을 순서로 짝짓고 그 사이를 비례로 옮긴다(`markdown/previewFollow.ts`, 종류별 개수가 다르면 그 종류는 버림). 커서 줄의 내용이 미리보기 칸에서 커서가 편집기 칸에 있는 높이에 온다. 미리보기가 새로 그려지거나 다이어그램이 그려지면 다시 맞추고, 미리보기를 직접 스크롤하면(휠·터치·누르기) 편집기에서 커서를 다시 움직일 때까지 멈춘다. 서버 렌더러·새니타이저는 바꾸지 않았다(2026-12-07 63, R-061). 본문의 Mermaid 그림은 `.mermaid-block`으로 감싸 그 위 오른쪽에 "크게 보기" 버튼을 두고, 버튼·그림을 누르면 `markdown/DiagramZoom.tsx` 창에서 크게 본다. 화면에 그린 SVG를 DOM 노드로 복제해 넣는다(문자열로 넣지 않음). 창 너비에 맞추고 50~400%로 확대·축소한다. 버튼은 인쇄(`no-print`)·HTML 저장(`stripScreenOnly`)에서 뺀다(2026-11-27 59, R-057). 본문 이미지(링크로 감싸지 않은 것)를 누르면 같은 창 파일의 `ImageZoom`에서 크게 본다. 같은 주소로 새 `img`를 만들어 넣고(서버 HTML을 다시 넣지 않음), 크기는 원본 대비 %로 처음에는 창 너비에 맞춘다(원본보다 키우지 않고 높이는 맞추지 않음). 원본·확대·축소(10~400%)를 할 수 있다(2026-12-08 64, R-065). 툴바 "접기"는 표준 HTML `<details><summary>`(새니타이저가 이미 허용) 틀을 넣는다(R-063). 태그 칸은 `/api/tags`의 기존 태그를 문서 수가 많은 순으로 제안하고(10개), 대소문자만 다른 태그는 기존 표기로 넣는다(R-064). 작성·수정 중 바뀐 내용은 입력이 1초 멈추면 이 브라우저 `localStorage`에 임시 저장한다(`markdown/wikiDraft.ts`, 키 `taswiki.draft.<회원 번호>.wiki-<위키>`·`new-<공간>-<부모 또는 0>`, 제목·본문·태그·이번에 올린 임시 첨부 이름·시작 리비전). 다시 열면 불러오기·버리기를 묻고(고르기 전에는 임시 저장을 멈춤), 수정 화면은 그 사이 리비전이 바뀌었으면 덮어쓰기를 경고한다. 저장·취소하면 지우고, 로그아웃(헤더 버튼)하면 이 브라우저의 임시 저장본을 모두 지우며, 14일이 지나면 읽을 때 지운다. 서버·DB는 바꾸지 않았다(R-062). **표 붙여 넣기**(2026-12-09 R-069, 68): 엑셀(탭으로 나뉜 여러 줄, 따옴표 칸 규칙)·HTML 표(표 하나뿐이고 표 밖 글이 없을 때)를 붙여 넣으면 첫 줄 머리글의 마크다운 표로 바꾼다(`markdown/tablePaste.ts`, 칸 안 `|`→`\|`, 줄바꿈→`<br>`). 코드 블록 안에서는 바꾸지 않는다. 원래 텍스트를 넣는 변경과 표로 바꾸는 변경을 따로 보내 Ctrl+Z 한 번에 원문으로 돌아간다. 엑셀이 함께 넣는 그림보다 표를 먼저 본다(그림만 있으면 전처럼 업로드). **코드 강조**(2026-12-09 R-070, 69): 보기 화면·미리보기(`MarkdownView`)가 그린 뒤 Mermaid가 아닌 코드 블록에 `markdown/highlight.ts`(highlight.js 11.11.1 core, 언어 10종: java·sql·xml/html·javascript·typescript·json·yaml·bash/shell·properties·python, 코드 블록이 있을 때만 `import()`)로 강조를 입힌다. `diff`는 줄마다 `+` 초록·`-` 빨강·`@@` 파랑 배경, 언어가 없거나 모르는 언어는 글자 그대로(자동 감지 없음). 블록 오른쪽 위에 언어 이름과 "복사" 버튼(보안 컨텍스트면 `navigator.clipboard`, 아니면 `execCommand`). 서버·새니타이저는 그대로이고, 강조 HTML은 코드 글자(`textContent`)를 highlight.js가 이스케이프해 만든 값뿐이다(서버 html 밖의 유일한 예외). HTML 저장은 버튼·언어 이름을 빼고 같은 색 CSS를 넣는다.
- API는 `api-conventions.md`(`/api/markdown/render`, `/api/wikis/{idx}`, `/api/spaces/{idx}/wikis`, `…/views`·`…/favorite`·`…/comments`, 32의 `/api/uploads`·`/api/files/{saveName}`·`…/files`·`…/revisions`·`/api/markdown/templates`).

## 화면과 서버의 통신 (2026-11-23, R-022)

- 화면(React)은 REST API(`/api/**`, JSON)를 `frontend/src/api/client.ts`로 부른다. 규칙과 API 목록은 `01_planning/05_api/api-conventions.md`. 옛 화면 도우미 `resource/glider/common/tas-api.js`는 48에서 지웠다.
- **DWR은 없다**(R-022에서 삭제). 그 전에는 `/dwr/**`에 보안 규칙이 없어서 로그인 없이 회원 비밀번호 암호문·키까지 받을 수 있었다.
- API의 회원 번호는 로그인 세션에서 가져오고, 회원 정보는 `UserSummaryVo`로만 내보낸다. `/api/admin/**`는 보안 설정과 컨트롤러 양쪽에서 등급 9만 허용한다.
- `/api/**`의 오류는 화면 대신 JSON(`{"error": {code, message}}`)이고, 로그인하지 않으면 로그인 화면 대신 401이다.
- 옛 AJAX 경로(`json_` 뷰)는 없다. 화면을 옮기며 `/api`로 바꿨고, 마지막으로 옛 JS만 부르던 `/menu/**`·`/common/userinfo`·`/user/viewProfile`·`/user/addfriend`·`/space/checkSearchSpaceInfo`·`/api/authority/wiki`·`/tempupload`·`/registUpload`를 48에서 지웠다.

## DB 준비와 초기 관리자 (2026-11-23, R-023)
- **웹 인스톨러가 없다.** 스키마와 기본 데이터는 앱이 기동할 때 Flyway가 만든다(2026-11-24, R-039). 빈 DB에서는 V1 기준선이, 기존 DB에서는 그 뒤의 V 파일만 적용된다. 규칙은 `01_planning/04_data/schema-management.md`.
- 로컬 개발 계정은 WAR에 넣지 않는다. compose의 앱 서비스만 `SPRING_FLYWAY_LOCATIONS`로 `docker/flyway-dev/R__dev_seed.sql`(반복 마이그레이션)을 더한다.
- 앱이 시작될 때 Flyway 다음에(`@DependsOnDatabaseInitialization`) `InitialAdminCreator`(`@Service`)가 `we_user`의 행 수를 센다. 사용자가 없고 `TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`가 있으면 관리자를 1번 사용자(등급 9)로 만든다. 사용자가 있으면 아무것도 하지 않는다.
- 관리자는 1번 사용자여야 한다(기본 데이터가 참조한다).

## 설정·데이터의 위치 (Docker 대응 시 주의)
- 웹 인스톨러는 2026-11-23 제거했다(R-023). 마지막 런타임 properties 쓰기였던 관리자 라이선스 키 화면도 지웠다(R-042). 실행 중에 설정 파일을 쓰는 곳은 없다.
- **업로드·임시 파일과 방문 기록은 웹앱 밖 데이터 폴더**(`TASWIKI_DATA_DIR`, `TasWikiPaths`)의 `real/`·`temp/`에 저장한다(2026-11-24, R-030). 앱을 다시 빌드·배포해도 남는다. Docker는 볼륨 `app-data`를 `/data`에 붙인다.
- 주소는 그대로 `/resource/real/**`, `/resource/temp/**`다. `TasWikiWebConfig`의 핸들러 매핑이 데이터 폴더에서 내려주고, 보안 설정상 로그인이 필요하다.
- 2026-11-24 이전에 웹앱 폴더에 올라간 파일은 재배포 때 지워졌다(DB 행만 남아 이미지가 404일 수 있음).

## 로그 규칙 (2026-11-23, R-024)
- 비밀번호(평문·저장 값), 임시 비밀번호, 자동 로그인 키, 메일 키, `activeKey`, 회원 인증 코드, 메일 본문을 로그에 남기지 않는다. debug 레벨도 마찬가지다. BCrypt 저장 값도 남기지 않는다(유출되면 오프라인 대입 공격 대상이 된다. R-018 전에는 키로 복호화할 수 있어서 암호문과 키를 평문과 같게 취급했다).
- SQL·파라미터 값을 로그에 남기지 않는다. 5단계에서 log4jdbc를 지웠다(그 전에는 `jdbc.*` 로거를 off로 두었다. 2026-11-23 R-033, 가입 실패 시 비밀번호 키가 남았음). SQL 오류는 MyBatis·Spring 예외로 앱 로그에 남는다. MyBatis 매퍼 로거(`com.ltis.taswiki` 아래 debug)를 켜면 파라미터가 찍히므로 로컬에서만 켜고 커밋하지 않는다.

## 운영 이미지 (2026-11-26, R-020·R-028 10단계)
- 운영은 앱 컨테이너 하나(JRE 11 + 실행형 WAR, `docker/prod`)와 밖의 MySQL이다. WAR는 밖에서 빌드해 복사한다. 자세한 내용은 `01_planning/06_iac/production-image.md`.

## 로컬 개발 환경
- `docker-compose.yml`로 MySQL(과 선택적으로 앱)을 띄운다. 앱 컨테이너는 `mvn clean package`로 실행형 WAR를 빌드해 `java -jar`로 실행한다(DB 호스트는 환경 변수 `DB_HOST=mysql`). 자세한 내용은 `01_planning/06_iac/local-dev-environment.md`를 참고한다. React 화면은 같은 빌드에 들어가고, 화면 개발은 PC의 Vite 개발 서버로 한다(R-019).

## 알려진 기술 부채
- `<task:annotation-driven/>`이 없어서 `@Async`를 붙여도 동기로 실행된다. 지금은 `@Async`를 쓰는 코드가 없지만, 새로 쓸 때는 설정부터 추가해야 한다.
- 로컬 DB 접속 기본값(`application.yml` 기본 프로필, 개발 compose)은 로컬 전용으로 저장소에 있다. 운영 `prod` 프로필은 쓰지 않는다(2026-11-26 51). git 이력의 옛 값(`we.active.key`·`activekey.txt`·옛 자동 로그인 키·원본 Gmail 비밀번호)은 모두 효력이 없어 이력을 다시 쓰지 않는다(사용자 결정, `production-image.md` "시크릿").
- 쓰지 않는 알림 테이블 3개(`WE_ALARM_INFO`·`WE_USER_ALARM`·`WE_META_INFO`)와 `WE_NOTI_CHECKED` 컬럼이 남아 있다(2026-11-26 52 사용자 결정으로 남김. 그 밖의 쓰지 않는 테이블 13개는 V12에서 지움). (위키나 공간 정보가 없는 알림이 NOT NULL 제약 때문에 저장되지 않던 버그는 알림 코드를 제거하면서 사라졌다.)
