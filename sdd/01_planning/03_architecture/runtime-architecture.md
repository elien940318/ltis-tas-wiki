# 런타임 아키텍처 (현재 기준)

최종 갱신: 2026-11-22 (패키지 이름 변경 반영 — `02_plan/03_architecture/08-rename-package.md`)

## 스택
| 항목 | 버전·구성 | 근거 |
|---|---|---|
| 언어 | Java 1.6 소스·타깃 레벨 (빌드 JDK 8) | `pom.xml` `maven.compiler.source/target` |
| 서블릿 컨테이너 | Tomcat 7, Servlet 3.0 (`web.xml`은 2.5 스키마) | `docker/app/Dockerfile` (`tomcat:7-jdk8`) |
| 프레임워크 | Spring 3.0.5, Spring Security 3.0.5, MyBatis 3.0.6, DWR, SiteMesh 2.4 | `pom.xml` |
| 빌드 | Maven, WAR 패키징(`ltis-tas-wiki.war`). Central에 없는 jar 2개(DWR 3.0.0-rc2, flexjson 1.9.2)는 저장소 안의 `lib/repo` | `pom.xml`, `lib/repo/README.md` |
| Java 패키지 | `com.ltis.taswiki` (원본 `org.gliderwiki`에서 변경). 클래스 이름의 `Gliderwiki*`, DB 이름 `glider`는 원본 그대로 | `src/main/java/com/ltis/taswiki` |
| 컨텍스트 경로 | ROOT 배포를 전제로 함. JSP가 `/resource/...` 같은 절대 경로를 씀 | `docker/app/run.sh` |

> Spring 3.0.x는 Java 8 바이트코드를 읽지 못한다. 런타임 JDK는 8까지 쓸 수 있지만 컴파일은 `-target 1.6`(또는 1.7)로 해야 한다.

## 런타임 구성 요소
```
[브라우저] ──HTTP──▶ [Tomcat 7 + Glider 앱] ──JDBC──▶ [MySQL]
                            │
                            ├─SMTP(465)──▶ Gmail (메일 발송, 인스톨 완료 확인 메일 포함)
                            └─HTTP──▶ gliderwiki.org REST (인스톨 시 설치 정보 등록, 실패해도 진행)
```

| 구성 요소 | 필수 여부 | 설정 |
|---|---|---|
| MySQL (5.x 권장, 커넥터 5.1.21) | 필수 | `WEB-INF/spring/properties/jdbc/jdbc.properties` |
| Gmail SMTP | 메일 기능과 인스톨 완료에 필요. **R-033(3단계)에서 메일 기능과 함께 제거 예정** (사내 내부망 전용, 2026-11-23 결정) | `WEB-INF/spring/properties/config/mail.properties` |
| gliderwiki.org REST | 선택 (인스톨 시 실패하면 `-4`로 넘어감) | `InstallController.REST_SERVER_URL` |
| ~~Redis~~ | **제거됨** (2026-11-22) | — |

### MySQL 5.7+ 호환 규칙
2012년 개발 당시 기준은 MySQL 5.5였고, 로컬 환경은 5.7이다. 5.7에서 확인된 차이와 지켜야 할 규칙은 다음과 같다.
- **HashMap으로 결과를 받는 쿼리는 파생 테이블 컬럼에 별칭을 붙인다** (`a.we_space_name AS we_space_name`). 5.7+의 `derived_merge`가 켜져 있으면 별칭이 없을 때 결과 컬럼 이름이 테이블 정의의 대문자(`WE_SPACE_NAME`)가 되어, 소문자 키를 쓰는 JSP에서 값이 비어 보인다(`05-fix-space-list-title`). VO로 받는 쿼리는 MyBatis가 대소문자를 구분하지 않고 매핑하므로 영향이 없다.
- 테이블 이름은 DDL이 대문자, 매퍼가 소문자라 `lower_case_table_names=1`이 필요하다(`01_planning/06_iac/local-dev-environment.md`).

## 알림
- **알림 기능이 없다** (2026-11-22 제거). 실시간 팝업은 `01-remove-redis`에서, 알림 저장·배지·목록·수신 설정은 `03-remove-notification`에서 제거했다.
- 테이블 `WE_ALARM_INFO`, `WE_USER_ALARM`, `WE_META_INFO`와 컬럼 `WE_PROFILE.WE_NOTI_CHECKED`는 남아 있지만 쓰지 않는다. 스키마를 정리할 때 함께 제거할 대상이다.
- 다시 필요해지면 Spring을 업그레이드한 뒤 앱 안에서 새로 설계한다(외부 중계 서버는 두지 않음).

## 설정·데이터의 위치 (Docker 대응 시 주의)
- 웹 인스톨러가 런타임에 `getRealPath()`로 webapp 안의 properties 파일(`jdbc.properties`, `init.properties`, `config.properties`)을 직접 수정한다.
- 관리자 메일 설정 화면(`/admin/mail`)은 읽기 전용이다(2026-11-23, R-024). 메일 설정은 `mail.properties`를 고치고 앱을 다시 시작해서 바꾼다. 화면에는 비밀번호와 복호화 키를 보내지 않는다. 이 화면도 R-033에서 제거할 예정이다.
- 업로드 파일은 webapp 안의 `/resource/temp`, `/resource/real`에 저장된다.
- 그래서 WAR(압축된 상태)로 배포하면 동작하지 않을 수 있다. 컨테이너로 운영할 때는 이 경로들을 볼륨으로 빼거나 외부 경로로 옮겨야 한다. (향후 리팩토링 대상)

## 로그 규칙 (2026-11-23, R-024)
- 비밀번호(평문·암호문), 비밀번호 키(`WE_USER_KEY`), 메일 키, `activeKey`, 회원 인증 코드, 메일 본문을 로그에 남기지 않는다. debug 레벨도 마찬가지다. 지금 비밀번호는 키로 복호화할 수 있어서 암호문과 키도 평문과 같게 취급한다.
- log4jdbc의 SQL(`jdbc.sqlonly`, 파라미터 값 포함)·조회 결과(`jdbc.resultsettable`)·연결(`jdbc.connection`) 로그는 `log4j.xml`에서 warn으로 꺼 둔다. SQL을 봐야 하면 로컬에서만 info로 바꾸고 커밋하지 않는다.

## 로컬 개발 환경
- `docker-compose.yml`로 MySQL(과 선택적으로 앱)을 띄운다. 앱 컨테이너는 `mvn package`로 빌드한 펼친 웹앱을 Tomcat ROOT로 복사해 실행한다. 자세한 내용은 `01_planning/06_iac/local-dev-environment.md`를 참고한다.

## 알려진 기술 부채
- `<task:annotation-driven/>`이 없어서 `@Async`를 붙여도 동기로 실행된다. 지금은 `@Async`를 쓰는 코드가 없지만, 새로 쓸 때는 설정부터 추가해야 한다.
- 메일 비밀번호, `we.active.key` 같은 시크릿이 properties 파일에 커밋되어 있다.
- 쓰지 않는 알림 테이블 3개와 `WE_NOTI_CHECKED` 컬럼이 DDL과 DB에 남아 있다. (위키나 공간 정보가 없는 알림이 NOT NULL 제약 때문에 저장되지 않던 버그는 알림 코드를 제거하면서 사라졌다.)
- 인스톨러의 `GET /admin/install/dropTables`는 `install.status=N`인 동안 인증 없이 테이블을 전부 삭제할 수 있다.
