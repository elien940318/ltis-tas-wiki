# 00. 리팩토링 기준선 (2026-11-22)

본격적인 리팩토링을 시작하기 전의 상태를 기록한다. 이후 작업은 이 문서를 출발점으로 삼고, 상태가 바뀌면 해당 작업 문서에 기록한다(이 문서는 그 시점의 스냅샷이다).

| 항목 | 내용 |
|---|---|
| 요구사항 | R-008 (`01_planning/01_feature/requirements.md`) |
| 문서 성격 | 기준 문서(계속 갱신한다). 작업 기록이 아니라서 03_build·04_verify가 없다 |
| 기준 시점 | 2026-11-22 |
| 기준 커밋 | 이 문서를 추가한 커밋 (`community` 브랜치, 원격 `ltis` = github.com/elien940318/ltis-tas-wiki) |
| 원본 | GPL-3.0으로 공개된 기존 위키 코드베이스 (`license.txt`) |
| 배포 환경 | 없음 (로컬 개발 단계) |

## 1. 한 줄 요약
**로컬에서 Docker로 바로 실행·검증할 수 있는 상태까지 정리했다.** 불필요한 외부 의존(Redis, 실시간 알림)과 알림 기능을 걷어냈고, 문서 체계(sdd)와 검증 절차를 갖췄다. 코드 구조, 프레임워크 버전, 빌드 방식은 아직 원본 그대로다.

## 2. 코드베이스 규모
| 항목 | 수 |
|---|---|
| Java 소스 (`src`) | 280개 (컨트롤러 25, 서비스 26, DAO 23, DWR 원격 서비스 13) |
| MyBatis 매퍼 XML | 7개 |
| JSP | 73개 |
| 자체 JS (`resource/glider`) | 47개 |
| 라이브러리 jar (`WEB-INF/lib`) | 74개 |
| DB 테이블 | 43개 (그중 알림 테이블 3개는 쓰지 않음) |
| 테스트 (`test`) | Java 33개 (JUnit 테스트 클래스 23개) |

## 3. 기술 스택 (변경 없음)
Java 소스 1.6 / Spring 3.0.5 (MVC, Security) / MyBatis 3.0.6 / DWR / SiteMesh 2.4 / JSP·jQuery 1.7 / Tomcat 7 / MySQL 5.7 (커넥터 5.1.21) / 빌드 도구 없음.
상세: `01_planning/03_architecture/runtime-architecture.md`

## 4. 지금까지 한 일
| # | 작업 | 결과 | 커밋 | 기록 |
|---|---|---|---|---|
| 01 | Redis·실시간 알림 팝업 제거 | 외부 socket.io 서버 의존과 Redis 제거. 알림당 최대 2초 지연 해소 | `6d92ce1` | `*/03_architecture/01-remove-redis.md` |
| — | 문서 체계 도입 | `.claude/skills/sdd`, `sdd/` 폴더 구조 | `c75bb19`, `ca108de` | `sdd/README.md` |
| 02 | 로컬 Docker 환경 | MySQL 5.7 + 앱 컨테이너, 인스톨러와 같은 스키마·기본 데이터, 개발 계정 시드 | `ae9cc0a` | `*/06_iac/02-local-mysql-container.md` |
| 03 | 알림 기능 전체 제거 | 알림 저장·배지·목록·수신 설정 제거(Java 13개 파일 삭제). 테이블은 유지 | `5b29ab4` | `*/01_feature/03-remove-notification.md` |
| 04 | VS Code 실행·디버깅 | 작업(실행·재시작·로그·중지·초기화), JPDA 디버거 연결, 컴파일 실패 시 기동 중단 | `ef56792` | `*/06_iac/04-vscode-run.md` |
| 05 | 공간 목록 제목 누락 수정 | MySQL 5.7 `derived_merge`로 HashMap 키가 대문자가 되던 쿼리 3개 수정 | `1845416` | `*/01_feature/05-fix-space-list-title.md` |
| — | README 재작성, 이름 정리 | 현재 프로젝트 기준 README, 작업 이름·개발 계정을 TAS Wiki로 | `c70621f`, `1322ebe`, `5ae0dfa` | `README.md` |
| — | 테스트 회귀 수정 | 03에서 깨진 `WikiControllerTest` 수정, 검증 절차에 B4(단위 테스트) 추가 | 이 문서와 같은 커밋 | 이 문서 6장 |

## 5. 실행 방법
README의 "로컬 실행 (VS Code + Docker)"를 따른다. 새로 clone한 저장소에서 `docker compose --profile app up -d` 한 번으로 실행되고, 개발 계정(`admin@taswiki.local` / `user@taswiki.local`, `taswiki1234`)으로 바로 로그인되는 것을 확인했다(2026-11-22).

## 6. 검증 상태

### 확인된 것
| 항목 | 상태 | 방법 |
|---|---|---|
| 전체 컴파일 (B1) | ✅ | 컨테이너 `javac -source 1.6 -target 1.6`, 280개 파일 |
| 기동 (B2) | ✅ | DB가 연결된 상태로 Spring 컨텍스트 3개 초기화, `/` 200 |
| 단위 테스트 (B4) | ⚠️ 기준선 | 테스트 클래스 23개, 30건 실행, **실패 6건(원본부터 있던 것)**. 작업 전 커밋 `d1fd5fa`와 결과가 같다 |
| 로그인, 레이아웃, 내 정보 화면 | ✅ | curl 시나리오 (`04_verify/10_test/README.md`) |
| 위키 등록·수정, 공감, 즐겨찾기, 인맥 추가, 공간 가입·초대 | ✅ | curl·DWR 호출 |
| 공간 목록 (일반·관리자·대시보드) | ✅ | HTML·JSON 응답 |
| 관리자 화면 접근 제어 | ✅ | 관리자 `/admin/index` 200, 일반 사용자 403 |
| 새 clone에서 실행 | ✅ | 빈 폴더에 clone → 실행 → 로그인 |

**단위 테스트 실패 6건 상세** (원본부터 있던 것):
- `MailSendTest`, `PingTest`, `GliderTagParserTest`, `GliderTagParserMethodTest`: `@Test` 메서드가 없는 클래스라 `initializationError`(No runnable methods)
- `CalculatorTest.sumTest`, `multiTest`: 예제 테스트의 assertion 실패

### 확인하지 못한 것
| 항목 | 이유 |
|---|---|
| 실제 브라우저 화면 렌더링과 JS 콘솔 | 확인을 HTML·API 응답으로만 함 |
| 웹 인스톨러로 새로 설치(F8) | 메일 발송이 성공해야 설치가 끝나는 구조라 로컬에서 끝까지 갈 수 없음 |
| 메일 발송(가입 인증, 비밀번호 찾기) | 설정에 들어 있는 외부 Gmail 계정에 의존 |
| 파일 업로드, HTML·PDF 내보내기 | 회귀 범위에 들지 않아 확인하지 않음 |
| VS Code에서 중단점 디버깅, 편집기 오류 표시 | 이 환경에 Java 확장이 없고 GUI를 조작할 수 없음 |

## 7. 남은 기술 부채와 위험
우선순위: 🔴 운영 전 반드시 해결 / 🟠 리팩토링 초반에 해결 / 🟡 여유 있을 때

| 우선 | 분류 | 내용 |
|---|---|---|
| 🔴 | 보안 | 시크릿이 저장소와 git 이력에 있다: `mail.properties`의 메일 비밀번호(암호화된 값과 그 키), `config.properties`의 `we.active.key`, `activekey.txt`. 분리하고 **키를 교체**해야 한다 |
| 🔴 | 보안 | 웹 인스톨러가 `install.status=N`인 동안 인증 없이 열려 있고, `GET /admin/install/dropTables` 한 번으로 테이블 전체를 삭제할 수 있다 |
| 🔴 | 운영 | 인스톨러와 관리 기능이 런타임에 webapp 안의 properties 파일을 고치고(`getRealPath`, 18곳), 업로드도 webapp 안(`/resource/temp`, `/resource/real`)에 저장한다. 컨테이너를 재생성하면 사라진다 |
| 🟠 | 빌드 | 빌드 도구가 없다. jar 74개를 저장소에 직접 넣고, Eclipse 설정(`.classpath`, `.project`)에 의존한다 |
| 🟠 | 플랫폼 | Spring 3.0.5, Java 1.6 소스 레벨. Spring 3.0은 Java 8 바이트코드를 읽지 못해 최신 JDK를 쓸 수 없다. Tomcat 7과 MySQL 5.7도 지원이 끝난 버전이다 |
| 🟠 | 테스트 | 의미 있는 자동 테스트가 거의 없다(30건 중 6건 실패, 상당수는 mock 뼈대뿐). `test/`가 `.gitignore`에 있으면서도 git이 추적한다 |
| 🟠 | 외부 의존 | 인스톨러가 `gliderwiki.org` REST에 설치 정보를 보낸다(실패해도 진행). 메일은 설정의 Gmail 계정을 쓴다 |
| 🟡 | DB | 쓰지 않는 알림 테이블 3개와 `WE_PROFILE.WE_NOTI_CHECKED`. 기존 DB에는 메뉴 정리 SQL(`migration/20261122_hide_alarm_menu.sql`)을 수동으로 실행해야 한다 |
| 🟡 | DB | MySQL 5.7 호환을 위해 `lower_case_table_names=1`, 느슨한 `sql-mode`, HashMap 쿼리의 별칭 규칙이 필요하다(`runtime-architecture.md`) |
| 🟡 | 저장소 | `build/classes`(Eclipse 빌드 산출물)가 커밋되어 있고 내용이 `src`와 다르다 |
| 🟡 | 이름 | DB 이름 `glider`, Java 패키지 `org.gliderwiki`, 환경변수 `GLIDER_DEBUG`, 로그 표시 `[glider]` |
| 🟡 | IDE | VS Code Java 확장이 이 폴더를 Eclipse 프로젝트로 불러와 `.vscode/settings.json`의 경로 설정이 무시될 수 있다(확인 안 함) |

## 8. 리팩토링 로드맵 (제안 순서)

> **이 로드맵은 대체되었다 (2026-11-22).** 최신 로드맵은 `06-refactoring-roadmap.md`를 본다(Maven → Spring 5 → Boot 2.7.18 → 비밀번호 단방향 암호화 → Vue 3 → 마크다운 위키 → …). 아래는 기준선 시점의 제안으로 남겨 둔다.

| 순서 | 작업 | 왜 이 순서인가 |
|---|---|---|
| 1 | **Maven 도입** | 테스트 실행, 버전 업그레이드, 운영 이미지 빌드가 모두 빌드 도구를 전제로 한다. `test/` 정리, `build/classes` 제거도 함께 |
| 2 | **Spring 4.3 + Java 8** | Maven이 있어야 의존성을 안전하게 올릴 수 있다. 최신 JDK 이미지를 쓰기 위한 전제 |
| 3 | **설정·업로드 경로 외부화** | `getRealPath` 의존을 없애고 외부 경로(예: `APP_HOME`)로 옮긴다. 컨테이너 운영의 핵심 |
| 4 | **웹 인스톨러 정리** | `dropTables` 보호, 메일 성공을 설치 완료 조건에서 분리, 환경변수·SQL 기반 자동 설치 경로 추가 |
| 5 | **시크릿 분리와 키 교체** | 환경변수나 secret으로 분리하고, 이력에 남은 값은 폐기·교체 |
| 6 | **운영용 Docker 이미지** | 1~5가 끝나면 `Maven 빌드 → Tomcat 이미지` 멀티스테이지 Dockerfile로 마무리 |
| 7 | 스키마 정리 | 알림 테이블 제거 등. 마이그레이션 도구 도입 검토 |
| 8 | 이름 정리 | 패키지, DB 이름 등. 범위가 넓어 기능 변화가 없는 시점에 한 번에 |

각 작업은 sdd 순서(기획 확인 → `02_plan` → 구현 → `03_build` → `04_verify`)로 진행하고, 회귀 기준(`02_plan/10_test/regression_verification.md`)에서 범위를 고른다.

## 9. 작업하면서 정한 규칙과 교훈
| 규칙 | 이유 (겪은 일) |
|---|---|
| 코드를 지우면 참조 grep 범위에 **`test/`도 포함**하고 B4를 돌린다 | 알림을 제거하면서 `test/` 참조를 놓쳐 테스트 컴파일이 깨졌다. 앱은 `src`만 컴파일해서 드러나지 않았다 |
| CRLF 파일을 sed로 고칠 때는 **`sed -b`** | Git Bash의 `sed -i`가 CRLF를 LF로 바꿔 diff가 파일 전체로 잡혔다 |
| HashMap 결과 쿼리는 파생 테이블 컬럼에 **별칭** | MySQL 5.7 `derived_merge`로 키가 대문자가 되어 공간 제목이 비었다 |
| 준비 판단은 포트가 아니라 **HTTP 응답** | Tomcat 7은 웹앱 배포 전에 포트를 먼저 연다 |
| curl로 한글을 보낼 때는 **UTF-8 인코딩한 본문 파일** | Windows 명령줄 인자는 CP949로 넘어가 값이 깨진다 |
| Windows 바인드 마운트로 MySQL 설정 파일을 넣지 않는다 | world-writable로 보여 MySQL이 무시한다. 서버 옵션으로 지정 |
| 커밋 메시지는 한글, 원격은 `ltis` | 사용자 지시 |

## 10. 바로 다음 할 일
1. (선택) 이 기준선 커밋에 git 태그를 붙인다(예: `refactoring-baseline`). 나중에 리팩토링 전후를 비교하거나 되돌아올 때 쓴다. → 완료(`refactoring-baseline` 태그)
2. 로드맵 1번(Maven 도입)의 계획 문서를 `sdd/02_plan/`에 쓴다. → 로드맵이 `06-refactoring-roadmap.md`로 개정되었다. 1단계는 그대로 Maven 도입이다.
