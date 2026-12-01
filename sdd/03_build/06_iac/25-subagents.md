# 25. 서브에이전트 도입 (조사·리뷰·검증 위임) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-046 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `26-sdd-doc-rules`(R-047) |
| 계획 | `02_plan/06_iac/25-subagents.md` |
| 검증 | `04_verify/06_iac/25-subagents.md` |
| 날짜 | 2026-11-24 |
| 이후 변경 | `61-acceptance-criteria-ids`(리뷰 에이전트 AC 내용 점검, 검증 에이전트 AC별 보고), `62-context-pack`(리뷰 점검표를 컨텍스트 팩 규칙 ID로, 조사 에이전트가 컨텍스트 팩을 읽음) |

## 결과 요약
SDD 흐름 중 결과만 필요한 세 단계를 맡는 서브에이전트를 `.claude/agents/`에 정의하고, SKILL.md와 CLAUDE.md에 언제 누구에게 맡기는지(위임 지점)를 적었다. 세 에이전트는 보고만 하고, 계획·구현·sdd 기록·커밋은 메인 세션이 한다. 앱 코드는 바꾸지 않았다.

## 변경
| 파일 | 내용 |
|---|---|
| `.claude/agents/sdd-researcher.md` (새 파일) | 영향 범위 조사. 참조 검색(`src/test` 필수, 문자열 경로·매퍼 ID 포함), Controller → Service → DAO → 매퍼 추적과 R-043·R-040·R-036 연관, 회귀 ID 후보, 같은 영역의 이전 작업과 `이후 변경` 판단 근거(R-047에서 스크립트가 알 수 없는 부분). 도구 Read·Grep·Glob·Bash(읽기 명령만), 모델 sonnet |
| `.claude/agents/sdd-reviewer.md` (새 파일) | 규칙 리뷰. CLAUDE.md "꼭 지킬 것" 11개 항목 + sdd 문서 체계(`build_index.py --check`, 끝난 작업 기록 본문 불변, `이후 변경` 행, `01_planning` 갱신, 대장)를 규칙별로 대조. 표에 없는 새 규칙도 점검. 결과는 통과·위반(확실·의심)·해당 없음·확인 못 함. 도구 Read·Grep·Glob·Bash(git 읽기와 `--check`만), 모델 sonnet |
| `.claude/agents/sdd-verifier.md` (새 파일) | 검증 실행. 명령과 판정은 `04_verify/10_test/README.md`·toolchain README에서 가져온다(정의에 복제하지 않음). 순서 B1 → B4 → B2 → B3 → F → DB 변경 도구, 앞 단계가 실패하면 중단, DB를 바꾸는 도구는 백업·복원과 복원 확인, `MSYS_NO_PATHCONV` 사용 구분, 판정 줄 원문 보고. 도구 Bash·Read·Grep·Glob, 모델 sonnet |
| `.claude/skills/sdd/SKILL.md` | "Delegation Points (this repo, R-046)" 절: 단계별 담당 표, 넘겨줄 입력, 판정 줄 원문만 증거로 쓰는 규칙, 작은 작업은 위임하지 않음, 병렬 구현 금지 |
| `CLAUDE.md` "작업 방식" | 서브에이전트 한 줄(역할, 보고만 함, 검증은 하나씩, 증거 규칙) |
| `sdd/02_plan/README.md` | `build_index.py`로 다시 만듦(25번 상태) |

## 설계 판단
- 규칙 원문은 정의 파일에 복사하지 않고 실행할 때 CLAUDE.md·`sdd/README.md`·검증 문서를 읽게 했다. 정의 파일에는 확인 방법만 둔다. 규칙이나 명령이 바뀌어도 정의를 고치지 않아도 된다.
- 검증 에이전트는 개발 환경이 하나(MySQL `glider`, :8080, 볼륨)라서 동시에 하나만 부른다. 리뷰·조사는 읽기 전용이라 동시에 불러도 된다.
- verifier 모델은 시험에서 sonnet으로 판정 줄을 정확히 옮겼고, 경로 변환 실패를 스스로 알아채 다시 실행했다. 가벼운 모델로 낮추지 않고 sonnet으로 둔다.
- 앞 작업의 결과를 바꾸지 않아서 `이후 변경` 행을 추가할 곳은 없다(`26-sdd-doc-rules`가 고친 SKILL.md·CLAUDE.md에 절과 줄을 덧붙였을 뿐이고, 26보다 번호가 작아 규칙상 26에 적을 수도 없다).
- 런타임 아키텍처는 바뀌지 않아 `runtime-architecture.md`는 고치지 않았다.
