# 02. 로컬 MySQL 컨테이너 구성 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-003 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/06_iac/02-local-mysql-container.md` |
| 구현 | `03_build/06_iac/02-local-mysql-container.md` |
| 검증일 | 2026-11-22 |
| 환경 | Windows 11, Docker Desktop 29.9.3, `mysql:5.7`, `tomcat:7-jdk8` |
| 배포 | **배포하지 않음** (로컬 개발 환경 구성 작업) |

## 회귀 범위
B1, B2, D1, F1, S1, S3, F3, F5를 확인했다. F8은 메일 의존 때문에 제외했다. 제외한 항목과 그 이유는 계획 문서에 있다.

## 결과
| ID | 항목 | 결과 | 근거 |
|---|---|---|---|
| — | compose 설정 | ✅ | `docker compose config -q` 통과 |
| — | MySQL 기동 | ✅ | healthcheck `healthy`. initdb 01~04 실행 로그, ERROR 0건 |
| — | 서버 설정 | ✅ | `@@lower_case_table_names=1`, `utf8`, `utf8_general_ci`, `NO_ENGINE_SUBSTITUTION`, 연결 문자셋 client·connection·results 모두 `utf8` |
| — | 스키마와 데이터 | ✅ | 테이블 43개(DDL과 같음), 사용자 2, 메뉴 35, 메타 8, 알림 설정 16, 그룹 가입 2, 공간 1 |
| — | 한글 인코딩 | ✅ | `hex(left(we_space_name,1))` = `EAB8B0`(`기`). 수정 전에는 `C3AA`로 이중 인코딩이었음 |
| D1 | 매퍼 테이블 | ✅ | 매퍼 XML의 `from/into/update/join we_*` 테이블을 모두 `information_schema`에서 찾음. 누락 0건 |
| B1, B2 | 앱 컴파일과 기동 | ✅ | 앱 컨테이너 로그: `jdbc.url=jdbc:mysql://mysql:3306/glider...`, Root context와 `rest`·`applicationContext` 서블릿 초기화 완료, `Server startup` |
| B2 | HTTP | ✅ | `/` 200(MySQL 없을 때는 404였음), `/dashboard` 200 |
| F1 | 로그인 성공 | ✅ | `POST /user/login`(admin, user) → 302 |
| F1 | 로그인 실패 | ✅ | 잘못된 비밀번호와 `Referer` 헤더 → 302. Referer가 없으면 500인데, 이는 실패 핸들러가 Referer로 리다이렉트하는 기존 동작이고 브라우저에서는 생기지 않음 |
| S1, S3 | 레이아웃과 알림 바 | ✅ | 관리자 `/dashboard` HTML에 `notification.js` 1, `notificationCount` 2, `socket.io` 0, `checkRealTimeNotification` 0, `alarmChannel` 0 |
| F3 | 알림 발생 | ✅ | 검증용 위키(관리자 작성)에 테스트 사용자가 DWR `WikiFunctionService.updateAgreeUserInsert`로 공감 → 응답 0.11초, `WE_ALARM_INFO`에 `meta=4, user=2 → target=1, wiki=1, space=1` 1건 저장 |
| F5 | 배지와 목록 | ✅ | 관리자 `/noti/newNotiCount` 0 → 1, `/user/alarm`에 "tester님이 위키(알림 검증용 위키) 에 공감하기를 클릭했습니다." 표시. 목록 조회 후 배지 0(모두 읽음 처리) |
| — | 제거된 엔드포인트 | ✅ | `/noti/view/check` 404 |
| — | 초기화 재현 | ✅ | `docker compose --profile app down -v` 후 `up -d` → 테이블 43, 사용자 2, 알림 설정 16, 알림 0, 위키 0, 한글 `EAB8B0`, `/` 200, 로그인 302 |

검증 명령은 `04_verify/10_test/README.md`에 정리했다.

## 발견한 기존 버그 (이번 변경과 무관)
- **인맥 추가 알림이 저장되지 않는다.** `GET /user/addfriend?arrayCheckId=2` → 응답은 `SUCCESS`인데 앱 로그에 `MySQLIntegrityConstraintViolationException: Column 'WE_SPACE_IDX' cannot be null`이 찍힌다. 저장소의 DDL 네 개 모두 `WE_ALARM_INFO.WE_WIKI_IDX`와 `WE_SPACE_IDX`가 `NOT NULL`이므로 설치 방식과 관계없이 생기는 문제다. 공간 가입·초대 알림도 위키 정보가 null이라 같은 문제가 생길 것으로 보이지만, 직접 확인하지는 않았다. `01_planning/03_architecture/runtime-architecture.md` 기술 부채에 기록했다.

## 남은 위험
- F8(웹 인스톨러로 새로 설치)은 확인하지 않았다. 메일 발송이 성공해야 설치가 끝나는 구조라 로컬에서 끝까지 확인할 수 없다.
- 화면은 HTML 응답과 API로 확인했고, 실제 브라우저 렌더링과 JS 콘솔은 보지 않았다. 자동화 테스트(Playwright 등)도 없다.
- `sql-mode=NO_ENGINE_SUBSTITUTION`으로 느슨하게 맞췄다. 운영 DB의 sql-mode가 다르면 동작이 다를 수 있다. 운영 환경을 정할 때 다시 확인한다.
