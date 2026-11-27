# 59. 다이어그램 크게 보기 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-057 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/59-diagram-zoom.md` |
| 구현 | `03_build/02_screen/59-diagram-zoom.md` |
| 환경 | 로컬(Windows 11, Docker: 앱 JDK 11 + Maven + Node(플러그인), MySQL 5.7, Playwright 1.49.1 Chromium, 창 1280×720). **배포하지 않음** |
| 날짜 | 2026-11-27 |

## 회귀 범위와 DB
- 회귀 범위는 계획을 따랐다: B1·B2·B4, F41, F40(`editorview`), F19(`markdown`). 서버·스키마 변경은 없다.
- DB는 다음 순서로 썼다.
  - `editorview`는 사용자 개발 DB(시험 데이터 55의 위키 730)에서 돌렸다. 저장하지 않는다.
  - `markdown`은 백업(`backup59pre.sql`) 뒤 시드(`seed53.sql`)에서 돌렸다.
  - 끝나고 백업으로 되돌렸다(위키 719).

## 결과
| ID | 확인 | 결과 |
|---|---|---|
| B4 | `mvn test` (자바 + 화면) | `Tests run: 154, Failures: 0, Errors: 0, Skipped: 0`, `Test Files  18 passed (18)`, `Tests  111 passed (111)`, `BUILD SUCCESS` |
| B1·B2 | `docker compose restart app` | 기동·헬스 `healthy` |
| F41·F40 | `bash sdd/99_toolchain/browser/run.sh editorview` (개발 DB) | `OK` 8, `FAIL` 0, `합계 5, 403 또는 토큰 없음 0`, `콘솔·페이지 오류 0`. 크게 보기 줄: `그림 28개·버튼 28개, 본문 그림 너비 360, 창 맞춤 1248, 150% 1872` |
| F19 | `browser/run.sh markdown` (시드) | `OK` 15, `FAIL` 0, `합계 33, 403 또는 토큰 없음 0`. HTML 저장: `{"name":"r016 브라우저 문서.html","svg":true,"dataImage":true,"script":false,"zoomButton":false}` |

- "그림 n개·버튼 n개"는 3초 기다린 시점에 그려진 수다. 다이어그램은 차례로 그려진다. 앞선 실행에서는 30개·30개였다. 두 수가 같은지만 판정한다.
- 진행 중에 찾은 것
  - 첫 실행에서 버튼 수를 30개 이상으로 판정해, 4개만 그려진 시점에 실패했다(기능은 맞음, 창 맞춤 1248·150% 1872). 그린 그림 수와 같은지로 판정을 바꿨다.
  - 진단 스크린샷(scratchpad `shots/zoom59-*.png`)에서 겹쳐 둔 버튼이 넓은 그림의 오른쪽 상자를 가렸다. 그림 위 별도 줄로 옮긴 뒤 다시 찍어 확인했다.

## 남은 위험
- "맞춤"은 창 너비에 맞춘다. 세로로 아주 긴 그림은 창 안에서 세로로 스크롤해야 한다.
- 복제한 SVG는 원본과 id가 같다(화면에서는 문제없음, 계획 메모).
- 배포하지 않았다.
