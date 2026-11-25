# 18. 비로그인 조회 차단 (로그인·가입·아이디 찾기만 허용) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-041 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계. R-040 다음, 다음은 R-025(XSS 최소 조치) |
| 상태 | 완료 (2026-11-23) |
| 이후 변경 | `20-remove-remote-patch`(`/service/*` 삭제), `41-login-join-screens`(비로그인 허용 경로: 첫 화면·가입을 React `/app/login`·`/app/join`과 `/api/account/*`로, `/registUser`·`/checkUesrId`·`/checkUesrNick`·`/login` 규칙 삭제) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/09_security/18-guest-read-block.md` |
| 검증 기록 | `04_verify/09_security/18-guest-read-block.md` |

## 배경
사용자 요청: "로그인하지 않은 사용자에게는 공개 공간 및 위키 조회가 불가하도록 막아야 한다." R-036(기본 거부)에서는 기존 동작을 유지하려고 메인·검색·공간·위키 읽기를 비로그인에게 열어 두었다.

## 조사 결과 (2026-11-23)
- 보안 설정의 비로그인 허용 규칙: 메인(`/dashboard`, `/moreitem/*`), 검색(`/search`, `/search/*`), 문법 도움말(`/syntax`), 공간·게시판 보기 7개, 위키 보기 10개(댓글, 목록, 전체 화면, PDF, 엔진, 이력·비교, 첨부 내려받기), 레이아웃 조각(`/menu/**`, `/user/viewProfile`, `GET /api/authority/wiki`).
- **보안 필터 밖(`filters="none"`)**: `/resource/**` 전체라서 업로드 파일(`/resource/real/` 첨부·이미지, `/resource/temp/` 임시·HTML 내보내기)과 `/resource/data/`(가입자 샘플 SQL·엑셀, 방문 기록 파일)가 주소만 알면 열렸다. `/wiki/htmlDownload`, `/wiki/getHtmlFile`도 `filters="none"`이었다.
- **`/wiki/getHtmlFile`의 경로 조작**: `file_name` 값을 그대로 경로에 붙여 `../`로 webapp 안의 다른 파일(`WEB-INF` 설정 등)을 내려받을 수 있는 구조였다. 비로그인으로도 열려 있었다.
- **첫 화면(`/index`)**: 비로그인 사용자에게도 베스트·최신 위키 제목 목록(각 8건)을 보여 주었다. 헤더와 본문에 메인으로 가는 "둘러보기" 링크가 있다.
- **로그인 후 원래 주소로 돌아가지 않음**: 성공 처리기는 저장된 요청을 지원(`SavedRequestAwareAuthenticationSuccessHandler`)하지만 로그인 폼에 숨은 값 `spring-security-redirect=/dashboard`가 있어서 저장된 요청이 무시되었다.
- 로그인 화면(`guest` 레이아웃)은 `/resource/glider/**`, `/resource/libs/**`만 쓴다. 가입 화면(`/join`)은 기본 레이아웃이 메뉴를 `c:import`(내부 요청, 보안 필터를 다시 거치지 않음)로 불러서 비로그인으로도 그대로 동작한다.

## 결정
- 보안 필터 밖은 `/resource/glider/**`, `/resource/libs/**`만. `/resource/data/**`는 등급 9. 나머지 `/resource/**`(업로드 파일)와 HTML 내보내기는 맨 끝 `/**`(로그인 필요)를 따른다.
- 비로그인 허용 규칙에서 메인·검색·공간·게시판·위키·레이아웃 조각을 지운다. 그 경로들은 `/**`로 로그인 필요. 공간 만들기·설정(등급 3) 규칙만 남긴다(로그인만 요구하던 개별 규칙은 `/**`와 같아서 지운다).
- 비로그인 허용으로 남는 것: 로그인·가입·아이디 찾기(`/`, `/index`, `/login`, `/join`, `/registUser`, `/checkUesrId`, `/checkUesrNick`, `POST /api/account/find-id`), 관리자 로그인 화면, `/favicon.ico`, 업체 서버용 `/service/*` 4개(R-028에서 정리).
- 로그인 폼(`index.jsp`, 쓰이지 않는 `Login.jsp`)에서 `spring-security-redirect`를 지우고 성공 처리기에 `defaultTargetUrl=/dashboard`를 준다. 저장된 요청이 있으면 그리로, 없으면 지금처럼 메인으로. 관리자 로그인 화면은 `/admin/index` 고정을 그대로 둔다.
- 첫 화면: 비로그인에게 위키 목록을 조회하지도 보여 주지도 않는다("로그인하면 볼 수 있습니다."). "둘러보기" 링크는 로그인한 사용자에게만. 통계 숫자(위키 수·태그 수·방문 수)는 그대로 둔다.
- `/wiki/getHtmlFile`: `htmlDownload`가 만드는 이름(`숫자.html`)만 받는다. 이번에 로그인이 필요해지지만 로그인한 사용자의 경로 조작도 막는다.

## 범위
**포함**: `applicationContext-web-security.xml`, `applicationContext-common-security.xml`(성공 처리기), `MainController.home`, `index.jsp`, `guest_header.jsp`, `Login.jsp`, `WikiController.getHtmlFile`, 문서(아키텍처 접근 제어 절, 회귀 기준 F12, 검증 시나리오 F12, `CLAUDE.md`)

**제외**
- 화면의 비로그인 분기(`loginUser.guest`, JSP 5개) 정리 → Vue 전환(7·9단계). 그대로 둬도 동작에 문제없다.
- 업로드 파일을 webapp 밖으로 옮기기 → R-030(5단계)
- 공간·위키 단위의 권한 검사(비공개 공간을 로그인 사용자가 주소로 여는 문제 등) → 이번 범위 밖, 기존 동작
- 첫 화면의 통계 숫자, 원본 업체 링크(gliderwiki.org)

## 완료 기준
- [x] 비로그인으로 메인·검색·공간·게시판·위키(보기·댓글·전체 화면·PDF·비교·첨부)·레이아웃 조각·업로드 파일·HTML 내보내기·`/resource/data` → 로그인 화면(302), `/api/**` → 401 JSON
- [x] 비로그인으로 로그인·가입·아이디 찾기·아이디 중복 확인·로그인 실패 화면·관리자 로그인 화면·로그인 화면 정적 파일 → 200
- [x] 비로그인 첫 화면에 위키 제목 0건, "둘러보기" 없음. 로그인하면 목록과 링크가 보임
- [x] 로그인 후 원래 주소로(`/wiki/18`, 로그인 실패 뒤 재시도 포함), 저장된 요청이 없으면 `/dashboard`
- [x] `getHtmlFile?file_name=../../WEB-INF/web.xml` 거부, 정상 이름은 내려받기
- [x] 로그인한 사용자의 같은 경로 200, `/resource/data`·`/admin/**`는 일반 사용자 403·관리자 200
- [x] B1, B2, B4(22건), F1~F5, F11, F12
- [x] 줄바꿈이 바뀐 파일 없음, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B4 | 설정·컨트롤러 변경 |
| ✅ | S1·S2 | 로그인 화면·가입 화면 레이아웃, 정적 파일 경로 |
| ✅ | F1 | 로그인·로그인 실패·로그아웃, 저장된 요청, 관리자 로그인 화면 |
| ✅ | F2~F5 | 공간·게시판·위키·내 정보 경로가 `/**`로 옮겨 감 |
| ✅ | F6 | 업로드 파일(`/resource/real`, `/resource/temp`)이 보안 필터 안으로 |
| ✅ | F11·F12 | `/api/**` 규칙, 기본 거부 규칙 |
| ✅ | F9 | 가입(비로그인 경로) |
| ⛔ | F7·F8·F10·F13·D | 관리자 기능·초기 관리자·로그·트랜잭션·데이터는 바뀌지 않음(관리자 경로 규칙은 그대로) |

## 실행 체크리스트
- [x] 1. 비로그인 경로·필터 밖 경로·첫 화면·로그인 후 이동 조사
- [x] 2. 보안 설정, 성공 처리기, 첫 화면, `getHtmlFile`
- [x] 3. 비로그인·사용자·관리자 경로 검증
- [x] 4. sdd 기록, 커밋·푸시

## 검증 방법
`04_verify/09_security/18-guest-read-block.md`에 기록한다.
