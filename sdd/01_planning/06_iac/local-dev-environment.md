# 로컬 개발 환경 (Docker)

최종 갱신: 2026-11-22 (`02_plan/06_iac/02-local-mysql-container.md`, 앱 컨테이너 Maven 빌드: `02_plan/03_architecture/07-maven.md`)

## 목표
- 누구나 같은 DB 상태에서 개발하고 검증할 수 있게 한다. 명령 하나로 DB를 초기화하고 다시 만들 수 있어야 한다.
- 이번 범위는 "로컬 개발·검증용"이다. 운영용 Docker 이미지(Dockerfile, 시크릿 분리, 설정 외부화)는 Maven 도입과 설정 외부화가 끝난 뒤의 별도 작업이다.

## 구성
```
docker-compose.yml
 ├─ mysql  (기본)        MySQL 5.7, 호스트 포트 3306, DB glider
 │    └─ 첫 기동 때 /docker-entrypoint-initdb.d 실행
 │         01 스키마      ← src/main/webapp/WEB-INF/databases/mysql/table_definition_utf-8.sql (인스톨러와 같은 DDL)
 │         02 개발 계정   ← docker/mysql/initdb/02-dev-users.sql (관리자를 1번 사용자로)
 │         03 기본 데이터 ← src/main/webapp/WEB-INF/databases/mysql/data_insert.sql (인스톨러와 같은 데이터)
 │         04 개발 추가   ← docker/mysql/initdb/04-dev-extras.sql (테스트 사용자 기본 그룹 가입)
 └─ app    (profile: app) Tomcat 7 + JDK 8 + Maven (docker/app/Dockerfile), 호스트 포트 8080
      └─ 소스를 읽기 전용으로 마운트 → 컨테이너 안에서 mvn clean package(테스트 생략) → 펼친 웹앱을 ROOT로 배포
         Maven 로컬 저장소는 named volume m2-cache에 캐시
         JDBC 호스트만 컨테이너 안의 복사본에서 mysql로 바꿈
```

## 설계 결정
| 항목 | 결정 | 이유 |
|---|---|---|
| MySQL 버전 | 5.7 | 커넥터가 5.1.21이라 MySQL 8의 기본 인증 방식(`caching_sha2_password`)을 지원하지 않음 |
| 문자셋 | `character-set-server=utf8`, `collation-server=utf8_general_ci` | 인스톨러가 서버 문자셋이 utf8이나 euckr인지 검사함. utf8용 DDL을 그대로 쓸 수 있음 |
| `--skip-character-set-client-handshake` | 필수 | initdb의 mysql 클라이언트 기본값이 latin1이라, `SET NAMES`가 없는 인스톨러 SQL의 한글이 이중 인코딩됨. conf.d에 클라이언트 설정 파일을 두는 방법은 Windows 바인드 마운트에서 MySQL이 "world-writable"이라며 무시해서 쓸 수 없음 |
| `sql-mode=NO_ENGINE_SUBSTITUTION` | 적용 | 5.7 기본값(STRICT, ONLY_FULL_GROUP_BY)은 2012년 무렵의 레거시 쿼리와 맞지 않을 수 있어 5.5 시절 동작에 맞춤 |
| `lower_case_table_names=1` | 필수 | DDL은 대문자(`WE_USER`), 매퍼 SQL은 소문자(`we_user`)를 씀. 리눅스 MySQL은 테이블 이름의 대소문자를 구분함 |
| 스키마 초기화 | 인스톨러와 같은 SQL 파일을 initdb에 마운트 | 인스톨러 경로와 같은 스키마를 보장하고 SQL 파일을 복제하지 않음 |
| 웹 인스톨러 | 로컬 개발에서는 쓰지 않음 (`install.status=N`은 그대로) | `install.status`는 인스톨러 접근 허용 여부만 결정하고 다른 기능에는 영향이 없음 |
| 접속 정보 | `root` / `pass`, DB `glider` | 저장소의 `jdbc.properties`(Eclipse 실행 기준 `127.0.0.1:3306`)를 수정하지 않고 그대로 쓰기 위해서. **로컬 전용** |
| 앱 컨테이너 | 선택 사항(`--profile app`) | IDE에서 실행해도 되고, JDK 없이 컨테이너로 실행해도 됨 |
| 앱 컨테이너 빌드 | `tomcat:7-jdk8`에 Maven을 더한 로컬 이미지(`docker/app/Dockerfile`). 빌드 출력은 컨테이너 안(`/tmp/target`) | 소스 마운트가 읽기 전용이라 저장소에 `target/`을 만들지 않는다. 운영 이미지는 로드맵 10단계에서 따로 만든다 |

## 개발 계정 (로컬 전용, `02-dev-users.sql`)
| 아이디 | 비밀번호 | 등급 | 용도 |
|---|---|---|---|
| `admin@taswiki.local` | `taswiki1234` | 9 (관리자) | 관리자 기능 |
| `user@taswiki.local` | `taswiki1234` | 1 | 다른 사용자 역할 (공감, 인맥 추가, 공간 가입 등 사용자 간 기능 확인) |

## IDE (VS Code)
- Eclipse 없이 VS Code로 실행·디버깅한다(`04-vscode-run`). 로컬 JDK는 필요 없다.
- `.vscode/tasks.json`의 작업이 docker compose를 실행한다. `launch.json`은 앱 컨테이너 Tomcat의 JPDA 포트(`127.0.0.1:8000`)에 디버거를 붙인다.
- 앱 컨테이너는 기본으로 디버그 모드(`TASWIKI_DEBUG=true`)로 뜬다. 빌드에 실패하면 Tomcat을 시작하지 않는다.
- VS Code Java 확장과 Eclipse·IntelliJ 모두 `pom.xml`로 프로젝트를 불러온다. IDE에서 Tomcat을 직접 실행하려면 `docker compose up -d mysql`로 DB만 띄운다.

## 제약
- 앱 컨테이너는 이 단계에서 개발과 검증 용도로만 쓴다. 웹 인스톨러가 properties를 수정하거나 파일을 업로드하면 컨테이너 안에만 반영되고, 컨테이너를 재생성하면 사라진다.
- 메일(Gmail SMTP)은 설정에 들어 있는 외부 계정을 그대로 쓴다. 로컬에서 메일 기능을 검증하는 것은 범위 밖이다.
