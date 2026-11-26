# SDD (Spec-Driven Delivery)

이 저장소의 설계, 계획, 구현, 검증, 운영 기록은 모두 `sdd/` 아래에 둔다. 별도의 `docs/` 트리는 만들지 않는다.
작업 흐름은 `.claude/skills/sdd/SKILL.md`를 따른다.

## 진행 현황을 보려면 (여기부터 읽는다)
| 알고 싶은 것 | 볼 곳 |
|---|---|
| 한 화면으로 보기 | **진행 현황 대시보드** https://claude.ai/artifact/A6azYTqjEYX6ntakRbPeov (비공개, 공유받은 사람만). 아래 문서들의 스냅숏이라 갱신해야 최신이 된다. 원본과 갱신 방법은 `99_toolchain/dashboard/README.md` |
| 지금 무엇을 하고 있고, 무엇이 끝났나 | **`01_planning/01_feature/requirements.md`** 1장(진행·예정), 2장(완료) |
| 전체 단계 중 어디까지 왔나 | **`02_plan/03_architecture/06-refactoring-roadmap.md`** 맨 위 "진행 현황" 표 |
| 사용자가 정해야 할 것 | 요구사항 대장 1장의 "결정할 것" 칸, 로드맵 7장 "미결 사항" |
| 언제 무엇이 왜 바뀌었나 | 요구사항 대장 5장 "변경 이력" |
| 하지 않기로 한 것 | 요구사항 대장 3장 "보류·폐기·대체" |
| 작업 하나의 자세한 기록 | 대장 2장 "기록" 칸의 이름으로 `02_plan`(왜·무엇을) → `03_build`(어떻게 바꿨나) → `04_verify`(어떻게 확인했나, 남은 위험) |
| 지금 시스템이 어떻게 생겼나 | `01_planning/03_architecture/runtime-architecture.md` |

| 폴더 | 용도 |
|---|---|
| `01_planning/` | 기능, 화면, 아키텍처, 데이터, API, IaC, 연동, 비기능, 보안, 테스트 기획 (현재 기준 설계) |
| `02_plan/<section>/` | 작업 단위 실행 계획 (범위, 가정, 완료 기준, 체크리스트, 검증). 번호순 작업 목록은 `02_plan/README.md` |
| `03_build/` | 작업 단위 구현 기록 (**작업이 끝난 시점** 기준. 지금 상태는 `01_planning`) |
| `04_verify/` | 작업 단위 검증 근거, 회귀 범위, 남은 위험 |
| `05_operate/` | 배포 후 런북과 운영 상태 (배포가 일어난 경우에만 기록) |
| `99_toolchain/` | 문서 생성과 검증 자동화 도구 |

세부 위치는 `.claude/skills/sdd/references/section-map.md`를 참고한다.

## 문서 체계 (R-047)

### 문서의 성격: 현재 기준과 작업 기록
| 성격 | 문서 | 고치는 방식 |
|---|---|---|
| **현재 기준** (지금 시스템이 어떤가) | `01_planning/` 전체(특히 `03_architecture/runtime-architecture.md`), 요구사항 대장, `02_plan/10_test/regression_verification.md`, `04_verify/10_test/README.md`, `99_toolchain/*/README.md`, 기준 문서 `02_plan/03_architecture/00-refactoring-baseline.md`·`06-refactoring-roadmap.md` | 바뀔 때마다 고친다 |
| **작업 기록** (그 작업에서 왜·무엇을·어떻게 했나) | `02_plan`·`03_build`·`04_verify`의 `NN-<topic>.md` | 작업이 끝나면 본문을 고치지 않는다. 뒤 작업이 결과를 바꾸면 헤더에 `이후 변경` 행만 추가한다 |

작업 기록의 `03_build`는 **작업이 끝난 시점의 상태**다. 지금 상태를 알려면 `01_planning`을 보고, 작업 기록은 `이후 변경` 행을 따라가며 읽는다.

### 작업 번호
- 작업 기록은 `NN-<topic>.md` 형식이고, 같은 작업은 02_plan·03_build·04_verify에서 **같은 섹션, 같은 이름**을 쓴다.
  - 예: `02_plan/03_architecture/01-remove-redis.md`, `03_build/03_architecture/01-remove-redis.md`, `04_verify/03_architecture/01-remove-redis.md`
- `NN`은 **섹션과 상관없이 `sdd` 전체에서 하나로 세는 일련번호**다. 새 작업은 지금 가장 큰 번호 + 1을 쓴다(`02_plan/README.md` 맨 위에 다음 번호가 있다). 섹션 폴더 안의 번호 공백(예: `01_feature`의 03, 05, 11 …)은 다른 섹션이 쓴 번호라서 정상이다.
- 번호는 다시 쓰지 않는다. 기준 문서 00·06도 번호를 차지한다(헤더에 `문서 성격 | 기준 문서`).
- `NN`(작업 순번)과 `R-NNN`(요구사항 ID)은 별개다. 작업 하나에 요구사항 여러 개, 요구사항 하나에 작업 여러 개가 될 수 있다. 연결은 작업 문서 헤더의 `요구사항` 행과 대장의 "작업 문서"·"기록" 칸으로 한다.

### 섹션 고르기
작업 기록 한 벌은 **섹션 하나에만** 둔다. 작업이 **주로 바꾸는 대상**으로 고르고, 요구사항의 분류(보안·정리 등)와 달라도 된다. 여러 섹션에 걸치면 가장 많이 바뀌는 쪽 하나를 고르고, 나머지 영향은 문서 안에 적는다.

| 섹션 | 주로 바꾸는 대상 | 예 |
|---|---|---|
| `01_feature` | 사용자 기능(추가·삭제·동작 수정) | 11-remove-mail, 20-remove-remote-patch |
| `02_screen` | 화면 배치·디자인 | — |
| `03_architecture` | 구조·프레임워크·빌드, sdd 체계 같은 거버넌스 | 07-maven, 24-spring-boot, 26-sdd-doc-rules |
| `04_data` | 스키마·데이터 이전 | — |
| `05_api` | REST API 계약 | 15-remove-dwr |
| `06_iac` | 실행 환경·컨테이너·개발 도구 | 02-local-mysql-container, 25-subagents |
| `09_security` | 인증·인가·보안 설정, 취약점 | 22-csrf, 23-space-permission |
| `10_test` | 테스트·검증 도구 | 09-test-cleanup |

섹션 폴더만 보면 빠지는 작업이 생길 수 있다. 작업을 찾을 때는 `02_plan/README.md`(번호순 전체 목록)나 대장에서 시작한다.

### 작업 기록의 헤더 표
맨 위 `| 항목 | 내용 |` 표에 아래 행을 둔다.

| 행 | 02_plan | 03_build | 04_verify | 내용 |
|---|---|---|---|---|
| 요구사항 | 필수 | 필수 | 필수 | `R-NNN` (여럿이면 쉼표) |
| 상태 | 필수 | — | — | 접수·확정·진행·완료(대장과 같은 말). 첫 단어로 판정한다 |
| 선행 작업 | 선택 | 선택 | — | 이 작업이 이어받는 앞 작업 |
| 이후 변경 | 해당 시 | 해당 시 | — | 뒤 작업이 이 작업의 결과를 바꿨을 때. 02_plan과 03_build에 같은 내용 |
| 구현 기록·검증 기록 / 계획·검증 | 필수 | 필수 | 필수 | 짝 문서 경로 |

### 이후 변경 행
- 뒤 작업 **N**이 앞 작업 **M**의 결과(코드·설정·동작)를 바꾸면, N을 끝낼 때 M의 02_plan·03_build 헤더에 행을 추가한다. 이미 있으면 뒤에 덧붙인다.
  - 형식: `| 이후 변경 | `22-csrf`(`/api/**` CSRF 토큰), `23-space-permission`(공간 권한 검사) |`
- M의 본문은 고치지 않는다. 바뀐 내용은 N의 문서와 `01_planning`에 있다.
- 기준선 숫자만 늘어난 것(테스트 건수 등)은 결과를 바꾼 것이 아니라서 적지 않는다.
- 계획을 쓸 때 "같은 영역을 다룬 이전 작업"을 찾고, 그 작업의 결과를 바꾸는지 본다.

### 작업 목록과 규칙 검사
- `02_plan/README.md`는 `99_toolchain/tasks/build_index.py`가 만드는 번호순 작업 목록이다. 직접 고치지 않는다.
- 작업 문서를 만들거나 헤더를 고치면 목록을 다시 만들고, 커밋 전에 `--check`로 규칙(번호 중복, 섹션·이름 일치, 헤더 행, 완료 작업의 짝 문서, 이후 변경 일치, 목록이 최신인지)을 검사한다. 명령은 `99_toolchain/tasks/README.md`.

## 요구사항
- 모든 요구사항은 **`01_planning/01_feature/requirements.md`**(요구사항 대장)에 `R-NNN`으로 등록한다. 진행·예정, 완료, 보류·폐기와 변경 이력이 한 문서에 있다. 끝난 요구사항도 지우지 않는다.
- 작업 문서(02_plan·03_build·04_verify)의 헤더 표에 `요구사항 | R-NNN`을 적는다.

## 현재 환경 메모 (2026-11-25)
- **지금 위치**: 9단계(나머지 화면 React 전환, JSP 제거) **완료(2026-11-26)**. 이어서 헤더·메뉴·로그인 화면을 옛 JSP 화면 구조로 맞춤(50, R-052). 10단계(시크릿 분리·운영 이미지, 51) 완료. 11단계는 쓰지 않는 테이블 삭제(52) 완료, MySQL 8 전환은 나중에 검토. 9-1 위키 나머지(34) 완료, 9-2 공간(35 공간 보기·36 공간 관리·38 게시판, 37은 commons-io 버그 수정) 완료, 9-3 사용자(39 대시보드·40 내 정보·41 로그인·가입) 완료, 9-4 관리자는 42 기반·콘텐츠 완료(43·44는 R-051 본인 위키 삭제 완료), 45 회원·그룹·46 시스템 완료(9-4 끝), 9-5 완료(47 옛 위키 화면·파서 제거, 48 JSP·SiteMesh·jQuery 제거, 49 실행형 WAR 유지·webapp 정리) → 9-5 JSP·옛 태그 파서 제거. 끝난 작업은 작업 목록 `02_plan/README.md`(00~55), 요구사항별 상태는 요구사항 대장
- 배포 환경(DEV/PROD)이 아직 없다. 로컬에서 리팩토링하는 단계이며, 나중에 Docker로 운영하는 것이 목표다.
- 사내 내부망 전용이다. **메일 기능은 없고**(R-033), 가입한 계정은 관리자가 승인한다. 로그인은 자체 ID/PW이며 나중에 다른 프로젝트의 계정과 연동한다(R-034, R-035).
- 빌드는 Maven(`pom.xml`)이다. 로컬에 JDK·Maven이 없어도 앱 컨테이너 이미지(Tomcat 9 + JDK 11 + Maven)로 빌드·테스트·기동한다. 방법은 `04_verify/10_test/README.md`를 참고한다.
- 앱은 Spring Boot 2.7.18 실행형 WAR다(5단계 완료, 2026-11-24). 앱 컨테이너가 빌드한 WAR를 `java -jar`로 실행하고, 설정은 `application.yml`과 환경 변수, 업로드 파일은 볼륨 `app-data`에 둔다. 기동 확인은 로그 `Started TasWikiApplication`과 `/actuator/health`.
- 로컬 DB와 앱은 `docker compose --profile app up -d`로 띄운다. 개발 계정은 `admin@taswiki.local` / `user@taswiki.local`, 비밀번호 `taswiki1234`이다. 자세한 내용은 `01_planning/06_iac/local-dev-environment.md`를 참고한다.
- 웹 인스톨러는 없다(R-023). 스키마는 Flyway가 앱 기동 때 적용하고(5단계, 지금 V6), 관리자는 앱이 시작될 때 환경 변수로 만든다(`01_planning/04_data/schema-management.md`).
- 단위 테스트는 `mvn test`로 돌린다(`04_verify/10_test/README.md` B4, 2026-11-25 기준선 자바 125건·화면 74건·실패 0). `99_toolchain`에 화면 확인(`browser/`, Docker의 Playwright 스크립트: join·main·rest·account·react·markdown·lists·spaces·spacemanage·board·dashboard·myinfo), 공간 권한 행렬(`permission/`, curl), 마크다운 위키 API 확인(`markdown/`), 위키 목록 확인(`wikilist/`), 옛 문서 변환기(`converter/`), 작업 목록 생성·검사(`tasks/`), 대시보드 갱신 절차(`dashboard/`)가 있다. 정해진 화면 정합 묶음(exactness suite)은 아직 없다. 개발 중 화면 확인·라이브러리 문서 조회용 MCP(Playwright·Context7, `.mcp.json`, R-048)는 진단용이고 검증 증거가 아니다.
- **리팩토링 기준선**: `02_plan/03_architecture/00-refactoring-baseline.md`. 현재 상태와 남은 기술 부채가 정리되어 있다.
- **리팩토링 로드맵 (개정)**: `02_plan/03_architecture/06-refactoring-roadmap.md`. 단계 순서와 이유, Spring Boot 버전·프런트엔드(React, 2026-11-23 결정) 판단 근거, 추가 개선 항목, 단계별 미결 사항.
- 앱 컨테이너는 다시 시작할 때마다 `mvn clean package`로 새로 빌드한다(지운 클래스가 남지 않도록, 2026-11-23).
- **sdd 문서 체계**(R-047, 2026-11-24): 위 "문서 체계" 절. 작업 기록은 끝난 뒤 고치지 않고 `이후 변경` 행으로 잇는다. 작업 목록 `02_plan/README.md`와 규칙 검사 `99_toolchain/tasks/`(커밋 전 `--check`). 대시보드 갱신 이력도 같은 이유로 작업 기록(`04_verify/06_iac/12-…`)이 아니라 `99_toolchain/dashboard/README.md`에 적는다.
- **서브에이전트**(R-046, 2026-11-24): 조사 `sdd-researcher`, 규칙 리뷰 `sdd-reviewer`, 검증 실행 `sdd-verifier`(`.claude/agents/`). 보고만 하고, 위임 기준은 SKILL.md "Delegation Points".
- **다음 작업**: 5단계 5-3 Flyway(R-039).
