# 16. 보안 설정 기본 거부, 거부 시 403 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-036 |
| 이후 변경 | `18-guest-read-block`(비로그인 허용 경로 축소), `20-remove-remote-patch`(`/service/*` 삭제), `34-wiki-list-screens`(`/sysinfo`·`/list` 주소와 보안 규칙 삭제), `48-jsp-sitemesh-removal`(옛 화면 정적 파일의 `security="none"`·`/resource/data/**` 규칙 삭제, 오류 화면 `/error`) |
| 계획 | `02_plan/09_security/16-default-deny.md` |
| 검증 | `04_verify/09_security/16-default-deny.md` |
| 구현일 | 2026-11-23 |

## 보안 설정 (`WEB-INF/spring/security/applicationContext-web-security.xml`)
규칙 순서(먼저 맞는 규칙이 적용됨):
1. `filters="none"`: `/resource/**`, `/wiki/htmlDownload`, `/wiki/getHtmlFile` (그대로)
2. REST API: `POST /api/account/find-id`·`GET /api/authority/wiki` 누구나, `/api/admin/**` 등급 9, `/api/**` 로그인
3. 관리자: `GET /admin/wikiadminlogin` 누구나, **`/admin/**` 등급 9**, `/sysinfo`·`/list` 등급 9
4. `/service/*`: 기존 `permitAll` 4개 그대로, 나머지 `/service/**` 등급 9
5. 로그인·가입, 레이아웃 조각, 메인·검색: 누구나 (계획의 목록)
6. 공간: 목록·만들기 화면·관리는 로그인(만들기·수정은 등급 3), 게시판 작성·수정 화면 로그인 → 그다음 공간 보기·게시판 보기 `GET` 누구나
7. 위키: 작성·수정·편집기·내 위키·첨부 삭제 로그인 → 그다음 첨부 내려받기, 보기·댓글 조회·목록·전체 화면·PDF·이력·비교 `GET` 누구나
8. **`/**` → 로그인** (기본 거부)

없앤 규칙: 개별 관리자 화면 규칙 12개(`/admin/**`로 대체), `GET /user/action`, `POST /wiki/new`, `/wiki/edit/*` POST(기본 규칙으로 대체). 규칙마다 앞에 주석으로 이유를 적었다.

## 접근 거부 처리기 (`GliderwikiAccessDeniedHandler`)
- `/api/**`: 403 JSON (R-022, 그대로)
- **GET이 아닌 요청: `response.sendError(403)`**. web.xml의 403 오류 페이지(`ERROR403.jsp`)가 오류 디스패치로 그려지고, SiteMesh(REQUEST·FORWARD만 적용)를 거치지 않아 헤더의 `c:import`가 POST로 불리지 않는다.
- GET: 지금처럼 403 상태와 오류 화면 포워드(레이아웃 포함)

## 문서
`runtime-architecture.md`(접근 제어 절), 회귀 기준(F12 추가), 검증 시나리오(역할별 경로 확인), 요구사항 대장(R-036 완료), 로드맵(다음 R-025)
