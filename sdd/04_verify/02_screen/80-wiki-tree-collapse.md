# 80. 공간 위키 목록의 하위 문서 접기 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-081 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/80-wiki-tree-collapse.md` |
| 구현 | `03_build/02_screen/80-wiki-tree-collapse.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-10 |

## 회귀 범위
- B4(화면 테스트 전체, 자바는 기준선대로 함께), B2(화면 포함 다시 빌드·기동), 공간 메인 눈으로 확인(진단용).
- 제외: 위키 보기·이동·권한 경로(바꾸지 않음).

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (Git Bash는 `MSYS_NO_PATHCONV=1`) | `Tests run: 172, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  159 passed (159)`, `BUILD SUCCESS` (기존 사례를 고쳐 화면 테스트 건수는 그대로) |
| B2 | `docker compose restart app` | `Started TasWikiApplication`, `/actuator/health` `{"status":"UP"}` |
| 눈으로 | Playwright MCP, 관리자로 개발자 위키 공간(52) 메인(진단용, 증거 아님) | 처음 링크 16개(맨 위 문서만), 펼치기 단추 15개 모두 `aria-expanded=false`. 첫 단계 보고서를 펼치자 링크 22개(하위 6건), 단추 이름이 "… 하위 문서 접기", `aria-expanded=true`. "하위 N건" 표시와 들여쓰기 정상 |

- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-081-AC1 | 통과 | `SpacePages.test.tsx` 메인 사례(처음 하위 링크 없음·"하위 1건"·하위 없는 문서엔 단추 없음), 브라우저 |
| R-081-AC2 | 통과 | 같은 사례(한 단계씩 펼침·`aria-expanded`·접기, 제목 링크 주소) |
| R-081-AC3 | 통과 | 기존 페이지 나눔·개수 선택 사례 3건 |
| R-081-AC4 | 통과 | B4, `--check` |

## 남은 위험
- 펼친 상태를 저장하지 않아 문서를 보고 돌아오면 다시 접혀 있다(요구 때 설명한 동작). 불편하다는 의견이 있으면 브라우저 저장을 따로 검토한다.

## 배포
- 배포 환경이 없어 배포하지 않음.
