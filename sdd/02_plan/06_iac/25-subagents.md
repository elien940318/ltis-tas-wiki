# 25. 서브에이전트 도입 (조사·리뷰·검증 위임) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-046 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 단계 밖(개발환경). **사용자 결정(2026-11-24): 다음 작업에서 5단계 5-3(Flyway)보다 먼저 한다** |
| 상태 | 완료 (2026-11-24) |
| 선행 작업 | `26-sdd-doc-rules`(R-047: 리뷰·조사 에이전트가 이 문서 체계를 기준으로 삼는다) |
| 작성일 | 2026-11-24 |
| 이후 변경 | `61-acceptance-criteria-ids`(리뷰 에이전트 AC 내용 점검, 검증 에이전트 AC별 보고), `62-context-pack`(리뷰 점검표를 컨텍스트 팩 규칙 ID로, 조사 에이전트가 컨텍스트 팩을 읽음) |
| 구현 기록 | `03_build/06_iac/25-subagents.md` |
| 검증 기록 | `04_verify/06_iac/25-subagents.md` |

## 배경
SDD 흐름(01_planning → 02_plan → 구현 → 03_build → 04_verify → 커밋)을 세션 하나가 모두 처리한다. 그래서 조사 결과, Maven·기동 로그, curl 시나리오, 권한 행렬(38건), Playwright 출력이 한 컨텍스트에 쌓인다. 5단계 같은 큰 작업에서는 컨텍스트가 압축되고, CLAUDE.md "꼭 지킬 것"을 지켰는지 점검하는 일도 기억에 기댄다.
지금 `.claude/`에는 `skills/sdd`만 있다(`skills/sdd/agents/openai.yaml`은 Codex용 메타데이터일 뿐 서브에이전트 정의가 아니다).

## 분석: 이 프로젝트의 제약
| 제약 | 근거 | 영향 |
|---|---|---|
| 개발 환경이 하나뿐 | docker compose 한 벌(MySQL `glider`, :8080, 볼륨 `app-data`·`m2-cache`) | 검증을 병렬로 돌릴 수 없다. worktree로 나눠도 DB·포트·볼륨은 같다 |
| 검증 도구가 개발 DB를 바꿈 | F14, `99_toolchain/permission/all.sh`, `99_toolchain/browser/run.sh` | 검증은 한 번에 하나만 돌리고, 백업·복원은 한 에이전트가 맡는다 |
| 단계마다 사용자 결정이 필요 | 로드맵 7장 "미결 사항", 대장의 "결정할 것" | 서브에이전트는 사용자에게 묻지 못한다 → 기획·계획은 메인 세션이 한다 |
| 규칙이 구체적 | CLAUDE.md "꼭 지킬 것" | 규칙과 하나씩 대조할 수 있다 → 리뷰 에이전트가 하기 좋다 |
| 출력이 큼 | Maven·기동 로그, 권한 행렬, Playwright | 요약만 받아도 메인 컨텍스트가 크게 준다 |
| 작업 흐름이 순차적 | 02/03/04 같은 파일 이름, R-NNN 대장 | 구현을 나누면 문서가 서로 어긋난다 → 구현은 메인 세션이 한다 |

## 위임 판단
| 단계 | 담당 |
|---|---|
| 기획 확인·미결 사항 확인·R-NNN 등록 | 메인 |
| 영향 범위 조사 | `sdd-researcher` |
| 02_plan 작성, 구현 | 메인 |
| 규칙 리뷰 | `sdd-reviewer` |
| 검증 실행 | `sdd-verifier` (한 번에 하나) |
| 03_build·04_verify·대장 갱신, 커밋·푸시 | 메인 |

도입하지 않는 것: 병렬 구현 에이전트, 문서 작성 에이전트, 계획 에이전트(02_plan과 겹친다).
세 에이전트는 **보고만 한다.** 결정·수정·sdd 문서 작성은 하지 않는다.

## 에이전트별 상세 (정의 파일 본문의 기준)
**sdd-researcher** (02_plan 작성 전, 도구: Read·Grep·Glob·읽기 전용 Bash)
- 입력: R-NNN, 대상 심볼·URL·설정 키·컬럼, 변경 종류(삭제·시그니처·동작)
- 할 일: ① 참조 검색. 범위는 `src/main`·`src/test`·`docker`·`pom.xml`·spring XML·매퍼 XML·JSP·JS, 문자열 경로와 쿼리 ID도 포함한다 ② Controller → Service → DAO → 매퍼 순으로 따라가며 공간 데이터(R-043)·트랜잭션(R-040)·보안 경로(R-036)와 엮이는지 표시 ③ `10_test/regression_verification.md`에서 회귀 ID 후보와 이유 ④ 같은 영역을 다룬 이전 sdd 작업 문서(`02_plan/README.md` 작업 목록과 대장에서 찾는다)와, 이번 작업이 그 결과(코드·설정·동작)를 바꾸는지 판단한 근거 → 메인이 `이후 변경` 행을 붙일지 정한다(R-047, 스크립트가 알 수 없는 부분)
- 출력: 참조 표(파일:줄), 회귀 ID 후보, 확인하지 못한 곳(리플렉션·동적 문자열). 금지: 수정, 결정, 앱·DB 명령

**sdd-reviewer** (구현 후·검증 전, 도구: Read·Grep·Glob·읽기 Bash(`git diff`·`git show`·`git ls-files --eol`))
- 입력: R-NNN, diff 기준(작업 트리 또는 커밋 범위), 02_plan 경로
- 할 일: CLAUDE.md "꼭 지킬 것"을 규칙마다 diff와 대조한다.
  - 줄바꿈 변경
  - tx `try/finally` + `rollbackIfActive`, 새 코드는 `@Transactional`
  - 보안 XML의 새 허용 규칙과 순서, 업로드 경로(`/resource/real`·`/resource/temp`)가 열리지 않았는지
  - 상태를 바꾸는 GET, 업로드 방식(jquery.form)
  - `SpacePermissionService` 호출, 요청 값의 `spaceIdx`·회원 번호를 믿지 않는지
  - `/api/**`가 회원 번호를 요청 값으로 받지 않는지, 도메인 객체를 그대로 응답하지 않는지
  - JSP 이스케이프(`fn:escapeXml`·`gf:js`·`escapeHtml`)
  - `getRealPath`, 새 Filter 빈의 자동 등록
  - HashMap 결과 쿼리의 파생 테이블 별칭
  - 시크릿·메일 코드가 새로 들어오지 않았는지
  - sdd 문서 체계(`sdd/README.md` "문서 체계", R-047): `build_index.py --check` 통과(목록 최신, 번호·섹션·헤더·짝 문서), 끝난 작업 기록의 본문을 고치지 않았는지(헤더 `이후 변경` 행 추가만 허용), 앞 작업의 결과를 바꿨으면 그 작업의 02_plan·03_build에 `이후 변경` 행이 같게 들어갔는지, 지금 상태가 바뀌었으면 `01_planning`이 갱신됐는지, `docs/`가 없는지
- 출력: 규칙마다 통과 / 위반(파일:줄, 확실·의심) / 해당 없음. 금지: 수정

**sdd-verifier** (리뷰 통과 후·한 번에 하나, 도구: Bash·Read)
- 입력: R-NNN, 02_plan의 회귀 ID 목록, 기준선(B4 33건 등)
- 할 일: B1(exit 코드) → B4(기준선과 비교) → B2(`Started TasWikiApplication`이 늘었는지, health UP, ERROR 없음) → B3(계획에 적은 grep 0건) → F 시나리오(`04_verify/10_test/README.md`) → DB를 바꾸는 도구는 백업 → 실행 → 복원하고 복원 여부도 보고한다. 명령은 문서를 읽고 따른다(정의 파일에 명령을 복사하지 않는다. 문서가 바뀌어도 따라가도록)
- 출력: 항목마다 실행한 명령, 판정 줄 원문(예: `Tests run: 33, Failures: 0, Errors: 0, Skipped: 0`, `OK 38`), 통과·실패, 실패하면 로그 일부, 실행하지 못한 항목과 이유. 금지: 수정, 판정 줄 없이 "통과"라고 쓰는 것. 메인은 판정 줄 원문만 04_verify의 증거로 쓴다

공통: 보고는 한국어. 규칙 원문은 정의 파일에 복사하지 않고 실행할 때 CLAUDE.md·`sdd/README.md`·검증 문서를 읽게 한다(규칙이 바뀌어도 따라가도록). 정의 파일에는 확인 방법만 적는다. 모델은 researcher·reviewer `sonnet`, verifier는 시험 실행 결과를 보고 `haiku`와 `sonnet` 중에 정한다.

## 완료 기준
- `.claude/agents/sdd-researcher.md`, `sdd-reviewer.md`, `sdd-verifier.md`가 있고 세션에서 불러진다
- `.claude/skills/sdd/SKILL.md`에 "위임 지점" 절이 있다(위 표, 넘겨줄 입력, 작은 작업에는 위임하지 않는 기준, 판정 줄 원문이 없는 보고는 증거로 쓰지 않는 규칙)
- `CLAUDE.md` "작업 방식"에 한 줄
- 시험 실행 결과가 04_verify에 있다

## 실행 체크리스트
- [x] 분석·설계, R-046 등록 (2026-11-24)
- [x] 에이전트 정의 3개 작성
- [x] SKILL.md·CLAUDE.md 연결
- [x] 시험 실행: reviewer는 이미 검증한 커밋 `9902d12`(Boot 전환)로, researcher는 `TransactionUtil.rollbackIfActive` 참조 조사(직접 grep한 결과와 대조, `src/test` 포함 여부), verifier는 B1·B4(`Tests run: 33, Failures: 0` 원문 보고 여부, 메인에서 같은 명령으로 대조)
- [x] 03_build·04_verify 작성, 대장 완료 처리, 커밋·푸시

## 회귀 범위
앱 코드를 바꾸지 않는다. B1·B4만 확인한다(verifier 시험 실행과 겸한다). 런타임 아키텍처가 바뀌지 않으므로 `runtime-architecture.md`는 고치지 않는다. 배포하지 않는다.

## 남는 위험
- 서브에이전트는 맥락 없이 시작한다 → 프롬프트에 R-NNN, 작업 문서 경로, 변경 파일을 꼭 넘긴다
- 보고를 그대로 믿으면 "검증 증거 없이 완료하지 않는다" 규칙을 어길 수 있다 → 판정 줄 원문이 없는 보고는 증거로 쓰지 않는다
- 비용 → 문서 한 줄 수정 같은 작은 작업에는 위임하지 않는다
