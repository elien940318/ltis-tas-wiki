# 87. 헤더 "마크다운 활용"과 오른쪽 안내 창 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-090 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/87-markdown-guide.md` |
| 구현 | `03_build/02_screen/87-markdown-guide.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-14 |

## 회귀 범위
- B4(자바·화면 전체, 새 화면 테스트, 헤더 사례 `AdminSystemPages.test.tsx`·`ColorScheme.test.tsx`), B2(화면 포함 다시 빌드·기동), 위키 작성 화면 눈으로 확인(진단용).
- 제외: 서버·API·DB(바꾸지 않음).

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| 화면 테스트(진단) | PC `frontend/`에서 `npx tsc --noEmit -p .`, `npx vitest run src/layout/MarkdownGuide.test.tsx src/layout/ColorScheme.test.tsx src/pages/AdminSystemPages.test.tsx` | 타입 오류 없음, `Test Files  3 passed (3)`, `Tests  10 passed (10)` |
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` (Git Bash는 `MSYS_NO_PATHCONV=1`) | `Tests run: 179, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  24 passed (24)`, `Tests  167 passed (167)`, `BUILD SUCCESS` (화면 165 → 167, 새 파일 2건). 기준선을 CLAUDE.md·`10_test/README.md`에 반영 |
| B2 | `docker compose restart app` | `Started TasWikiApplication`, `/actuator/health` `{"status":"UP"}` |
| 눈으로 | Playwright MCP, `user@taswiki.local`로 위키 작성 화면(공간 1)에서 헤더 "마크다운 활용" 클릭 → 창이 열린 채 편집기에 `## 창을 연 채로 입력` 입력(진단용, 증거 아님) | 창이 오른쪽에 열리고 뒤가 어두워지지 않음, 편집기 입력 됨. 제목 h1~h6가 크기 차이로 보임 |

- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-090-AC1 | 통과 | `MarkdownGuide.test.tsx` 사례 1(로그아웃 바로 왼쪽, 열고 닫기, `aria-expanded`·`aria-controls`) |
| R-090-AC2 | 통과 | 같은 사례(h1~h6, 기본 문법, 이 위키 전용·알림 5종) |
| R-090-AC3 | 통과 | 사례 2(연 채로 검색창 입력, 창 밖 Esc 무시, 창 안 Esc·닫기 단추), 브라우저 진단 |
| R-090-AC4 | 통과 | B4, `--check` |

## 잔여 위험
- 창이 화면 맨 위부터 덮어(폭 400px) 1280px 창에서는 헤더의 "마크다운 활용" 단추가 창에 가린다. 닫기는 창의 닫기 단추와 Esc로 한다. 불편하면 창을 헤더 아래에서 시작하게 바꾼다.
- 창이 열려 있으면 편집 화면 오른쪽(미리보기 일부)을 가린다(사용자에게 설명한 방식).
- 안내 내용은 화면 코드에 고정이다. 렌더러 확장이나 새니타이저 허용 목록을 바꾸면 안내도 함께 고쳐야 한다(`runtime-architecture.md`에 적음).
- 브라우저 시나리오(`99_toolchain/browser`) 단계는 추가하지 않았다. 동작은 화면 테스트가 고정한다.
