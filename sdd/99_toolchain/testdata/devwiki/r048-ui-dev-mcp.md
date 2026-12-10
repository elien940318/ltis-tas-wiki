<!--
title: [개선 보고서] R-048 UI 개발용 MCP(Context7·Playwright)와 로컬 Node
tags: 개선보고서, R-048, 작업체계, MCP, 개발환경
by: admin
stage: s01
req: R-048
summary: 라이브러리 최신 문서(Context7)와 PC 브라우저 조작(Playwright MCP)으로 React 화면 개발, 보내는 정보·대상 제한
-->
# [개선 보고서] R-048 UI 개발용 MCP(Context7·Playwright)와 로컬 Node

| 항목 | 내용 |
|---|---|
| 요구사항 | R-048 (2026-11-24) |
| 단계 | 작업 체계(7단계 React 준비) |
| 커밋 | `d7c23f9` |
| 작업 기록 | `sdd/*/06_iac/28-ui-dev-mcp.md` |

## 1. 개선 (개발 배경 및 목적)
### 개요
React·Mantine·TanStack Query 같은 빠르게 바뀌는 라이브러리를 쓰려면 최신 문서가 필요하고, 화면은 실제 브라우저로 봐야 했다.
### 원인
학습 시점의 지식만으로는 라이브러리 버전 차이를 놓친다. 화면 확인을 사람이 매번 할 수는 없다.

## 2. 사용자 스토리 및 상세 요구사항
- 개발자로서, 라이브러리 문서를 찾아보고 내 PC 브라우저로 화면을 조작해 확인하고 싶다.
- 외부(Context7)에는 라이브러리 이름과 주제만 보낸다. Playwright는 로컬 주소·개발 계정에만.

```mermaid
flowchart LR
  C["Claude"] -->|"라이브러리 이름·주제만"| X["Context7(원격)"]
  C -->|"localhost만"| P["Playwright MCP"] --> E["PC의 Edge(격리 프로필)"] --> A["localhost:8080 / 5173"]
```

## 3. 수용 기준
- `.mcp.json`에 두 서버, Playwright는 `--allowed-origins`로 localhost만, 버전 고정.
- MCP 결과(스크린샷)는 진단용이고 검증 증거는 `99_toolchain` 스크립트로 남긴다.

## 4. 검증 시나리오
1. Playwright MCP로 http://localhost:8080 로그인 화면 열기 → 열린다.
2. 다른 주소 → 허용되지 않는다.

## 5. 기능 명세 및 설계
**개선 후** (`.mcp.json` 요약)
```json
"playwright": {
  "type": "stdio",
  "command": "cmd",
  "args": ["/c", "npx", "-y", "@playwright/mcp@0.0.84", "--browser", "msedge", "--isolated",
           "--allowed-origins", "http://localhost:8080;http://localhost:5173", "--output-dir", ".playwright-mcp"]
}
```
- 빌드·테스트·검증은 Node 없이 Docker로만 한다(Node는 화면 개발 편의용).

## 6. 성능 목표 및 성공 지표
- 해당 없음(개발 도구).

## 7. 관련 산출물
- `CLAUDE.md` MCP 사용 규칙, `sdd/01_planning/06_iac/local-dev-environment.md` "UI 개발 도구"
