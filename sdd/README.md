# SDD (Spec-Driven Delivery)

이 저장소의 설계, 계획, 구현, 검증, 운영 기록은 모두 `sdd/` 아래에 둔다. 별도의 `docs/` 트리는 만들지 않는다.
작업 흐름은 `.claude/skills/sdd/SKILL.md`를 따른다.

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

## 현재 환경 메모 (2026-11-22)
- 배포 환경(DEV/PROD)이 아직 없다. 로컬에서 리팩토링하는 단계이며, 나중에 Docker로 운영하는 것이 목표다.
- 빌드 도구가 없다(Eclipse 프로젝트). 로컬에 JDK가 없을 때는 `tomcat:7-jdk8` 컨테이너로 컴파일하고 기동해서 확인한다. 방법은 `04_verify/10_test/README.md`를 참고한다.
- 로컬 DB와 앱은 `docker compose --profile app up -d`로 띄운다. 개발 계정은 `admin@taswiki.local` / `user@taswiki.local`, 비밀번호 `taswiki1234`이다. 자세한 내용은 `01_planning/06_iac/local-dev-environment.md`를 참고한다.
- 자동화 테스트 묶음(Playwright 등)과 `99_toolchain`의 도구는 아직 없다. 단위 테스트(JUnit)는 컨테이너로 돌릴 수 있다(`04_verify/10_test/README.md` B4, 기준선 30건 중 기존 실패 6건).
- **리팩토링 기준선**: `02_plan/03_architecture/00-refactoring-baseline.md`. 현재 상태와 남은 기술 부채가 정리되어 있다.
- **리팩토링 로드맵 (개정)**: `02_plan/03_architecture/06-refactoring-roadmap.md`. 단계 순서와 이유, Spring Boot 버전·프런트엔드(Vue 3) 판단 근거, 추가 개선 항목, 단계별 미결 사항.
