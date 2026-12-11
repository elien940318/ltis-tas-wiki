# 84. 공개 저장소용 README(원본 대비 개선 비교) — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-085 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/03_architecture/84-readme-refresh.md` |
| 구현 | `03_build/03_architecture/84-readme-refresh.md` |
| 환경 | 로컬(Windows 11, Docker). **배포하지 않음** |
| 날짜 | 2026-12-11 |

## 회귀 범위
- 문서만 바꿨다. 앱·도구 변경이 없어 B4·시나리오는 돌리지 않았다.

## 결과
| AC | 확인 | 명령·방법 | 결과 |
|---|---|---|---|
| R-085-AC1 | 첫 화면 비교 | README 읽기 | 머리에 핵심 숫자 표, 바로 아래 전후 비교표 14행 |
| R-085-AC2 | 숫자 대조 | 원본 `d1fd5fa`: `git ls-tree -r --name-only d1fd5fa`(JSP 76, jar 77), 기준선 문서(테스트 30건 실행·실패 6). 지금: `git ls-files '*.jsp' '*.jar'`(0·0), `git rev-list --count d1fd5fa..HEAD`(161, 이 커밋 전), `git diff --shortstat d1fd5fa HEAD`(1,601개 파일), 대장(이 작업 뒤 83건·완료 78), B4(자바 179·화면 165), 버전은 `pom.xml`·`frontend/package.json`, 화면 수는 로드맵(약 68개) | 모두 일치. 커밋·파일 수는 "160여 개", "1,600여 개"로 적었다 |
| R-085-AC2 | 링크 | README의 상대 경로 링크마다 `[ -e 경로 ]` | 없는 경로 0 |
| R-085-AC3 | 낡은 내용 | `grep -nE "V1.~.V3\|공개하지 마세요\|/admin/index\|lib/repo\|webapp" README.md` | 없음 |
| R-085-AC4 | 개인 정보·기밀 | `grep -nE "gmail\|@ltis\|MAIPD" README.md`, 설정 파일 `config.properties`(값은 `file.maxSize`뿐) | 없음. 개발 계정은 로컬 시드 DB 전용(이미 `CLAUDE.md`에 공개) |
| R-085-AC5 | Mermaid | `frontend`의 mermaid로 README의 블록 3개를 `mermaid.parse`(임시 vitest, 끝나고 삭제) | `Tests  1 passed (1)` |
| R-085-AC6 | 목록 | `build_index.py --check`, `build_codemap.py --check` | 커밋 전에 통과 |

## 남은 위험
- GitHub에서 그려지는 모습은 푸시 뒤 눈으로 확인해야 한다(mermaid 문법 해석만 확인).
- 숫자는 이 커밋 시점 값이다. 작업이 늘면 머리의 숫자를 함께 고친다.
