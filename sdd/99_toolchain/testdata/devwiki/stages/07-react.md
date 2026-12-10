<!--
title: [단계 보고서] 7단계 프런트엔드 기반(React를 앱에 묶어 같은 출처로)
tags: 단계보고서, 7단계, React, 화면
by: admin
key: s07
req: R-019(7단계 몫), R-048
summary: Vite·TypeScript·React Router·TanStack Query·Mantine 화면을 mvn package에 넣어 /app/으로 내려 줌, 세션·CSRF·보안 규칙 그대로
-->
# [단계 보고서] 7단계 프런트엔드 기반(React를 앱에 묶어 같은 출처로)

| 항목 | 내용 |
|---|---|
| 기간 | 2026-11-24 |
| 요구사항 | R-019(7단계 몫), 개발 도구 R-048 |
| 로드맵 위치 | 추가 요청(React). 마크다운 편집기를 JSP용으로 만들었다 버리지 않도록 8단계 앞에 |
| 다음 단계 | 8단계 마크다운 위키 |

## 1. 개선 (단계 배경 및 목적)
### 개요
화면은 JSP 약 68개 + jQuery 1.7.2 + 자체 JS 약 6,200줄이었다. React로 화면 단위로 옮기기 위한 기반을 만들었다.
### 원인 (결정 배경)
- 2026-11-22에는 Vue 3를 제안했고, 2026-11-23 사용자가 React로 정했다.
- 별도 프런트 서버를 두면 CORS·세션·CSRF를 다시 설계해야 한다 → **앱에 묶어 같은 출처**(2026-11-24 사용자 결정).
- 빌드는 `frontend-maven-plugin`으로 `mvn package`에 포함, 개발 중에는 Vite 개발 서버가 앱으로 프록시.

## 2. 사용자 스토리 및 상세 요구사항 (단계 전후 구조)
- 개발자로서, 옮긴 화면만 React로 보내고 나머지는 JSP로 둔 채 점진적으로 옮기고 싶다.

```mermaid
flowchart LR
  subgraph 빌드
    F["frontend/ (Vite)"] -->|"mvn package"| W["WAR: WEB-INF/classes/app/"]
  end
  B["브라우저"] -->|"/app/**"| FC["FrontendController → index.html"]
  B -->|"/app/assets/**"| R["정적 파일(1년 캐시)"]
  B -->|"/api/** + 쿠키·X-XSRF-TOKEN"| A["REST API(같은 출처)"]
  D["Vite 5173(개발)"] -.프록시.-> A
```

## 3. 수용 기준 (단계 완료 기준)
- `mvn package` 한 번에 화면이 빌드되어 WAR에 들어가고, 같은 주소·포트에서 열린다(CORS 없음).
- 첫 화면 "내 즐겨찾기"가 React로 동작하고, 옛 주소(`/user/favorite`)는 새 화면으로 이동한다.
- API 클라이언트가 CSRF 헤더·401 이동·오류 형식을 공통 처리한다.

## 4. 검증 시나리오 (단계 회귀)
1. `/app/favorites` → 즐겨찾기 목록 → 삭제 → 확인 창 → 목록에서 사라짐.
2. 로그아웃 상태로 `/app/favorites` → 로그인 화면.
3. 화면 테스트(Vitest) 12건 통과.

## 5. 기능 명세 및 설계 (요구사항별 핵심)
| 요구사항 | 핵심 |
|---|---|
| R-019(7) | `frontend/`(React 19, React Router 7, TanStack Query 5, Mantine 9, Vite 8), `api/client.ts`, `AppLayout`, `FrontendController`, `/api/me` |
| R-048 | Context7·Playwright MCP, PC Node(개발 편의용) |
- 라이브러리는 정확한 버전으로 고정, 공개 후 2주 넘은 버전만, `package-lock.json` 커밋.

## 6. 성능 목표 및 성공 지표
- 화면 파일은 `/app/assets/**`에 해시 이름 + `max-age=31536000`, `index.html`은 `no-cache`.
- 큰 라이브러리(CodeMirror·mermaid)는 그 화면에서만 불러온다(8단계부터).

## 7. 관련 산출물
- `runtime-architecture.md` React 절, `CLAUDE.md` "React 화면(R-019)" 규칙, `local-dev-environment.md`

## 하위 보고서
{{children}}
