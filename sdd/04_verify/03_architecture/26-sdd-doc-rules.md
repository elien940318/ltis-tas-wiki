# 26. sdd 문서 체계 정리 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-047 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/26-sdd-doc-rules.md` |
| 구현 | `03_build/03_architecture/26-sdd-doc-rules.md` |
| 환경 | 로컬 Docker(`python:3-alpine`). **배포하지 않음** |
| 날짜 | 2026-11-24 |

## 회귀 범위
앱 코드(`src/`, `docker/`, `pom.xml`)를 바꾸지 않아서 B1·B4·F 시나리오는 대상이 아니다. 문서와 문서 도구만 확인한다.

| ID | 확인 | 이유 |
|---|---|---|
| V1 | `build_index.py --check`가 실제 저장소에서 통과 | 완료 기준 |
| V2 | 위반을 넣은 사본에서 `--check`가 모두 잡음 | 검사기가 실제로 동작하는지 |
| V3 | 대시보드 `build_data.py`가 바뀐 대장을 읽음 | 대장 0·1·4·5장을 고쳤다(R-037 도구가 표 머리글·절 제목에 기댐) |
| V4 | 줄바꿈이 바뀐 파일 없음, 기존 작업 기록은 한 줄씩만 추가 | CLAUDE.md 규칙, "본문을 고치지 않는다" |

## 결과
**V1** 실제 저장소 (명령은 `99_toolchain/tasks/README.md`)
```
작업 27개, 다음 번호 27
OK
exit=0
```

**V2** 저장소 `sdd/`를 임시 폴더에 복사하고 위반 5가지를 넣은 뒤 `--check`
| 넣은 위반 | 결과 줄 |
|---|---|
| `02_plan/01_feature/26-dup.md` 추가 | `번호 26: 작업 여러 개가 씀 (26-dup, 26-sdd-doc-rules)` (문구를 다듬기 전 출력은 "번호 26를 작업 여러 개가 씀") |
| `04_verify/01_feature/14-…`를 `09_security`로 이동 | `14-approve-default-group: 폴더마다 섹션이 다름 ['02_plan/01_feature', '03_build/01_feature', '04_verify/09_security']` |
| `03_build/05_api/15-remove-dwr.md`의 이후 변경 행 삭제 | `15-remove-dwr: 이후 변경이 02_plan(16, 22, 23)과 03_build(없음)에서 다름` |
| `04_verify/01_feature/05-…` 삭제 | `05-fix-space-list-title: 완료인데 04_verify 문서가 없음` |
| `03_build/03_architecture/08-…`의 요구사항 행 삭제 | `03_build/03_architecture/08-rename-package.md: 헤더에 요구사항(R-NNN) 행이 없음` |
| (위 변경으로 목록이 달라짐) | `02_plan/README.md가 최신이 아님: …` |

`exit=1`. 넣은 위반을 모두 잡았고 거짓 위반은 없었다.

**V3** HEAD(`fbba4d9`)의 대장과 작업 트리의 대장으로 각각 `build_data.py` 실행, 출력 비교
```
< requirements: 46 {'완료': 27, '진행': 5, '확정': 8, '대체': 1, '접수': 5}
> requirements: 47 {'완료': 27, '진행': 6, '확정': 8, '대체': 1, '접수': 5}
```
차이는 R-047 1건(진행)뿐이고 단계별 결과 14줄은 같다. 완료 처리한 뒤 다시 돌린 결과는 아래 "완료 처리 후".

**V4** `git diff --numstat`: 기존 작업 기록 24개(이후 변경 22개 + 기준 문서 2개)는 모두 `1 0`(한 줄 추가). 나머지 수정 파일도 바꾼 줄만 잡혔다(`SKILL.md` 5/1, `section-map.md` 33/22, `CLAUDE.md` 3/1, `requirements.md` 6/1, `sdd/README.md` 56/5). `git ls-files --eol`의 `w/mixed`는 `04_verify/06_iac/12-progress-dashboard.md` 하나인데, 이 작업 전부터 그랬고 이번에 고치지 않은 파일이다.

## 완료 처리 후
대장의 R-047을 완료로 옮기고 이 계획의 상태를 완료로 바꾼 뒤 목록을 다시 만들고 다시 확인했다.
- `build_index.py --check`: `작업 27개, 다음 번호 27` / `OK`, exit 0. 목록의 26행 상태가 완료, 링크 3개
- `build_data.py`: `requirements: 47 {'완료': 28, '진행': 5, '확정': 8, '대체': 1, '접수': 5}` (HEAD 대비 완료 +1)

## 남은 위험
- 뒤 작업이 앞 작업을 바꿨는데 이후 변경을 빠뜨리는 것은 스크립트가 알 수 없다. 계획 단계에서 같은 영역의 이전 작업을 찾을 때 판단한다(SKILL.md 2단계, R-046 `sdd-researcher`).
- 이번에 채운 이후 변경 11건은 뒤 작업의 `03_build` 변경 표로 판단했다. 작은 영향(예: 문구 수정)은 빠졌을 수 있다.
- 검사는 사람이 돌려야 한다. git 훅이나 CI는 넣지 않았다(CI가 없음). R-046의 `sdd-reviewer` 점검 항목에 `--check`를 넣는다.
- 대시보드 아티팩트는 다시 올리지 않았다(스냅숏이 R-047 이전).
