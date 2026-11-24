# 02. 로컬 MySQL 컨테이너 구성 — 구현 요약

| 항목 | 내용 |
|---|---|
| 요구사항 | R-003 (`01_planning/01_feature/requirements.md`) |
| 이후 변경 | `07-maven`(Maven 빌드), `21-spring5-java11`(Tomcat 9·JDK 11 이미지), `24-spring-boot`(실행형 WAR `java -jar`, initdb를 지우고 Flyway로 스키마·개발 계정 생성) |
| 계획 | `02_plan/06_iac/02-local-mysql-container.md` |
| 일자 | 2026-11-22 |
| 앱 코드 변경 | 없음 |

## 사용법
```bash
docker compose up -d mysql              # DB만 띄움 → Eclipse에서 앱 실행 (jdbc.properties 127.0.0.1:3306 그대로)
docker compose --profile app up -d      # DB와 앱 → http://localhost:8080
docker compose logs -f app              # 앱 로그
docker compose --profile app down       # 중지 (DB 데이터 유지)
docker compose --profile app down -v    # 중지 후 DB 데이터 삭제 → 다음 기동 때 초기 상태로 재생성
```
- 포트를 바꾸려면 환경변수를 쓴다: `MYSQL_PORT=3307 APP_PORT=8081 docker compose --profile app up -d`
- 개발 계정: `admin@taswiki.local` / `user@taswiki.local`, 비밀번호는 둘 다 `taswiki1234` (로컬 전용)

## 추가한 파일
| 파일 | 내용 |
|---|---|
| `docker-compose.yml` | `mysql`(MySQL 5.7, utf8, `lower_case_table_names=1`, `skip-character-set-client-handshake`, `sql-mode=NO_ENGINE_SUBSTITUTION`, healthcheck, 볼륨 `mysql-data`)과 `app`(profile `app`, `tomcat:7-jdk8`, MySQL이 healthy가 된 뒤 기동) |
| `docker/mysql/initdb/02-dev-users.sql` | 개발 계정 2개(`we_user`, `we_profile`). 관리자는 1번 사용자 |
| `docker/mysql/initdb/04-dev-extras.sql` | 테스트 사용자의 기본 그룹 가입 (알림 수신 설정은 `03-remove-notification`에서 제거) |
| `docker/app/run.sh` | 소스 컴파일(`-source 1.6 -target 1.6`), 리소스 복사, ROOT 배포, 컨테이너 안 복사본의 JDBC 호스트를 `mysql`로 치환, `catalina.sh run` |
| `.gitattributes` | `*.sh`를 LF로 체크아웃 |

## initdb 실행 순서 (첫 기동 때만)
| 순서 | 원본 | 내용 |
|---|---|---|
| 01 | `WebContent/WEB-INF/databases/mysql/table_definition_utf-8.sql` | 스키마 43개 테이블 (인스톨러와 같은 파일) |
| 02 | `docker/mysql/initdb/02-dev-users.sql` | 개발 계정. 03이 1번 사용자를 참조하므로 그보다 먼저 실행 |
| 03 | `WebContent/WEB-INF/databases/mysql/data_insert.sql` | 메뉴 34('알람관리' 제거 후), 메타 8, 기본 그룹과 공간 (인스톨러와 같은 파일) |
| 04 | `docker/mysql/initdb/04-dev-extras.sql` | 테스트 사용자 기본 그룹 가입 |

## 현재 상태
- 저장소의 `jdbc.properties`, `init.properties`는 바꾸지 않았다. `install.status=N`이라 `/admin/install`에는 접근할 수 있지만, 로컬 개발에서는 인스톨러를 쓰지 않는다.
- 앱 컨테이너 안에서 인스톨러나 업로드로 바뀐 파일은 컨테이너를 재생성하면 사라진다.

## 이후 변경 (2026-11-22, `03_architecture/07-maven`)
- 앱 컨테이너는 `tomcat:7-jdk8`에 Maven을 더한 로컬 이미지(`docker/app/Dockerfile`)로 바뀌었다. `run.sh`는 `javac` 대신 `mvn package -DskipTests`(출력 `/tmp/target`)로 빌드하고, 펼친 웹앱 `/tmp/target/ltis-tas-wiki`를 ROOT로 복사한다.
- 위 표의 `WebContent/...` 경로는 `src/main/webapp/...`으로 옮겨 갔다(initdb 마운트도 같이 바뀜).
- Maven 로컬 저장소는 named volume `m2-cache`에 캐시한다. `docker compose down -v`를 하면 DB와 함께 지워져 다음 기동 때 의존성을 다시 받는다.
