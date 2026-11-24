# 28. UI 개발용 MCP(Context7·Playwright)와 로컬 Node — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-048 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/06_iac/28-ui-dev-mcp.md` |
| 구현 | `03_build/06_iac/28-ui-dev-mcp.md` |
| 환경 | 로컬(Windows 11, Git Bash·PowerShell, Docker. 앱은 `docker compose --profile app up -d`로 떠 있는 상태). **배포하지 않음** |
| 날짜 | 2026-11-24 |

## 회귀 범위
앱 코드를 바꾸지 않았다. B·F·S·D 해당 없음. sdd 규칙은 `build_index.py --check`.

## 결과
| 항목 | 방법 | 결과 |
|---|---|---|
| Node | `node -v`, `npm -v`, `npx -v` | ✅ `v26.13.1`, `11.20.0`, `11.20.0` |
| 옵션 지원 | `npx -y @playwright/mcp@0.0.84 --help` | ✅ `--allowed-origins`, `--browser`, `--headless`, `--isolated`, `--output-dir` 있음 |
| Playwright MCP 동작 | scratchpad `mcp/pw-check.js`: `.mcp.json`의 `playwright` 명령·인자 그대로 + `--headless`(시험 때만)로 띄워 stdio JSON-RPC 호출 | ✅ `server: Playwright 1.65.0-alpha-2026-10-30`, `tools: 25`(navigate·snapshot·click·screenshot·console 포함). `browser_navigate http://localhost:8080/dashboard` → `local url: http://localhost:8080/`(비로그인이라 로그인 화면), 스냅샷 `textbox "아이디입력"` / `textbox "비밀번호입력"` / `button "로그인"` |
| 외부 주소 차단 | 같은 세션에서 `browser_navigate https://example.com/` | ✅ `Error: browserBackend.callTool: net::ERR_BLOCKED_BY_CLIENT at https://example.com/` |
| 결과물 위치 | 시험 뒤 `ls .playwright-mcp`, `git status --short` | ✅ `console-*.log`·`page-*.yml`이 `.playwright-mcp/`에만, git 상태에 안 나옴(`git check-ignore -v` → `.gitignore:26:.playwright-mcp/`). 시험 파일은 지움 |
| Context7 | curl로 `initialize` → `tools/list` → `resolve-library-id`(`react`, 공개 라이브러리 이름만) | ✅ `"serverInfo":{"name":"Context7",…,"version":"4.7.3"`, 도구 `query-docs`·`resolve-library-id`, 결과에 `/reactjs/react.dev` 등. 키 없이 동작 |
| Claude Code 인식 | `claude mcp list` | ✅ `context7: https://mcp.context7.com/mcp (HTTP) - ⏸ Pending approval`, `playwright: cmd /c npx -y @playwright/mcp@0.0.84 … - ⏸ Pending approval`. 프로젝트 범위 서버는 PC마다 처음 한 번 승인(정상) |
| 작업 목록·규칙 | `build_index.py` 후 `--check` | ✅ `작업 29개, 다음 번호 29` / `OK` |

## 남은 위험
- 이 세션에서는 두 MCP를 도구로 쓰지 않았다. Claude Code를 다시 시작해 승인한 뒤부터 쓸 수 있다. 화면이 보이는(headed) 모드는 그때 처음 쓴다.
- Context7은 키 없이 쓰므로 요청 한도가 낮다. 막히면 사용자 설정(`--scope user`)에 키를 둔다(저장소에 넣지 않음).
- `--allowed-origins`는 보안 경계가 아니다(리다이렉트 미적용). 개발 계정·로컬 주소만 쓴다는 규칙으로 보완한다.
- `.mcp.json`은 Windows용(`cmd /c`)이다.
- 배포하지 않음.
