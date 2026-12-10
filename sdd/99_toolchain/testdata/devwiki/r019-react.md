<!--
title: [개선 보고서] R-019 프런트엔드를 React로 전환(7단계 기반 → 9단계 전 화면·JSP 제거)
tags: 개선보고서, R-019, 7단계, 9단계, React, 화면
by: admin
stage: s07
req: R-019
summary: JSP 68개·jQuery·DWR 화면을 React로 옮김. 7단계 기반과 첫 화면, 9단계 9-1~9-5로 모든 화면 전환과 JSP·SiteMesh·jQuery 삭제
-->
# [개선 보고서] R-019 프런트엔드를 React로 전환

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019 (2026-11-23 결정, 2026-11-24 ~ 2026-11-26) |
| 단계 | 7단계(기반) + 9단계(전환·삭제) |
| 커밋 | `c1b4d6b`(기반) 외 9단계 작업 34~49 |
| 작업 기록 | `sdd/*/03_architecture/29-react-foundation.md`, `02_screen/34~46`, `47~49` |

## 1. 개선 (개발 배경 및 목적)
### 개요
옛 화면을 React SPA로 바꿨다. 사내 위키라 검색 노출이 필요 없어 SSR 없이 SPA로 충분하다.
### 원인
- JSP의 이스케이프 없는 출력 약 392곳(XSS), jQuery 1.7.2, DWR 의존, SiteMesh 레이아웃.
- JSP 때문에 WAR·jasper가 필요했다.

## 2. 사용자 스토리 및 상세 요구사항
- 사용자로서, 화면이 바뀌어도 옛 북마크·메뉴 주소로 들어가면 새 화면이 열리길 원한다.
- 개발자로서, 서버는 REST API만 주고 화면은 한 프로젝트에서 관리하고 싶다.

```mermaid
flowchart LR
  S7["7 기반: 즐겨찾기"] --> S91["9-1 위키 목록·검색·키워드·템플릿"] --> S92["9-2 공간 보기·관리·게시판"] --> S93["9-3 대시보드·내 정보·로그인·가입"] --> S94["9-4 관리자(콘텐츠·회원·시스템)"] --> S95["9-5 옛 위키 화면·JSP·SiteMesh·jQuery 삭제"]
```

{{shot:header-light|지금 공통 헤더(옛 JSP 배치를 따른 React 헤더, R-052)}}

## 3. 수용 기준
- 모든 화면이 `/app/**`의 React이고 JSP·SiteMesh·jQuery·태그 라이브러리가 없다.
- 옛 주소는 남겨 `/app/...`로 이동한다(메뉴 `we_menu`·북마크).
- 서버 호출은 `api/client.ts`로만, 새 API는 camelCase 전용 VO.

## 4. 검증 시나리오
### 4-1 이동
1. 옛 주소 `/wiki/123` → `/app/wikis/123`. `/search?qry=` → `/app/search?q=`.
### 4-2 화면
1. 대시보드·공간·위키·게시판·내 정보·관리자 화면을 차례로 연다 → 콘솔 오류 없음.
- 브라우저 도구 `sdd/99_toolchain/browser/run.sh`(시나리오별).

## 5. 기능 명세 및 설계
**개선 후** (`frontend/src/api/client.ts` 요지)
```ts
export async function apiRequest<T>(method: Method, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (method !== 'GET') {
    const token = csrfToken();                 // 쿠키 XSRF-TOKEN
    if (token) headers['X-XSRF-TOKEN'] = token;  // R-026
  }
  ...
  if (error.status === 401) {
    navigation.toLogin();
  } else if (error.code === 'PASSWORD_CHANGE_REQUIRED') {
    navigation.assign(PASSWORD_CHANGE_PATH);   // R-034
  }
  throw error;
}
```
- 2026-12-10 기준 화면 라우트 38개, 페이지 파일 34개.
- 9-5(48·49): JSP·SiteMesh·jQuery·`resource/glider`(1.4MB) 삭제, 보안 필터 밖 경로 0, 화면 파일은 클래스패스 `app/`(실행형 WAR·외장 Tomcat 모두).

## 6. 성능 목표 및 성공 지표
- 첫 화면은 공통 번들 + 화면별 지연 로딩(편집기·Mermaid). 지표: JSP 0, `dangerouslySetInnerHTML`은 새니타이즈된 마크다운 HTML에만.

## 7. 관련 산출물
- `runtime-architecture.md`, 기능 지도 `code-map.md`(R-072), 화면 파일 목록 `code-index.md`
