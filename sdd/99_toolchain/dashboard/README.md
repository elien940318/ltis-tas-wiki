# 진행 현황 대시보드

요구사항 대장과 리팩토링 로드맵을 한 화면으로 보여 주는 claude.ai 아티팩트(대시보드 유형)의 원본과 데이터 생성 도구다(R-037).

- **대시보드**: https://claude.ai/artifact/K1CS8YwHHcBFDqpuViujWt (비공개. 페이지의 Share 메뉴로 공유한 사람만 열 수 있다)
- 숫자의 원본은 저장소의 `sdd/01_planning/01_feature/requirements.md`와 `sdd/02_plan/03_architecture/06-refactoring-roadmap.md`다. 대시보드는 그 시점의 스냅숏이라 **대장을 바꾼 뒤 다시 올려야 최신이 된다.**

| 파일 | 내용 |
|---|---|
| `build_data.py` | 대장·로드맵을 읽어 `out/requirements.json`, `out/stages.json`을 만든다(표준 라이브러리만 사용) |
| `index.html` | 대시보드 페이지 원본. 아티팩트의 `files/index.html`과 같은 내용 |
| `out/` | 생성 결과. 커밋하지 않는다(`.gitignore`) |

## 갱신 순서
작업이 끝나 요구사항 대장을 고친 뒤(보통 커밋 직후) 한다. Claude에게 "대시보드 갱신해줘"라고 하면 아래를 한다.

1. 데이터 만들기 (저장소 루트, 로컬에 Python이 없어도 된다)
   ```bash
   # Git Bash
   export MSYS_NO_PATHCONV=1
   docker run --rm -v "$(pwd -W)":/repo -w /repo -e COMMIT=$(git rev-parse --short HEAD) \
     python:3-alpine python sdd/99_toolchain/dashboard/build_data.py
   ```
   PowerShell·Mac·Linux에서는 `-v "${PWD}":/repo`(PowerShell) 또는 `-v "$(pwd)":/repo`를 쓴다. 출력에 상태별 요구사항 수와 단계별 `완료/전체`가 나온다. 대장·로드맵과 맞는지 본다.
2. 아티팩트에 올리기 (claude.ai 권한이 필요해서 Claude가 한다)
   - `out/requirements.json`, `out/stages.json`을 아티팩트 자산으로 올린다(Artifact 도구 `asset: true`). 결과로 `/_blob/<id>` 주소를 받는다.
   - 데이터셋 문서 `datasets/reqs`, `datasets/stages`의 `source.url`을 새 주소로, `updated.at`을 지금 시각으로 바꾼다(ArtifactData `update`).
   - 페이지를 바꿨다면 `index.html`을 `files/index.html` 문서의 `text`로 쓴다. 페이지 편집기(연필)로 사람이 고친 내용이 있을 수 있으니, 쓰기 전에 아티팩트의 현재 페이지를 읽어 이 파일과 비교한다.
3. 아티팩트의 `data/users/me/check`, `runs`로 페이지가 제대로 그려졌는지 확인한다(페이지를 연 사람이 있을 때만 생긴다).

## 데이터 규칙 (`build_data.py`)
- **요구사항**: 대장 1장(진행·예정), 2장(완료), 3장(보류·폐기·대체) 표의 행을 그대로 옮긴다. 우선순위는 1장에만 있다(🔴 반드시, 🟠 해야 함, 🟡 여유). 상태는 첫 단어("확정 (React)" → 확정), 출처는 괄호 앞("파생(R-021)" → 파생), "결정할 것"이 `—`로 시작하면 빈 값으로 본다.
- **단계 이름**: 로드맵 4장 표의 단계 열. 앞의 `(선택)`·`(접수)`·`(검토)`와 끝의 괄호 설명은 뺀다.
- **단계 소속**: 로드맵 "진행 현황" 표의 요구사항 목록(`(추가)` 행은 바로 앞 단계에 넣는다)과 대장 1장의 "로드맵" 칸(`3, 5`면 두 단계 모두). 한 요구사항이 여러 단계에 걸치면 각 단계에 모두 센다.
- **단계 상태**: 모두 완료면 완료, 완료나 진행이 하나라도 있으면 진행, 모두 접수면 접수, 그 밖은 예정. 진행 단계의 "다음"은 그 단계에서 처음 나오는 끝나지 않은 요구사항이다.
- **지금 단계**(첫 문장, `focus`=Y): 진행 중인 첫 단계. 진행 중인 단계가 없으면(한 단계를 끝내고 다음을 시작하기 전) 끝나지 않은 첫 단계이고 `phase`가 "시작 전"이다. 2026-11-23 4단계를 끝냈을 때 첫 문장이 비어(—) 추가했다.
- **여러 단계에 걸친 요구사항**: 대장 상태 칸에 "N단계 완료"(또는 "N단계 몫 완료")를 적으면 그 단계에서는 완료, 나머지 단계에서는 확정(시작 전)으로 센다. 예: R-025 "진행 (3단계 완료, 8·9단계 남음)".
- 대장이나 로드맵의 표 머리글·절 제목을 바꾸면 이 스크립트도 함께 고친다. 절을 찾지 못하면 오류로 멈춘다.

## 대시보드 데이터셋
| id | 제목 | 파일 |
|---|---|---|
| `reqs` | 요구사항 대장 | `requirements.json` |
| `stages` | 로드맵 단계 | `stages.json` |

페이지 안의 계산값(`summary`: 상태별 건수, `bycat`: 분류별 완료·남음)은 `index.html`의 `dash.calc`에 있다.
