# 로컬 개발 환경 (Docker)

최종 갱신: 2026-11-24 (Spring Boot 실행형 WAR·데이터 볼륨: `02_plan/03_architecture/24-spring-boot.md`. 웹 인스톨러 제거: `02_plan/06_iac/13-remove-web-installer.md`. 처음: `02_plan/06_iac/02-local-mysql-container.md`, 앱 컨테이너 Maven 빌드: `02_plan/03_architecture/07-maven.md`)

## 목표
- 누구나 같은 DB 상태에서 개발하고 검증할 수 있게 한다. 명령 하나로 DB를 초기화하고 다시 만들 수 있어야 한다.
- 이번 범위는 "로컬 개발·검증용"이다. 운영용 Docker 이미지(Dockerfile, 시크릿 분리, 설정 외부화)는 Maven 도입과 설정 외부화가 끝난 뒤의 별도 작업이다.

## 구성
```
docker-compose.yml
 ├─ mysql  (기본)        MySQL 5.7, 호스트 포트 3306, DB glider
 │    └─ 첫 기동 때 /docker-entrypoint-initdb.d 실행
 │         01 스키마      ← src/main/webapp/WEB-INF/databases/mysql/table_definition_utf-8.sql (스키마 원본)
 │         02 개발 계정   ← docker/mysql/initdb/02-dev-users.sql (관리자를 1번 사용자로)
 │         03 기본 데이터 ← src/main/webapp/WEB-INF/databases/mysql/data_insert.sql (기본 데이터 원본)
 │         04 개발 추가   ← docker/mysql/initdb/04-dev-extras.sql (테스트 사용자 기본 그룹 가입)
 └─ app    (profile: app) JDK 11 + Maven (docker/app/Dockerfile, 베이스 tomcat:9.0-jdk11-temurin), 호스트 포트 8080
      └─ 소스를 읽기 전용으로 마운트 → 컨테이너 안에서 mvn clean package(테스트 생략) → java -jar ltis-tas-wiki.war (Spring Boot, 내장 Tomcat)
         DB 호스트는 환경 변수 DB_HOST=mysql (application.yml)
         Maven 로컬 저장소는 named volume m2-cache에 캐시
         업로드·임시 파일·방문 기록은 named volume app-data(/data, TASWIKI_DATA_DIR)
         healthcheck: /actuator/health (start_period 180s)
```

## 설계 결정
| 항목 | 결정 | 이유 |
|---|---|---|
| MySQL 버전 | 5.7 | 커넥터가 5.1.21이라 MySQL 8의 기본 인증 방식(`caching_sha2_password`)을 지원하지 않음 |
| 문자셋 | `character-set-server=utf8`, `collation-server=utf8_general_ci` | 원본 인스톨러(R-023에서 제거)가 utf8이나 euckr만 지원했음. utf8용 DDL을 그대로 쓸 수 있음 |
| `--skip-character-set-client-handshake` | 필수 | initdb의 mysql 클라이언트 기본값이 latin1이라, `SET NAMES`가 없는 스키마·기본 데이터 SQL의 한글이 이중 인코딩됨. conf.d에 클라이언트 설정 파일을 두는 방법은 Windows 바인드 마운트에서 MySQL이 "world-writable"이라며 무시해서 쓸 수 없음 |
| `sql-mode=NO_ENGINE_SUBSTITUTION` | 적용 | 5.7 기본값(STRICT, ONLY_FULL_GROUP_BY)은 2012년 무렵의 레거시 쿼리와 맞지 않을 수 있어 5.5 시절 동작에 맞춤 |
| `lower_case_table_names=1` | 필수 | DDL은 대문자(`WE_USER`), 매퍼 SQL은 소문자(`we_user`)를 씀. 리눅스 MySQL은 테이블 이름의 대소문자를 구분함 |
| 스키마 초기화 | 스키마·기본 데이터 원본 SQL을 initdb에 마운트 | 새 DB 준비 순서(`01_planning/04_data/schema-management.md`)와 같은 파일을 쓰고 SQL 파일을 복제하지 않음 |
| 관리자 계정 | 시드(`02-dev-users.sql`)가 1번 사용자로 만듦. 앱의 초기 관리자 자동 생성(`TASWIKI_ADMIN_ID`·`TASWIKI_ADMIN_PASSWORD`)은 사용자가 있으면 동작하지 않음 | 웹 인스톨러는 2026-11-23 제거(R-023). 사용자가 없는 DB를 시험할 때만 두 환경 변수를 주고 `docker compose --profile app up -d app` |
| 접속 정보 | `root` / `pass`, DB `glider` | `application.yml`의 기본값(`127.0.0.1:3306`)과 같게. 앱 컨테이너는 `DB_HOST`만 바꾼다(2026-11-24, `jdbc.properties`와 `sed`는 지움). **로컬 전용** |
| 데이터 폴더 | 볼륨 `app-data`를 `/data`에 (`TASWIKI_DATA_DIR`) | 앱을 다시 빌드·재시작해도 업로드 파일이 남는다(R-030). `down -v`로 DB와 함께 지워진다 |
| 앱 컨테이너 | 선택 사항(`--profile app`) | IDE에서 실행해도 되고, JDK 없이 컨테이너로 실행해도 됨 |
| 앱 컨테이너 빌드 | `tomcat:9.0-jdk11-temurin`에 Maven을 더한 로컬 이미지(`docker/app/Dockerfile`). 빌드 출력은 컨테이너 안(`/tmp/target`) | 소스 마운트가 읽기 전용이라 저장소에 `target/`을 만들지 않는다. 운영 이미지는 로드맵 10단계에서 따로 만든다 |

## 개발 계정 (로컬 전용, `02-dev-users.sql`)
| 아이디 | 비밀번호 | 등급 | 용도 |
|---|---|---|---|
| `admin@taswiki.local` | `taswiki1234` | 9 (관리자) | 관리자 기능 |
| `user@taswiki.local` | `taswiki1234` | 1 | 다른 사용자 역할 (공감, 인맥 추가, 공간 가입 등 사용자 간 기능 확인) |

## IDE (VS Code)
- Eclipse 없이 VS Code로 실행·디버깅한다(`04-vscode-run`). 로컬 JDK는 필요 없다.
- `.vscode/tasks.json`의 작업이 docker compose를 실행한다. `launch.json`은 앱 컨테이너 JVM의 JDWP 포트(`127.0.0.1:8000`)에 디버거를 붙인다.
- 앱 컨테이너는 기본으로 디버그 모드(`TASWIKI_DEBUG=true`)로 뜬다. 빌드에 실패하면 앱을 시작하지 않는다.
- VS Code Java 확장과 Eclipse·IntelliJ 모두 `pom.xml`로 프로젝트를 불러온다. IDE에서 직접 실행하려면 `docker compose up -d mysql`로 DB만 띄우고 `TasWikiApplication`을 실행한다(DB 기본값 `127.0.0.1:3306`, 데이터 폴더 기본 `./data`).

## 제약
- 앱 컨테이너는 개발과 검증 용도로만 쓴다(운영용 이미지는 10단계). 실행 중에 설정 파일을 쓰는 곳은 없다. 업로드 파일은 볼륨 `app-data`에 남는다(2026-11-24 전에는 웹앱 폴더에 저장되어 재시작마다 사라졌다).
- 메일 기능은 없다(2026-11-23 R-033에서 제거).
