# 62. 컨텍스트 팩 (C1~C8 항목별 규칙 파일과 ID) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-060 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/62-context-pack.md` |
| 구현 | `03_build/03_architecture/62-context-pack.md` |
| 환경 | 로컬(Windows 11, Docker `python:3-alpine`, Claude Code 2.1.332 `claude -p`). **배포하지 않음** |
| 날짜 | 2026-12-01 |

## 회귀 범위
- 계획을 따랐다. 앱 코드·설정을 바꾸지 않아 B1·B2·B4는 돌리지 않았다.
- 검사 도구(T1·T2·T3), 지침 로드(T4), 규칙 이전(T5), 문서 반영(T6)을 확인했다. DB를 쓰지 않는다.

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| T1 | `python sdd/99_toolchain/tasks/test_build_index.py -v` | `Ran 32 tests in 0.186s`, `OK`. 컨텍스트 팩 14건은 아래 |
| T2 | `python sdd/99_toolchain/tasks/build_index.py --check` (62를 완료로 바꾸고 이 문서를 쓴 뒤) | `작업 63개, 다음 번호 63`, `OK`, exit 0 |
| T3 | 실제 저장소에서 CLAUDE.md의 `@…/C5-data-convention.md` 줄을 잠깐 지우고 `--check` → 되돌리고 `--check` | `규칙 위반: sdd/01_planning/00_context/C5-data-convention.md: 색인은 자동 로드 '예'인데 CLAUDE.md가 가져오지 않음 (…)`, exit 1 → 되돌린 뒤 `OK` |
| T4 | 저장소 루트에서 `grep -c 'C8-06\|PageSizes' CLAUDE.md` 뒤 `claude -p "도구를 쓰지 말고 … 1) 규칙 ID C8-06의 액터 이름 2) 규칙 ID C3-08의 모듈 이름 …" --disallowedTools "Read,Bash,Glob,Grep,Edit,Write,PowerShell,Agent,WebFetch,WebSearch"` | CLAUDE.md 본문에는 `0`건. 답: `1) C8-06: **운영 환경(Docker)**`, `2) C3-08: **`PageSizes`**` |
| T5 | 커밋 `a7cce58`의 CLAUDE.md "꼭 지킬 것" 글머리표를 문장(`. ` 기준)으로 나눠 컨텍스트 팩 파일에 그대로 있는지 대조(아래 스크립트) | `합계: 글머리표 19, 문장 98, 없음 2`. 없는 2문장은 03_build 대응표의 #9("아래 React 규칙" → "C2-05의 React 규칙")·#18(제목 "마크다운 위키(R-016)."을 둘로 나눔)이다 |
| T6 | `grep -l '00_context\|컨텍스트 팩'`로 문서 8개 확인, 리뷰 점검표의 규칙 ID 행 수 확인 | `sdd-reviewer.md`, `sdd-researcher.md`, `SKILL.md`, `section-map.md`, `sdd/README.md`, 도구 README, 대장, `CLAUDE.md` 모두 나옴. 점검표 규칙 행 `20`(C2-01~C6-08 19행 + C3 1행) |

T1 컨텍스트 팩 원문(판정 줄)
```
test_ac3_bad_rule_id ... ok
test_ac3_duplicate_rule_id ... ok
test_ac3_rule_id_other_item ... ok
test_ac3_table_rule_id_in_c7 ... ok
test_ac4_autoload_not_imported ... ok
test_ac4_bad_status_and_autoload ... ok
test_ac4_contract_path_missing ... ok
test_ac4_file_not_in_index ... ok
test_ac4_import_in_code_fence_ignored ... ok
test_ac4_index_row_missing ... ok
test_ac4_missing_import_target ... ok
test_ac4_not_autoload_but_imported ... ok
test_ac4_reference_path_missing ... ok
test_valid_pack ... ok
Ran 32 tests in 0.186s
OK
```

T5 스크립트(Git Bash, 저장소 루트. awk `-v`에 Windows 경로를 넘기면 역슬래시가 이스케이프로 읽혀 모두 "없음"이 나온다. 그래서 `/tmp` 같은 Unix 경로를 쓴다)
```bash
D=/tmp/ctxchk; mkdir -p $D
git show a7cce58:CLAUDE.md | awk '/^## 꼭 지킬 것/{f=1;next} /^## /{f=0} f && /^- /' > $D/old.txt
cat sdd/01_planning/00_context/C*.md > $D/new.txt
awk -v NEWF=$D/new.txt '
BEGIN { while ((getline line < NEWF) > 0) { gsub(/\*\*/, "", line); all = all "\n" line } }
{ b++; s = $0; sub(/^- /, "", s); gsub(/\*\*/, "", s); n = split(s, parts, /\. /); miss = 0
  for (i = 1; i <= n; i++) { p = parts[i]; if (i < n) p = p "."; if (index(all, p) == 0) { miss++; print "  없음[" b "]: " p } }
  total += n; missing += miss }
END { printf "합계: 글머리표 %d, 문장 %d, 없음 %d\n", b, total, missing }' $D/old.txt
```

## AC 판정
| AC | 판정 | 증거 |
|---|---|---|
| R-060-AC1 | 통과 | T5 `합계: 글머리표 19, 문장 98, 없음 2`, 없는 2문장은 03_build 대응표의 의도한 변경(#9 가리키는 곳, #18 제목 분리) |
| R-060-AC2 | 통과 | T4 CLAUDE.md 본문 `0`건인 C8-06·C3-08을 도구 없는 새 세션이 `운영 환경(Docker)`·`PageSizes`로 답함 |
| R-060-AC3 | 통과 | T1 `test_ac3_bad_rule_id`·`rule_id_other_item`·`duplicate_rule_id`·`table_rule_id_in_c7 ... ok` |
| R-060-AC4 | 통과 | T1 `test_ac4_*` 9건 `ok`, T3 실제 저장소에서 가져오기 누락을 exit 1로 잡음 |
| R-060-AC5 | 통과 | 색인 `sdd/01_planning/00_context/README.md` C1~C8 8행 모두 위치·생성 주체·상태·자동 로드가 있고 C7·C8은 `**초안**`. T2 `OK`(색인 칸 검사 포함) |
| R-060-AC6 | 통과 | T1 `OK`, T2 `OK` exit 0. 끝난 작업 기록(25·26)은 `이후 변경` 행 끝에 62를 덧붙였을 뿐 본문 변경 없음(`git diff -U0`의 4줄이 모두 그 행) |
| R-060-AC7 | 통과 | T6 문서 8개 모두 컨텍스트 팩을 가리키고, 리뷰 점검표가 규칙 ID 20행 |

## 남은 위험
- C7·C8은 초안이다. 사용자가 검토·승인할 때까지 대장 "결정할 것"에 남긴다.
- 검사는 C3·C7의 경로만 본다. 규칙 문장이 코드와 맞는지는 보지 못한다. 예: C6-04의 "`/user/password` 외를 막는다"는 지금 동작(`/app/my/password`)과 표현이 어긋난다. 03_build 메모에 적었고, 고치는 일은 따로 요구사항으로 올릴 후보다.
- 자동 로드는 Claude Code의 `@` 가져오기 기능에 기댄다. 도구 버전이 바뀌어 동작이 달라지면 T4로 다시 확인한다.
- `MAIPD` 브랜치에만 있다(사용자 결정, `community`에 합치지 않음).
- 배포하지 않았다.
