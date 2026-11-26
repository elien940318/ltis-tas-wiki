# 16. 보안 설정 기본 거부, 거부 시 403 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-036 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계 (2026-11-23 사용자 결정으로 4단계에서 앞당김). R-022(DWR 제거) 다음 |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `18-guest-read-block`(비로그인 허용 경로 축소), `20-remove-remote-patch`(`/service/*` 삭제), `34-wiki-list-screens`(`/sysinfo`·`/list` 주소와 보안 규칙 삭제), `48-jsp-sitemesh-removal`(옛 화면 정적 파일의 `security="none"`·`/resource/data/**` 규칙 삭제, 오류 화면 `/error`) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/09_security/16-default-deny.md` |
| 검증 기록 | `04_verify/09_security/16-default-deny.md` |

## 배경
Spring Security 설정(`applicationContext-web-security.xml`)이 경로 목록 방식이고 "나머지는 막는다"는 규칙이 없었다. 목록에 없는 경로는 로그인 없이 호출되었다. 일반 사용자가 관리자 POST 경로를 부르면 거부는 되지만 500이 났다.

## 조사 결과 (2026-11-23)
- 컨트롤러 URL 191개(`@RequestMapping`)를 뽑아 분류했다.
- **비로그인으로 실제 동작하던 관리자 기능**: `GET /admin/group/adduser?arrayCheckId=2&checkGroupIdx=1` → 200, 그룹 1에 회원 행이 생겼다. `/sysinfo`(JVM·OS 정보), `/list`(개발용 링크 목록)도 열려 있었다. 관리자 경로 규칙은 GET 화면 몇 개만 있었다.
- 원본 업체 서버용 REST(`/service/*`, 예제 `EmployeeController` 포함)도 일부만 규칙이 있었다.
- 거부 시 500: 접근 거부 처리기가 403 오류 화면으로 포워드할 때 SiteMesh 레이아웃의 헤더가 `<c:import url="/menu/M">`로 메뉴를 내부 요청하는데, 원래 요청이 POST이면 이 요청도 POST가 되어 GET 전용 메뉴 경로가 "POST not supported"로 실패했다.
- 비로그인 사용자는 지금 첫 화면, 메인, 검색, 공개 공간·위키 읽기를 쓴다(화면이 `loginUser.guest`로 분기). 이 동작은 유지한다.

## 결정
- 맨 끝에 `/**` → 로그인 필요. 비로그인으로 열어 두는 경로만 위에 명시한다.
- 비로그인 허용: 로그인·가입(`/`, `/index`, `/login`, `/join`, `/registUser`, `/checkUesrId`, `/checkUesrNick`, `POST /api/account/find-id`), 레이아웃 조각(`/menu/**`, `/user/viewProfile`, `GET /api/authority/wiki`), 메인·검색(`/dashboard`, `/moreitem/*`, `/search`, `/search/*`, `/syntax`), 공간 보기(`/space`, `/space/main/*`, `/space/tag/**`, `/space/{idx}`, 게시판 보기), 위키 보기(`/wiki/{idx}`, 댓글 조회, 목록, 전체 화면, PDF, 이력, 비교, 첨부 내려받기). 모두 **R-036 전에도 비로그인으로 열려 있던 읽기 경로**다.
- 같은 접두사의 쓰기 화면(`/space/form`, `/space/*/form`, 게시판·위키 작성·수정, `/wiki/mywiki`, `/wiki/removeFile`)은 넓은 허용 규칙보다 위에 로그인(또는 등급 3)으로 둔다.
- `/admin/**` 전체를 등급 9로(관리자 로그인 화면 `/admin/wikiadminlogin`만 예외). 개별 관리자 규칙 12개는 이 한 줄로 대체한다. `/sysinfo`, `/list`도 등급 9.
- `/service/**`: 기존에 `permitAll`이던 업체 서버용 4개는 그대로 두고(R-028에서 정리), 나머지는 등급 9.
- 거부 응답: GET은 지금처럼 403 오류 화면(레이아웃 포함), **GET이 아닌 요청은 `response.sendError(403)`**(web.xml의 403 오류 페이지, 레이아웃 없음). `/api/**`는 R-022대로 403 JSON.
- 비로그인 사용자에게 공개 공간·위키 읽기를 계속 허용할지는 제품 결정이다. 이번에는 기존 동작을 유지하고, 사내 전용이라 막고 싶으면 비로그인 허용 목록에서 공간·위키 보기 규칙만 지우면 된다(검증 기록에 적음).

## 범위
**포함**: 보안 설정의 `intercept-url` 정리, `GliderwikiAccessDeniedHandler`(GET이 아닌 요청), 문서(아키텍처 보안 절, 회귀 기준·시나리오)

**제외**
- Security 5 전환(4단계). 설정 방식은 그때 옮긴다
- CSRF(R-026)
- 컨트롤러 안의 권한 검사(소유자 확인 등). 이번에는 경로 단위만
- 파라미터 없이 부르면 500이 나는 기존 경로(예: `/moreitem/*`, 비로그인 `/space`의 400)

## 완료 기준
- [x] 목록에 없는 경로가 비로그인에서 로그인 화면으로(`/nothing/here`, `/tempupload`, `/calendar`, `/template/list`)
- [x] 관리자 경로 전체가 일반 사용자에게 403(GET·POST), 비로그인은 로그인 화면으로
- [x] 비로그인 `GET /admin/group/adduser` → 로그인 화면, 그룹 행이 생기지 않음
- [x] GET이 아닌 요청의 거부가 500이 아니라 403
- [x] 비로그인 읽기 화면(첫 화면·메인·검색·공간·위키·레이아웃 조각) 200 유지, 로그인·로그인 실패·로그아웃 정상
- [x] B1, B2, B4, F1~F5, F7, F11
- [x] 줄바꿈이 바뀐 파일 없음, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B4 | 설정·클래스 변경 |
| ✅ | S1·S2 | 레이아웃 조각(`/menu/**`)을 비로그인에서 부름 |
| ✅ | F1 | 로그인·로그인 실패·로그아웃, 관리자 로그인 화면 |
| ✅ | F2~F5 | 위키·공간·내 정보 경로가 기본 거부 아래로 들어감 |
| ✅ | F7·F9 | 관리자 경로 규칙을 `/admin/**` 하나로 |
| ✅ | F11 | `/api/**` 규칙 순서 |
| ⛔ | F6·F8·F10·D | 업로드 기능·초기 관리자·로그·데이터는 바뀌지 않음(업로드 경로는 로그인 필요로 남음) |

## 실행 체크리스트
- [x] 1. URL 목록 추출·분류, 500 원인 확인
- [x] 2. 보안 설정, 접근 거부 처리기
- [x] 3. 역할별 경로 표 검증
- [x] 4. sdd 기록, 커밋·푸시
