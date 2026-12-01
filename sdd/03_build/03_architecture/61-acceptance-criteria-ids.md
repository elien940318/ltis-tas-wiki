# 61. 수용조건(AC) ID와 AC별 판정 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-059 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `26-sdd-doc-rules`, `25-subagents` |
| 계획 | `02_plan/03_architecture/61-acceptance-criteria-ids.md` |
| 검증 기록 | `04_verify/03_architecture/61-acceptance-criteria-ids.md` |
| 작성일 | 2026-12-01 |

## 결과 요약
- 61번 작업부터 02_plan `## 완료 기준`의 수용조건마다 `R-NNN-ACn` ID를 붙인다. 04_verify `## AC 판정`에 AC마다 판정(`통과`·`실패`·`미구현`·`제외`)과 증거를 적는다.
- `build_index.py --check`가 AC 표의 형식·요구사항·중복·판정 짝·완료 작업의 미해결 판정을 검사한다. 작업 목록에 `AC` 열이 생겼다.
- 이 작업이 새 규칙을 처음 쓴다(`R-059-AC1`~`AC7`).
- 앱 코드는 바꾸지 않았다.

## 바뀐 파일
- `sdd/99_toolchain/tasks/build_index.py`
  - 상수: `AC_FROM = 61`, `AC_ID`(`^(R-\d{3})-AC[1-9]\d*$`), `VERDICTS`.
  - `ac_table(text, section)`: `## <section>` 절 안에서 첫 칸 제목이 `AC`인 첫 표의 행을 읽는다. `split_row`는 칸 안의 `\|`를 나누지 않는다.
  - `collect(sdd=SDD)`: sdd 경로를 인자로 받아 테스트에서 임시 트리를 쓸 수 있다. 02_plan·04_verify 문서마다 `ac`(행 목록 또는 None)를 담는다.
  - `check_ac`가 아래를 검사한다.
    - 계획에 AC가 없음, 형식, 요구사항이 헤더에 없음(`req_set`이 `R-010~R-035`를 펼친다), 수용조건이 빔
    - 작업 안 중복, 작업 사이 중복(`owners`)
    - 판정 표 없음, 빠진 AC·남는 AC·두 번 판정
    - 판정 값, 증거가 빔, 완료인데 `실패`·`미구현`
  - `render`: `AC` 열을 `상태` 뒤에 넣는다(`ac_summary`: `통과 n/m[, 제외 k]` / `m개` / `—`). 머리말에 AC 열 설명을 한 줄 넣었다.
- `sdd/99_toolchain/tasks/test_build_index.py`(새 파일): `unittest` 18건, AC마다 테스트 이름에 `ac1`~`ac5`가 붙는다. 임시 sdd 트리를 만들어 `collect`·`check`·`render`를 부른다.
- `sdd/02_plan/README.md`: 다시 만들었다(AC 열, 61 추가).

## 규칙 문서
- `sdd/README.md`
  - 문서 체계에 "수용조건(AC) ID" 절을 넣었다(ID, 쓰는 법, 02_plan·04_verify 표 예시, 판정 값, 코드 쪽 추적 권장, 60번까지는 붙이지 않음).
  - 폴더 표, 작업 목록과 규칙 검사 절, 현재 환경 메모를 고쳤다.
- `.claude/skills/sdd/SKILL.md`: 계획(acceptance criteria 표), 검증(`## AC 판정`), Delegation(검증 에이전트에 AC 목록을 넘김), Output Standard.
- `CLAUDE.md` "작업 방식": AC 규칙 한 줄.
- `.claude/skills/sdd/references/section-map.md`: AC 한 줄.
- `sdd/99_toolchain/tasks/README.md`: 파일 표, 단위 테스트 명령, 검사 규칙 6행, 스크립트가 알 수 없는 것(AC 문장의 질, 증거의 적합성), 형식에 기대는 부분, `AC_FROM`.
- `.claude/agents/sdd-reviewer.md`: sdd 점검에 AC 내용 점검(판정할 수 있는 문장, 정상·경계·예외, 다시 실행할 수 있는 확인 방법, 범위의 빈틈, 증거의 적합성, 제외 사유)을 넣었다.
- `.claude/agents/sdd-verifier.md`: 입력에 AC 목록, 보고서에 "AC별 결과" 표를 넣었다. 판정은 메인 세션이 정한다.
- 요구사항 대장: 0장 기록 방법 6번(AC는 대장에 옮겨 적지 않음), R-059 등록·완료, 변경 이력.

## 앞 작업 이후 변경
- `26-sdd-doc-rules`·`25-subagents`의 02_plan·03_build 헤더에 `이후 변경` 행을 넣었다. 본문은 고치지 않았다.

## 커밋하지 않은 것
- `.claude/skills/sdd/references/MAIPD.pptx`(회사 자료, 표지에 CONFIDENTIAL). 작업 트리에만 있다.
