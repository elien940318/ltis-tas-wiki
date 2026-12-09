# 15. DWR 제거, REST API 규칙 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-022 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 3단계. 다음은 R-036(기본 거부, 2026-11-23 3단계로 앞당김) |
| 상태 | 완료 (2026-11-23, 1~3차. 4차 R-036은 별도 계획) |
| 이후 변경 | `16-default-deny`(보안 기본 거부), `22-csrf`(`/api/**` CSRF 토큰), `23-space-permission`(공간 권한 검사), `40-my-info-screens`(`/api/users`·`/api/groups` 삭제: 옛 인맥 화면만 썼다), `41-login-join-screens`(`/api/account/find-id` 응답을 `{maskedId}`로, 맞지 않으면 같은 404), `42-admin-content-screens`(관리자 공간·위키·키워드 API를 전용 VO로 다시 만듦, 옛 상세 API 삭제), `43-author-wiki-delete`(위키 삭제 API: 처음 쓴 사람도, 삭제 플래그), `45-admin-member-screens`(관리자 회원·그룹 API를 전용 VO로 다시 만듦), `46-admin-system-screens`(관리자 메뉴 API를 전용 VO로 다시 만듦), `76-remove-wiki-lock`(잠금 API `PUT /api/wikis/{idx}/protect` 삭제, R-077) |
| 작성일 | 2026-11-23 |
| 구현 기록 | `03_build/05_api/15-remove-dwr.md` |
| 검증 기록 | `04_verify/05_api/15-remove-dwr.md` |

## 배경
DWR(3.0.0-rc2)은 2017년 이후 관리되지 않고 Spring 5(4단계)와 함께 쓸 수 있을지 불확실하다. 원격 메서드를 REST API + AJAX로 바꾸고, Vue 3(7단계)가 그대로 쓸 API 규칙을 정한다.

## 조사 결과 (2026-11-23)
- `@RemoteProxy` 13개 클래스(그중 원격 메서드가 있는 11개), `@RemoteMethod` 42개. 화면이 실제로 부르는 메서드는 36개(JSP 13개, JS 2개). `@DataTransferObject` 12개.
- 설정: `pom.xml`(`lib/repo`의 dwr 3.0.0-rc2), `web.xml`(`/dwr/*` 매핑), 서블릿 컨텍스트(`dwr:*`, DWR용 서비스 빈 11개 중복 정의, `/dwr/**/*` 핸들러), 화면의 `/dwr/engine.js`·`/dwr/interface/*.js`·`/dwr/util.js`.
- **보안 문제**
  - **`/dwr/**`에 보안 규칙이 없다.** 로그인하지 않아도 모든 DWR 메서드를 부를 수 있다.
  - **`CommonService.getWeUserList`가 `WeUser`를 통째로 돌려준다.** 비로그인 호출로 모든 회원의 비밀번호 암호문(`we_user_pwd`)과 키(`we_user_key`)를 받았다(지금 방식은 키로 복호화할 수 있어서 평문 비밀번호 노출과 같다). `AdminGroupService.getWeUserList`·`getWeAdminList`도 같다.
  - 대부분의 메서드가 **회원 번호를 화면에서 받는다**(`weUserIdx`, `loginUserIdx`). 남의 인맥·즐겨찾기·가입 신청을 바꿀 수 있다.
  - `AdminWikiService.entityDeleteWiki`(위키 화면의 "삭제하기")는 권한 검사가 없다. 실패해도 "처리 되었습니다"를 돌려준다.
- DWR 서비스 빈이 서블릿 컨텍스트에 한 번 더 정의되어 있어서, 서블릿 쪽 컨트롤러가 `@Transactional` 프록시가 아닌 다른 인스턴스를 받는 경우가 있다(`spaceService` 등).
- 이 앱의 공통 예외 처리기(`GliderwikiHandlerExceptionResolver`)만 등록되어 있어서 `@ExceptionHandler`가 동작하지 않는다. Spring 3.0은 PUT 폼 본문을 읽지 못한다.

## 결정
- API 규칙: `01_planning/05_api/api-conventions.md` (`/api/` 접두사, GET·POST·PUT·DELETE, POST·PUT 본문은 JSON, 응답 `{"data"}`·`{"error": {code, message}}`, 401·403도 JSON, 회원 번호는 세션에서).
- 서비스 로직은 그대로 두고 컨트롤러가 세션 회원 번호를 넘긴다. 권한 검사가 없던 곳은 컨트롤러에서 화면과 같은 조건으로 막는다(위키 삭제·잠금: 등급 3·8·9, 관리자 API: 등급 9). 공간 가입 상태 변경은 서비스에서 본인 건인지 확인한다.
- 회원 정보는 `UserSummaryVo`로만 내보낸다.
- 화면의 콜백 함수는 되도록 그대로 두고 호출부만 `TasApi`로 바꾼다(DWR과 같은 모양의 데이터를 돌려줌).
- 이름에 `DWR`이 붙은 서비스 메서드는 이름을 바꾼다(`findUserIdDWR` → `findUserId` 등). JSON 문자열을 돌려주던 메서드는 객체(`BaseObjectBean`)를 돌려준다.
- 네 차례로 나눠 커밋한다. 각 차례마다 빌드·테스트·API·화면 확인.

| 차례 | 내용 | 상태 |
|---|---|---|
| 1차 | 공통 기반(API 규칙, 응답·오류, 401·403 JSON, `tas-api.js`), 사용자 화면 전환(아이디 찾기, 회원·그룹 목록, 인맥, 즐겨찾기, 공간 가입, 위키 버튼, 공간 권한 목록). `/dwr/**`는 로그인 필요로 임시 제한 | 완료 |
| 2차 | 관리자 화면 전환(그룹, 회원, 메뉴, 공간, 위키, 키워드) | 완료 |
| 3차 | DWR 삭제(의존성, `lib/repo` jar, `web.xml`, 서블릿 설정, 어노테이션, `resource/libs/dwr`) | 완료 |
| 4차 | R-036 기본 거부(별도 계획 `09_security/16-default-deny.md`) | 예정 |

## 범위
**포함 (1차)**
- 추가: `api/ApiException`, `api/ApiResponses`, `api/UserSummaryVo`, `api/AccountApiController`, `api/UserApiController`, `api/WikiApiController`, `web/system/security/ApiAwareAuthenticationEntryPoint`, `resource/glider/common/tas-api.js`
- 수정: `GliderwikiHandlerExceptionResolver`(API 예외 → JSON), `GliderwikiAccessDeniedHandler`(API → 403 JSON), 보안 설정(인증 진입점, `/api/**` 규칙, `/dwr/**` 로그인 필요), `decorators.xml`(`/api/*` 제외), 서블릿 설정(전환한 서비스의 DWR 빈 5개 삭제)
- 서비스: `LoginService.findUserId`, `UserActionService.updateSpaceJoinStatus`(본인 확인 추가), `CommonService.delFavoriteByType`·`delRelation`, `AdminWikiServiceImpl.entityDeleteWiki`(실패 응답 수정), 전환한 클래스의 DWR 어노테이션 삭제
- 화면: `index.jsp`·`jquery-search-user.js`, `user/myinfo/{mySpace,userAction,userConnection,userFavorite}.jsp`, `wiki/show.jsp`, `space/main.jsp`, `space/form.jsp`·`spaceService.js`, (호출 없이 스크립트만 불러오던) `wiki/template/view.jsp`·`main/dashboard.jsp`·`admin/contents/spaceMgr.jsp`

**제외**
- JSP의 이스케이프 없는 출력(R-025). 레이어 스크립트가 닉네임·이름을 그대로 HTML에 넣는다
- CSRF(R-026). API도 아직 CSRF 토큰이 없다
- JSON 속성 이름(camelCase)과 날짜 형식(ISO-8601) 변경 → 7단계·5단계
- DWR이 아닌 기존 AJAX 경로(`/space/addFavorite`, `/user/addfriend` 등)를 `/api`로 옮기는 일 → Vue 전환 때 화면별로

## 완료 기준 (3차)
- [x] DWR 의존성·jar·서블릿 매핑·설정·어노테이션 0건, `/dwr/**` 404
- [x] 사용자·관리자 화면 16개 200, API 동작
- [x] B1, B2, B3, B4

## 완료 기준 (2차)
- [x] 관리자 API: 비로그인 401, 일반 사용자 403
- [x] 회원 상세·그룹 정보에 비밀번호·키 없음(`UserSummaryVo`)
- [x] 그룹·메뉴·공간·위키·키워드·회원 프로필의 조회와 쓰기, 잘못된 값 400, 없는 대상 404
- [x] 처리한 관리자 번호가 세션 값으로 기록됨(`we_upd_user`, `we_ins_user`)
- [x] DWR에 노출된 관리자 서비스 없음, 화면에서 DWR 호출 0건
- [x] 관리자 화면 8개 200, 인라인 스크립트 문법 오류 없음
- [x] B1, B2, B4, F7, F9, F10

## 완료 기준 (1차)
- [x] 비로그인 `/api/**` → 401 JSON, 로그인 필요 경로가 로그인 화면으로 가지 않음
- [x] 비로그인 DWR 호출 → 로그인 화면으로(회원 목록이 나오지 않음)
- [x] 회원 목록 API에 비밀번호·키 없음
- [x] 각 API의 정상·오류(400·403·405) 응답, 본인 건이 아닌 공간 가입 변경 거부, 일반 사용자의 위키 삭제·잠금 403
- [x] 바꾼 화면이 200으로 열리고 DWR 스크립트를 부르지 않음, 인라인 스크립트 문법 오류 없음
- [x] B1, B2, B4(16건 실패 0), F1~F5, F10, D1
- [x] 줄바꿈이 바뀐 파일 없음, 배포하지 않음

## 회귀 범위
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1·B2·B3·B4 | 클래스·설정 변경, 시그니처 변경 |
| ✅ | S1·S2 | 데코레이터 설정(`/api/*` 제외) |
| ✅ | F1 | 보안 설정·인증 진입점 변경 |
| ✅ | F2·F3 | 위키 화면 버튼(공감·인맥·신고·삭제·잠금) |
| ✅ | F4 | 공간 화면(초대 회원 목록, 공간 권한 목록) |
| ✅ | F5 | 내 정보(가입 취소·초대 수락, 인맥, 즐겨찾기) |
| ✅ | F7 | 관리자 화면(아직 DWR, `/dwr/**` 로그인 필요로 바뀜) |
| ✅ | F10 | 로그 |
| ✅ | D1 | 매퍼 변경 없음 |
| ⛔ | F6·F8·F9·D2 | 업로드·초기 관리자·가입 승인·스키마와 무관 |

## 실행 체크리스트
- [x] 1. 조사, 계획, 대장(R-022 진행, R-036 3단계 확정)
- [x] 2. 1차: 공통 기반, 사용자 화면
- [x] 3. 2차: 관리자 화면
- [x] 4. 3차: DWR 삭제
- [x] 5. sdd 기록, 커밋·푸시 (차례마다)

## 검증 방법
`04_verify/05_api/15-remove-dwr.md`에 차례별로 기록한다.
