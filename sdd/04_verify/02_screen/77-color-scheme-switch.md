# 77. 다크 모드 토글 스위치 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-078 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/77-color-scheme-switch.md` |
| 구현 | `03_build/02_screen/77-color-scheme-switch.md` |
| 환경 | 로컬(Windows 11, Docker, 개발 MySQL 5.7). **배포하지 않음** |
| 날짜 | 2026-12-09 |

## 회귀 범위
- B4, B2(화면 빌드), 브라우저 `darkmode`(70 시나리오 전체), 헤더 스크린샷(진단용).

## 결과
| 확인 | 명령·방법 | 결과 |
|---|---|---|
| B4 | `docker compose --profile app run --rm --no-deps -T app mvn -B -f /src/pom.xml -Dbuild.dir=/tmp/target test` | `Tests run: 172, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  23 passed (23)`, `Tests  159 passed (159)`, `BUILD SUCCESS` |
| B2 | `docker compose restart app` | healthy, `Started TasWikiApplication` |
| 브라우저 | `bash sdd/99_toolchain/browser/run.sh darkmode` | `OK   PC 설정이 어두우면 처음부터 어둡게: 바탕·헤더 색, 토글 켜짐(77 R-078 토글 스위치)`, `OK   토글로 밝게 → 새로 열어도 밝게(PC 설정보다 고른 값), 다시 어둡게`, `OK   위키 보기(어둡게): 표 머리글·코드 강조·diff 어두운 색, Mermaid는 흰 바탕`, `OK   인쇄 중에는 밝게, 끝나면 어둡게. HTML 저장은 밝은 색`, `OK   로그인 화면: 어둡게 저장해 두어도 밝게`, `합계 3, 403 또는 토큰 없음 0`, `== 콘솔·페이지 오류 0` (시험 위키 809를 만듦) |
| 눈으로 | Playwright MCP 헤더 스크린샷(진단용, 증거 아님) | 밝게: 아랫줄 "ADMIN 님 \| 관리자 \| 로그아웃" 뒤 세로선 오른쪽 끝에 토글, 해 쪽 흰 손잡이. 어둡게: 손잡이가 달 쪽 |

- 작업 목록 `build_index.py --check`, 코드 목록 `build_codemap.py --check`: 커밋 직전 `OK`.

## 완료 기준 판정
| AC | 판정 | 근거 |
|---|---|---|
| R-078-AC1 | 통과 | `ColorScheme.test.tsx`(메뉴 밖 `.tw-scheme-slot`, 옛 버튼 없음) |
| R-078-AC2 | 통과 | 화면 테스트(`aria-checked`·저장), `darkmode` 2단계 |
| R-078-AC3 | 통과 | `darkmode` 3~5단계 |
| R-078-AC4 | 통과 | B4, `--check` |

## 남은 위험
- 폭 1000px 이하에서는 간격만 줄였다. 아주 좁은 화면에서 아랫줄이 넘치면 메뉴와 토글이 두 줄이 될 수 있다(줄바꿈 규칙은 70과 같음).

## 배포
- 배포 환경이 없어 배포하지 않음.
