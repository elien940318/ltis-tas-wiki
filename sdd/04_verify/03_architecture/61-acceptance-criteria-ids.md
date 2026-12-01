# 61. 수용조건(AC) ID와 AC별 판정 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-059 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/61-acceptance-criteria-ids.md` |
| 구현 | `03_build/03_architecture/61-acceptance-criteria-ids.md` |
| 환경 | 로컬(Windows 11, Docker `python:3-alpine`). **배포하지 않음** |
| 날짜 | 2026-12-01 |

## 회귀 범위
- 계획을 따랐다. 앱 코드·설정을 바꾸지 않아 B1·B2·B4는 돌리지 않았다.
- 검사 도구의 단위 테스트(T1)와 저장소 전체 `--check`(T2)를 돌렸다. 끝난 기록의 변경 범위(T3)와 규칙 반영(T4)을 확인했다.
- DB를 쓰지 않는다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| T1 | `python sdd/99_toolchain/tasks/test_build_index.py -v` | `Ran 18 tests in 0.094s`, `OK` (테스트 이름별 결과는 아래) |
| T2 | `python sdd/99_toolchain/tasks/build_index.py --check` (61을 완료로 바꾸고 이 문서를 쓴 뒤) | `작업 62개, 다음 번호 62`, `OK`, exit 0 |
| T3 | `git diff -U0`로 끝난 작업 기록(25·26의 02_plan·03_build) 확인 | 추가된 줄은 `+\| 이후 변경 \| `61-acceptance-criteria-ids`(…) \|` 4줄뿐, 지운 줄 0 |
| T4 | `grep -l 'R-059'`로 규칙 문서 8개 확인 | `CLAUDE.md`, `sdd/README.md`, `.claude/skills/sdd/SKILL.md`, `.claude/skills/sdd/references/section-map.md`, `sdd/99_toolchain/tasks/README.md`, `.claude/agents/sdd-reviewer.md`, `.claude/agents/sdd-verifier.md`, `sdd/01_planning/01_feature/requirements.md` 모두 나옴 |

T1 원문(판정 줄)
```
test_ac1_before_61_not_checked ... ok
test_ac1_empty_ac_table ... ok
test_ac1_plan_without_ac_from_61 ... ok
test_ac1_valid_plan ... ok
test_ac2_bad_format ... ok
test_ac2_duplicate_across_tasks ... ok
test_ac2_duplicate_in_task ... ok
test_ac2_empty_criterion ... ok
test_ac2_requirement_not_in_header ... ok
test_ac2_requirement_range_in_header ... ok
test_ac3_bad_verdict_and_empty_evidence ... ok
test_ac3_escaped_pipe_in_evidence ... ok
test_ac3_missing_and_extra ... ok
test_ac3_verify_without_table ... ok
test_ac4_done_all_pass_or_excluded ... ok
test_ac4_done_with_open_verdict ... ok
test_ac4_in_progress_with_open_verdict ... ok
test_ac5_index_column ... ok
Ran 18 tests in 0.094s
OK
```

작업 목록에서 61 행(판정 뒤): `| 61 | 03_architecture | 수용조건(AC) ID와 AC별 판정 | R-059 | 완료 | 통과 7/7 |`. 60 행의 AC 칸은 `—`다.

## AC 판정
| AC | 판정 | 증거 |
|---|---|---|
| R-059-AC1 | 통과 | T1 `test_ac1_plan_without_ac_from_61`·`test_ac1_empty_ac_table`·`test_ac1_before_61_not_checked`·`test_ac1_valid_plan ... ok` |
| R-059-AC2 | 통과 | T1 `test_ac2_bad_format`(`AC1`·`R-100-AC0`·`R-100-ac1`·`R-10-AC1`)·`requirement_not_in_header`·`requirement_range_in_header`·`duplicate_in_task`·`duplicate_across_tasks`·`empty_criterion ... ok` |
| R-059-AC3 | 통과 | T1 `test_ac3_verify_without_table`·`missing_and_extra`·`bad_verdict_and_empty_evidence`·`escaped_pipe_in_evidence ... ok` |
| R-059-AC4 | 통과 | T1 `test_ac4_done_with_open_verdict`(실패·미구현)·`in_progress_with_open_verdict`·`done_all_pass_or_excluded ... ok` |
| R-059-AC5 | 통과 | T1 `test_ac5_index_column ... ok`, 생성된 목록의 61 행 `통과 7/7`, 60 행 `—` |
| R-059-AC6 | 통과 | T2 `OK` exit 0, T3 이후 변경 행 4줄 외 변경 없음 |
| R-059-AC7 | 통과 | T4 규칙 문서 8개 모두 `R-059`, 같은 규칙(ID 형식·판정 값 4개·61번부터)을 적음 |

## 남은 위험
- 검사 도구는 형식만 본다. AC 문장이 판정할 수 있게 쓰였는지, 증거가 그 AC를 정말 뒷받침하는지는 사람과 `sdd-reviewer`가 본다(리뷰 에이전트 점검 항목에 넣었다). 이 작업은 문서·도구만 바꿔 리뷰 에이전트를 부르지 않고 메인 세션이 대조했다.
- 코드 쪽 추적(테스트 이름·주석의 AC ID)은 권장이고 검사하지 않는다. 지켜지는지 보고 필요하면 검사 규칙으로 올린다.
- 진행 중인 요구사항(R-029·R-032 등)은 앞 작업에 AC가 없다. 다음 작업이 `AC1`부터 시작한다.
- 이 작업은 `MAIPD` 브랜치에 있고 `community`에 합치지 않았다. 합칠지는 사용자가 정한다.
- 배포하지 않았다.
