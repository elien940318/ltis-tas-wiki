# 28. UI 개발용 MCP(Context7·Playwright)와 로컬 Node — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-048 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/06_iac/28-ui-dev-mcp.md` |
| 검증 | `04_verify/06_iac/28-ui-dev-mcp.md` |
| 날짜 | 2026-11-24 |

## 결과 요약
PC에 Node LTS를 설치하고, 저장소 `.mcp.json`에 Context7(원격 HTTP)과 Playwright MCP(PC의 Edge, 프로필 저장 안 함, localhost만 허용)를 등록했다. 사용 규칙을 CLAUDE.md에, 사용법을 `local-dev-environment.md`에 적었다. 앱 코드와 빌드·검증 경로는 바꾸지 않았다.

## 변경
| 파일 | 내용 |
|---|---|
| (PC) Node.js | `winget install OpenJS.NodeJS.LTS` → Node 26.13.1, npm 11.20.0. 저장소 밖 |
| `.mcp.json` (새 파일) | `context7`: `type: http`, `https://mcp.context7.com/mcp`(키 없음). `playwright`: `cmd /c npx -y @playwright/mcp@0.0.84 --browser msedge --isolated --allowed-origins http://localhost:8080;http://localhost:5173 --output-dir .playwright-mcp`. 0.0.84는 2026-10-31 공개(최신 0.0.86은 2026-11-18로 2주가 안 됨) |
| `.gitignore` | `.playwright-mcp/`(스크린샷·스냅샷·콘솔 로그) |
| `CLAUDE.md` | "실행·검증"에 UI 개발 도구 한 줄, "꼭 지킬 것"에 MCP 규칙(Context7에 보내는 내용, Playwright MCP 대상·계정, 결과는 진단용·증거는 `99_toolchain`, 버전 고정) |
| `01_planning/06_iac/local-dev-environment.md` | "UI 개발 도구 (R-048)" 절: Node 용도, 두 MCP 설정과 이유, 처음 승인, macOS·Linux, 규칙 |
| `README.md` | 로컬 실행에 "UI 개발 도구(선택)", 리팩토링 현황 행 |
| `sdd/README.md` | 도구 설명에 MCP 한 줄 |
| `02_plan/03_architecture/06-refactoring-roadmap.md` | 7단계 행에 개발 도구(R-048) |
| `01_planning/01_feature/requirements.md` | R-048 등록·완료 |
