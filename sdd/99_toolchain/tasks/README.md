# 작업 목록과 sdd 규칙 검사

작업 기록(`02_plan`·`03_build`·`04_verify`의 `NN-<topic>.md`)에서 번호순 작업 목록 `sdd/02_plan/README.md`를 만들고, `sdd/README.md` "문서 체계"의 규칙을 검사한다(R-047).

| 파일 | 내용 |
|---|---|
| `build_index.py` | 목록 생성과 규칙 검사(표준 라이브러리만 사용) |
| `test_build_index.py` | `build_index.py`의 단위 테스트(R-059, `unittest`, 임시 sdd 트리). 검사 규칙을 바꾸면 함께 고치고 돌린다 |

## 실행 (저장소 루트, 로컬에 Python이 없어도 된다)
```bash
# Git Bash
export MSYS_NO_PATHCONV=1
docker run --rm -v "$(pwd -W)":/repo -w /repo python:3-alpine python sdd/99_toolchain/tasks/build_index.py          # 목록을 다시 만든다
docker run --rm -v "$(pwd -W)":/repo -w /repo python:3-alpine python sdd/99_toolchain/tasks/build_index.py --check  # 검사만 (커밋 전)
docker run --rm -v "$(pwd -W)":/repo -w /repo python:3-alpine python sdd/99_toolchain/tasks/test_build_index.py -v  # 검사 도구의 단위 테스트
```
PowerShell·Mac·Linux에서는 `-v "${PWD}":/repo`(PowerShell) 또는 `-v "$(pwd)":/repo`를 쓴다.

출력 마지막 줄이 `OK`이고 exit 0이면 통과다. 위반이 있으면 `규칙 위반: …` 줄과 함께 exit 1.

## 언제 돌리나
- 작업 문서를 새로 만들었을 때, 헤더(`요구사항`·`상태`·`이후 변경`)를 고쳤을 때: 목록을 다시 만든다
- 커밋 전: `--check`

## 검사하는 규칙
| 규칙 | 위반 예 |
|---|---|
| 번호 하나에 작업 하나 | `27-a`와 `27-b`가 함께 있음 |
| 같은 작업은 세 폴더에서 같은 섹션 | `02_plan/09_security/27-x.md`와 `03_build/01_feature/27-x.md` |
| 03_build·04_verify에는 짝인 02_plan이 있음 | 02_plan 없이 `03_build/.../27-x.md`만 있음 |
| 헤더에 `요구사항`(R-NNN) 행, 02_plan에는 `상태` 행 | 헤더 표에 요구사항이 없음 |
| `상태`가 완료면 03_build·04_verify가 있음 | 완료인데 검증 기록이 없음 |
| `이후 변경`이 02_plan과 03_build에서 같음, 가리키는 작업이 있고 번호가 더 큼 | 02_plan에만 적음 |
| 기준 문서(`문서 성격 | 기준 문서`)는 02_plan에만 있음 | — |
| `02_plan/README.md`가 최신 | 문서를 고치고 목록을 다시 만들지 않음 |
| (61번부터, R-059) 02_plan `## 완료 기준`에 AC 표가 있고 행이 하나 이상 | 완료 기준이 글머리표뿐 |
| AC ID가 `R-NNN-ACn` 형식, 그 요구사항이 헤더 `요구사항`에 있음, 수용조건이 비어 있지 않음 | `AC1`, 헤더는 R-059인데 `R-060-AC1` |
| 같은 AC ID는 한 번만 정의(작업 안·작업 사이) | 61과 62가 모두 `R-059-AC1`을 정의 |
| 04_verify가 있으면 `## AC 판정` 표가 02_plan의 AC와 하나씩 맞음 | AC가 빠지거나 계획에 없는 AC를 판정 |
| 판정이 `통과`·`실패`·`미구현`·`제외` 중 하나, 증거가 비어 있지 않음 | 판정 `OK`, 증거 `—` |
| 완료 작업에 `실패`·`미구현`이 없음 | 상태 완료인데 `R-059-AC3 \| 미구현` |

스크립트가 알 수 없는 것: 뒤 작업이 앞 작업의 결과를 **실제로** 바꿨는지(이후 변경을 빠뜨린 것), AC 문장이 판정할 수 있게 쓰였는지, 증거가 그 AC를 정말 뒷받침하는지. 계획·리뷰 때 사람과 리뷰 에이전트가 판단한다.

## 형식에 기대는 부분
헤더 표는 첫 `## ` 절 전에 있는 `| 행 이름 | 값 |` 줄을 읽는다. 상태는 첫 단어로 판정한다(`완료 (2026-11-23)` → 완료). 제목은 첫 줄 `# NN. 제목 — 실행 계획`에서 가져온다. AC 표는 `## 완료 기준`(02_plan)·`## AC 판정`(04_verify)으로 시작하는 절 안에서 첫 칸 제목이 `AC`인 첫 표를 읽는다. 칸 안의 `|`는 `\|`로 쓴다. 이 형식을 바꾸면 스크립트와 `test_build_index.py`도 함께 고친다.

AC 검사를 시작하는 번호는 스크립트의 `AC_FROM`(61)이다.
