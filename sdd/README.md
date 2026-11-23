# SDD (Spec-Driven Delivery)

이 저장소의 설계, 계획, 구현, 검증, 운영 기록은 모두 `sdd/` 아래에 둔다. 별도의 `docs/` 트리는 만들지 않는다.
작업 흐름은 `.claude/skills/sdd/SKILL.md`를 따른다.

## 진행 현황을 보려면 (여기부터 읽는다)
| 알고 싶은 것 | 볼 곳 |
|---|---|
| 한 화면으로 보기 | **진행 현황 대시보드** https://claude.ai/artifact/K1CS8YwHHcBFDqpuViujWt (비공개, 공유받은 사람만). 아래 문서들의 스냅숏이라 갱신해야 최신이 된다. 원본과 갱신 방법은 `99_toolchain/dashboard/README.md` |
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
| `02_plan/<section>/` | 작업 단위 실행 계획 (범위, 가정, 완료 기준, 체크리스트, 검증) |
| `03_build/` | 구현 결과 요약 (현재 상태 기준) |
| `04_verify/` | 검증 근거, 회귀 범위, 남은 위험 |
| `05_operate/` | 배포 후 런북과 운영 상태 (배포가 일어난 경우에만 기록) |
| `99_toolchain/` | 문서 생성과 검증 자동화 도구 |

세부 위치는 `.claude/skills/sdd/references/section-map.md`를 참고한다.

## 파일 이름 규칙
- 작업 단위 문서는 `NN-<topic>.md` 형식을 쓴다. 같은 작업이면 02_plan, 03_build, 04_verify에서 같은 이름을 쓴다.
  - 예: `02_plan/03_architecture/01-remove-redis.md`, `03_build/03_architecture/01-remove-redis.md`, `04_verify/03_architecture/01-remove-redis.md`

## 요구사항
- 모든 요구사항은 **`01_planning/01_feature/requirements.md`**(요구사항 대장)에 `R-NNN`으로 등록한다. 진행·예정, 완료, 보류·폐기와 변경 이력이 한 문서에 있다. 끝난 요구사항도 지우지 않는다.
- 작업 문서(02_plan·03_build·04_verify)의 헤더 표에 `요구사항 | R-NNN`을 적는다.

## 현재 환경 메모 (2026-11-24)
- 배포 환경(DEV/PROD)이 아직 없다. 로컬에서 리팩토링하는 단계이며, 나중에 Docker로 운영하는 것이 목표다.
- 사내 내부망 전용이다. **메일 기능은 없고**(R-033), 가입한 계정은 관리자가 승인한다. 로그인은 자체 ID/PW이며 나중에 다른 프로젝트의 계정과 연동한다(R-034, R-035).
- 빌드는 Maven(`pom.xml`)이다. 로컬에 JDK·Maven이 없어도 앱 컨테이너 이미지(Tomcat 9 + JDK 11 + Maven)로 빌드·테스트·기동한다. 방법은 `04_verify/10_test/README.md`를 참고한다.
- 앱은 Spring Boot 2.7.18 실행형 WAR다(5단계 진행 중, 2026-11-24). 앱 컨테이너가 빌드한 WAR를 `java -jar`로 실행하고, 설정은 `application.yml`과 환경 변수, 업로드 파일은 볼륨 `app-data`에 둔다. 기동 확인은 로그 `Started TasWikiApplication`과 `/actuator/health`.
- 로컬 DB와 앱은 `docker compose --profile app up -d`로 띄운다. 개발 계정은 `admin@taswiki.local` / `user@taswiki.local`, 비밀번호 `taswiki1234`이다. 자세한 내용은 `01_planning/06_iac/local-dev-environment.md`를 참고한다.
- 웹 인스톨러는 없다(R-023). 새 DB는 SQL 파일로 만들고, 관리자는 앱이 시작될 때 환경 변수로 만든다(`01_planning/04_data/schema-management.md`). Flyway는 5단계에서 넣는다.
- 단위 테스트는 `mvn test`로 돌린다(`04_verify/10_test/README.md` B4, 기준선 33건·실패 0). `99_toolchain`에 화면 JS 확인(`browser/`, Docker의 Playwright 스크립트: join·main·rest), 공간 권한 행렬(`permission/`, curl), 대시보드 갱신 절차(`dashboard/`)가 있다. 정해진 화면 정합 묶음(exactness suite)은 아직 없다.
- **리팩토링 기준선**: `02_plan/03_architecture/00-refactoring-baseline.md`. 현재 상태와 남은 기술 부채가 정리되어 있다.
- **리팩토링 로드맵 (개정)**: `02_plan/03_architecture/06-refactoring-roadmap.md`. 단계 순서와 이유, Spring Boot 버전·프런트엔드(React, 2026-11-23 결정) 판단 근거, 추가 개선 항목, 단계별 미결 사항.
- 앱 컨테이너는 다시 시작할 때마다 `mvn clean package`로 새로 빌드한다(지운 클래스가 남지 않도록, 2026-11-23).
