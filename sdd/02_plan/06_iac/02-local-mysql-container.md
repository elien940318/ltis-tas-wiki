# 02. 로컬 MySQL 컨테이너 구성 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-003 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 (F8 인스톨러는 범위 밖, 남은 위험으로 기록) |
| 이후 변경 | `07-maven`(Maven 빌드), `21-spring5-java11`(Tomcat 9·JDK 11 이미지), `24-spring-boot`(실행형 WAR `java -jar`, initdb를 지우고 Flyway로 스키마·개발 계정 생성) |
| 작성일 | 2026-11-22 |
| 기획 문서 | `01_planning/06_iac/local-dev-environment.md` |
| 구현 기록 | `03_build/06_iac/02-local-mysql-container.md` |
| 검증 기록 | `04_verify/06_iac/02-local-mysql-container.md` |
| 연계 작업 | `01-remove-redis`의 남은 수동 검증(S1~S3, F3~F5)을 이 환경에서 마무리 |

## 범위
**포함**
- `docker-compose.yml`: `mysql` 서비스(기본), `app` 서비스(profile `app`)
- MySQL 초기화: 인스톨러와 같은 DDL과 기본 데이터, 개발용 시드(계정 2개와 알림 설정)
- 앱 컨테이너 실행 스크립트(`docker/app/run.sh`): 컴파일, ROOT 배포, JDBC 호스트 치환
- 검증 하네스 문서(`04_verify/10_test/README.md`)에 DB가 연결된 기동과 시나리오 추가
- `01-remove-redis` 수동 검증 마무리와 해당 문서 갱신

**제외**
- 운영용 Dockerfile, 시크릿 분리, 설정·업로드 경로 외부화 (후속 작업)
- 웹 인스톨러 흐름 검증(F8): 메일 발송이 성공해야 설치가 끝나는 구조라 로컬에서 끝까지 확인할 수 없음. 남은 위험으로 기록한다.

## 가정
- Docker Desktop이 설치되어 있다(29.9.3에서 확인).
- 배포 환경(DEV/PROD)이 없으므로 배포와 DEV/PROD 스키마 비교는 범위 밖이다. 대신 initdb로 만든 스키마가 인스톨러 DDL과 같은지(같은 파일을 쓰는지)와 매퍼가 쓰는 테이블이 모두 있는지 확인한다.

## 완료 기준
- [x] `docker compose up -d mysql` 후 healthcheck가 healthy가 됨
- [x] 테이블 43개 생성, 기본 데이터와 개발 계정 확인, `lower_case_table_names=1`, 서버 문자셋 utf8, 한글 바이트 정상 확인
- [x] `docker compose --profile app up -d` 후 앱이 MySQL에 연결된 상태로 기동되고 `/`가 200
- [x] 개발 계정 로그인 성공 (`POST /user/login`)
- [x] (01-remove-redis) 알림 발생 → DB 저장, 수신자 배지와 `/user/alarm` 반영, 응답 지연 없음
- [x] (01-remove-redis) 공통 레이아웃에 `socket.io.js` 참조와 실시간 팝업 체크박스가 없음
- [x] `docker compose down -v` 후 다시 띄웠을 때 같은 초기 상태로 재현됨

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B2 | 필수. 이번부터 B2는 DB가 연결된 상태로 확인 |
| ✅ | D1 | 매퍼가 쓰는 테이블이 initdb 스키마에 모두 있는지 |
| ✅ | F1 | 개발 계정 로그인 (성공과 실패) |
| ✅ | S1, S3 | 로그인 후 공통 레이아웃과 알림 바 (01-remove-redis 연계) |
| ✅ | F3, F5 | 알림 발생과 목록 (01-remove-redis 연계) |
| ⛔ | F2, F4, F6, F7 | 이번 변경(인프라 추가)과 직접 관련 없음. 앱 코드는 수정하지 않음 |
| ⛔ | F8 | 메일 의존으로 로컬에서 완료 불가, 남은 위험으로 기록 |
| ⛔ | D2 | 스키마 변경 없음 |

## 실행 체크리스트
- [x] 1. compose와 MySQL 설정, initdb 구성
- [x] 2. 개발 계정 비밀번호 암호문 생성(`SecretKeyPBECipher.setUserPassword`)과 시드 SQL 작성
- [x] 3. 앱 컨테이너 스크립트 작성
- [x] 4. 기동, 로그인, 알림 시나리오 검증
- [x] 5. 03_build, 04_verify 기록, 01-remove-redis 문서 갱신
- [x] 6. 커밋·푸시

## 현재 메모
- 인스톨러는 `table_definition_utf-8.sql`(서버 문자셋 utf8일 때)과 `data_insert.sql`을 쓴다. 번호 붙은 파일(`1.table_create.sql` 등)은 쓰지 않으므로 initdb에서도 쓰지 않는다.
- 로그인: Spring Security의 form-login(`/user/login`, `j_username`, `j_password`)이고, 비밀번호는 `SecretKeyPBECipher.setUserPassword(평문, we_user_key)`로 만든 암호문과 비교한다.
- DDL 파일을 `grep -c 'create table'`로 세면 44개가 나오지만 첫 줄 주석(`-- Create Tables`)이 포함된 숫자다. 실제 테이블은 43개다.
- 한글 이중 인코딩 문제: 처음에는 conf.d에 클라이언트 utf8 설정 파일을 마운트했다. Windows 바인드 마운트에서 MySQL이 world-writable 파일이라며 무시해서 `--skip-character-set-client-handshake`로 바꿨다.
- 알림 검증 중 기존 버그를 발견했다. 위키나 공간 정보가 없는 알림(인맥 추가 등)은 `WE_ALARM_INFO`의 NOT NULL 제약 때문에 저장되지 않는다. `01_planning/03_architecture/runtime-architecture.md` 기술 부채에 기록했고, 검증은 위키와 공간 정보가 모두 있는 공감 알림으로 진행했다.
- curl로 로그인에 실패하면 500이 난다. 실패 핸들러가 `Referer`로 리다이렉트하는데 헤더가 없어서다. 브라우저처럼 Referer를 보내면 302로 정상이다.

## 검증 방법
`04_verify/06_iac/02-local-mysql-container.md`에 명령과 결과를 기록한다.
