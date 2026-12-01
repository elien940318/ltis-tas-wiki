# 26. sdd 문서 체계 정리 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-047 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/26-sdd-doc-rules.md` |
| 검증 | `04_verify/03_architecture/26-sdd-doc-rules.md` |
| 날짜 | 2026-11-24 |
| 이후 변경 | `61-acceptance-criteria-ids`(AC ID 규칙, `build_index.py` AC 검사·작업 목록 AC 열), `62-context-pack`(`build_index.py` 컨텍스트 팩 검사) |

## 결과 요약
폴더 구조와 파일 위치는 그대로 두고(A안), 문서 성격·번호·섹션·헤더 규칙을 `sdd/README.md`에 적었다. 기존 작업 기록에 뒤 작업으로 가는 연결(`이후 변경`)을 채우고, 번호순 작업 목록과 규칙 검사 스크립트를 더했다. 앱 코드는 바꾸지 않았다.

## 바꾼 파일
| 파일 | 변경 |
|---|---|
| `sdd/README.md` | 폴더 표의 `03_build` "현재 상태 기준" → "작업이 끝난 시점 기준(지금 상태는 `01_planning`)". "파일 이름 규칙"을 "문서 체계" 절로 바꿈: 문서 성격(현재 기준 / 작업 기록), 작업 번호(전체 일련번호, 공백은 정상, `NN`과 `R-NNN`은 별개), 섹션 고르기(주로 바꾸는 대상 하나, 섹션별 대상 표), 헤더 표 행, 이후 변경 행, 작업 목록과 검사 |
| `sdd/99_toolchain/tasks/build_index.py`(새) | 작업 기록을 읽어 `sdd/02_plan/README.md`를 만든다. `--check`는 고치지 않고 규칙만 검사한다(번호 중복, 세 폴더의 섹션 일치, 짝 02_plan 존재, 요구사항·상태 행, 완료 작업의 03·04 존재, 02·03 이후 변경 일치와 대상 존재·번호, 기준 문서는 02_plan에만, 목록 최신). 표준 라이브러리만 사용 |
| `sdd/99_toolchain/tasks/README.md`(새) | 실행 명령(Docker `python:3-alpine`), 언제 돌리는지, 검사 규칙 표, 형식에 기대는 부분 |
| `sdd/02_plan/README.md`(새, 생성 파일) | 번호순 작업 목록 27행(00~26). 다음 번호, 섹션, 제목, 요구사항, 상태, 이후 변경, 계획·구현·검증 링크 |
| 기존 작업 기록 22개 | 아래 11개 작업의 02_plan·03_build 헤더에 `이후 변경` 행 한 줄씩. 본문은 고치지 않음 |
| `02_plan/03_architecture/00-refactoring-baseline.md`, `06-refactoring-roadmap.md` | 헤더에 `문서 성격 | 기준 문서(계속 갱신한다)…` 행 |
| `.claude/skills/sdd/SKILL.md` | 2단계에 번호·섹션·헤더 규칙과 "같은 영역의 이전 작업 찾기", 4단계의 "current-state only"를 "작업 완료 시점 기준, 작업 기록은 다시 쓰지 않고 이후 변경 행"으로, 완료 기준에 `--check` |
| `.claude/skills/sdd/references/section-map.md` | 작업 기록 규칙 절과 섹션별 대상 표. `03_build`·`04_verify`를 섹션 목록 대신 `<section>/NN-<topic>.md`로(빠져 있던 `05_api`·`09_security` 포함), 생성 목록과 기준 문서 위치 |
| `CLAUDE.md` | 작업 방식: 번호·섹션 규칙, 작업 기록은 고치지 않고 이후 변경 행, 목록 생성과 커밋 전 `--check` |
| `sdd/01_planning/01_feature/requirements.md` | R-047 등록·완료, 0장 기록 방법 5번(작업 문서 칸에 여러 작업, 여러 대 여러 관계), R-046 상태에 "R-047 다음" |

## 채운 이후 변경
| 앞 작업 | 이후 변경 행 |
|---|---|
| 01-remove-redis | 03(남은 알림 기능 전체 제거) |
| 02-local-mysql-container | 07(Maven 빌드), 21(Tomcat 9·JDK 11 이미지), 24(실행형 WAR) |
| 04-vscode-run | 07(VS Code 작업·설정), 21(Java 11), 24(디버그 `TASWIKI_DEBUG` JDWP) |
| 07-maven | 21(라이브러리 버전, Tomcat 9), 24(실행형 WAR) |
| 10-security-cleanup | 11(메일 설정 화면 삭제) |
| 11-remove-mail | 14(승인할 때 기본 그룹) |
| 15-remove-dwr | 16(기본 거부), 22(`/api/**` CSRF 토큰), 23(공간 권한 검사) |
| 16-default-deny | 18(비로그인 허용 경로 축소), 20(`/service/*` 삭제) |
| 17-transaction-leak | 24(안전망 필터 등록 위치) |
| 18-guest-read-block | 20(`/service/*` 삭제) |
| 21-spring5-java11 | 22(CSRF 다시 켬), 24(Spring Boot) |

근거는 뒤 작업의 `03_build` 변경 표다(예: 21의 `Dockerfile` `tomcat:7-jdk8` → `tomcat:9.0-jdk11-temurin`, 24의 `TasWikiWebConfig` 안전망 필터, 20의 보안 설정 `/service/*` 5줄 삭제). 초기 01·02·04 `03_build`에 있던 "이후 변경" 절(07까지)은 그대로 두고 헤더 행만 더했다.

넣지 않은 것: 13(Flyway R-039는 아직), 24(진행 중), 09(테스트 기준선 숫자만 늘어남).

## 결정
- 이후 변경 행은 02_plan(작업 목록이 읽는 곳)과 03_build(현재 상태로 오해하기 쉬운 곳)에 같은 내용으로 둔다. 04_verify는 검증 시점이 문서에 드러나 있어서 두지 않는다. 둘이 어긋나면 `--check`가 잡는다.
- 이 작업의 섹션은 `03_architecture`다(sdd 체계는 거버넌스. 새 섹션 표의 기준).
- 작업 목록은 생성 파일로 커밋한다. GitHub에서 폴더를 열면 바로 보이고, 오래되면 `--check`가 잡는다.
