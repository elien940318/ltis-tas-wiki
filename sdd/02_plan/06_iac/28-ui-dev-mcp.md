# 28. UI 개발용 MCP(Context7·Playwright)와 로컬 Node — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-048 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 단계 밖(개발환경). 7단계(React, R-019) 준비 |
| 상태 | 완료 (2026-11-24) |
| 작성일 | 2026-11-24 |
| 구현 기록 | `03_build/06_iac/28-ui-dev-mcp.md` |
| 검증 기록 | `04_verify/06_iac/28-ui-dev-mcp.md` |

## 배경
7단계부터 React 화면을 만든다. 두 가지가 필요하다.
- React·Vite·TanStack Query·UI 라이브러리는 버전마다 API가 바뀐다. 학습 시점의 지식으로 옛 API를 쓰지 않도록 최신 문서를 조회할 수단(Context7)
- 화면을 띄워 클릭·입력하며 접근성 스냅샷·스크린샷·콘솔 오류를 바로 보는 수단(Playwright MCP). 지금 `99_toolchain/browser`는 스크립트를 써서 돌려야 결과를 안다

이 PC에는 Node가 없었다(빌드·테스트는 Docker). 사용자가 필요하면 설치할 수 있다고 했다.

## 사용자 결정 (2026-11-24)
- 두 MCP를 붙인다. **Context7은 원격 HTTP**(`https://mcp.context7.com/mcp`, 로컬 프로세스 없음), **Playwright MCP와 7단계의 Vite 개발 서버는 PC에서 Node로** 띄운다(창이 보이는 브라우저, Windows 파일 변경 감지 문제 없음, `localhost` 그대로).
- Context7 API 키는 쓰지 않는다(키 없이 동작, 시크릿을 늘리지 않음).

## 범위
1. PC에 Node LTS 설치(`winget install OpenJS.NodeJS.LTS`)
2. 저장소 `.mcp.json`(프로젝트 범위, 키 없음)
   - `context7`: HTTP
   - `playwright`: `cmd /c npx -y @playwright/mcp@<고정>` + `--browser msedge`(Windows 11 기본 Edge, 브라우저 내려받기 없음) `--isolated`(프로필을 디스크에 남기지 않음) `--allowed-origins http://localhost:8080;http://localhost:5173` `--output-dir .playwright-mcp`
   - 버전은 공개 후 2주 넘은 것으로 고정(`latest` 금지)
3. `.gitignore`에 `.playwright-mcp/`
4. 규칙(CLAUDE.md "꼭 지킬 것"): Context7에는 라이브러리 이름·주제만(코드·시크릿·사내 주소·개인 정보 금지), Playwright MCP는 개발 계정·로컬 주소만, 결과는 진단용이고 검증 증거는 `99_toolchain` 스크립트
5. `local-dev-environment.md`에 사용법, README·`sdd/README.md`에 한 줄

## 제외
- 빌드·단위 테스트·검증 경로는 바꾸지 않는다(Docker). Node는 개발 서버와 MCP 전용이다. Node가 없는 PC에서도 빌드·검증은 그대로 된다.
- Vite 프록시 설정, `frontend-maven-plugin`의 Node 버전 고정은 7단계 계획에서 한다(PC Node와 같은 메이저).
- 앱 코드 변경 없음.

## 완료 기준
- `node -v`가 LTS, `claude mcp list`에 `context7`·`playwright`가 보인다(PC마다 처음 한 번 승인)
- Playwright MCP를 `.mcp.json`과 같은 인자로 띄워 `localhost:8080`을 열면 로그인 화면이 열리고 입력란·버튼이 스냅샷에 나온다. 허용하지 않은 외부 주소는 막힌다
- Context7이 키 없이 `initialize`·`tools/list`에 응답한다
- 결과물이 git 상태에 나오지 않는다
- `build_index.py --check` 통과

## 체크리스트
- [x] 1. Node 설치
- [x] 2. `.mcp.json`, `.gitignore`
- [x] 3. 동작 확인
- [x] 4. 규칙·문서, 대장

## 회귀 범위
앱 코드를 바꾸지 않았다(`regression_verification.md`의 B·F·S·D 해당 없음). 확인은 위 완료 기준과 `build_index.py --check`.

## 위험
- npm 패키지가 PC에서 실행된다 → 공식 패키지(`@playwright/mcp`)의 고정 버전만, 올릴 때도 2주 넘은 버전
- Context7은 외부 서비스다 → 보내는 내용 규칙, 키 없이 쓰면 요청 한도가 낮다(필요하면 사용자 설정에만 키)
- `--allowed-origins`는 공식 문서상 보안 경계가 아니다(리다이렉트에는 적용 안 됨). 실수 방지용이다
- `.mcp.json`의 `cmd /c`는 Windows용이다. macOS·Linux에서는 `command`를 `npx`로 바꿔 쓴다(사용자 범위로 따로 추가)
