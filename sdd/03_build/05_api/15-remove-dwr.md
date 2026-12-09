# 15. DWR 제거, REST API 규칙 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-022 |
| 이후 변경 | `16-default-deny`(보안 기본 거부), `22-csrf`(`/api/**` CSRF 토큰), `23-space-permission`(공간 권한 검사), `40-my-info-screens`(`/api/users`·`/api/groups` 삭제: 옛 인맥 화면만 썼다), `41-login-join-screens`(`/api/account/find-id` 응답을 `{maskedId}`로, 맞지 않으면 같은 404), `42-admin-content-screens`(관리자 공간·위키·키워드 API를 전용 VO로 다시 만듦, 옛 상세 API 삭제), `43-author-wiki-delete`(위키 삭제 API: 처음 쓴 사람도, 삭제 플래그), `45-admin-member-screens`(관리자 회원·그룹 API를 전용 VO로 다시 만듦), `46-admin-system-screens`(관리자 메뉴 API를 전용 VO로 다시 만듦), `76-remove-wiki-lock`(잠금 API `PUT /api/wikis/{idx}/protect` 삭제, R-077) |
| 계획 | `02_plan/05_api/15-remove-dwr.md` |
| 검증 | `04_verify/05_api/15-remove-dwr.md` |
| API 규칙 | `01_planning/05_api/api-conventions.md` |

## 1차 (2026-11-23): 공통 기반, 사용자 화면

### 공통 기반
| 파일 | 내용 |
|---|---|
| `api/ApiException` | HTTP 상태·코드·메시지를 가진 예외. `badRequest`, `unauthorized`, `forbidden`, `notFound` |
| `api/ApiResponses` | `ok(data)` → `{"data": ...}`, `message(문장)`, `writeError(...)` → `{"error": {code, message}}`, `isApiRequest`(경로가 `/api/`로 시작), `requireLogin`·`requireAdmin`·`requireGrade` |
| `api/UserSummaryVo` | 회원 요약(번호·아이디·닉네임·이름·가입일). 속성 이름은 기존 스크립트와 같은 `we_user_*` |
| `GliderwikiHandlerExceptionResolver` | `/api/**` 예외는 화면 대신 JSON 오류. `ApiException`은 그 상태, 파라미터 누락·형식 오류·JSON 파싱 오류는 400, 지원하지 않는 방식은 405, 나머지는 500(일반 문장, 로그에 상세). 빈 `ModelAndView`를 돌려줘 화면을 그리지 않는다 |
| `web/system/security/ApiAwareAuthenticationEntryPoint` | `LoginUrlAuthenticationEntryPoint`를 상속. `/api/**`는 401 JSON, 나머지는 로그인 화면(`/`) |
| `GliderwikiAccessDeniedHandler` | `/api/**`는 403 JSON(기존 화면 경로는 그대로) |
| 보안 설정 | `http`에 `entry-point-ref`. 규칙 맨 앞에 `POST /api/account/find-id` 누구나, `/api/admin/**` 등급 9, `/api/**` 로그인, **`/dwr/**` 로그인**(3차에서 DWR을 지울 때까지의 임시 조치) |
| `decorators.xml` | `/api/*`를 SiteMesh에서 제외 |
| `resource/glider/common/tas-api.js` | `TasApi.get/post/put/del`. POST·PUT은 JSON 본문, GET·DELETE는 쿼리 문자열. 성공 시 `data`, 실패 시 `onError` 또는 오류 메시지 알림 |
| 서블릿 설정 | 전환한 서비스(LoginService, UserActionService, CommonService, spaceService, WikiFunctionService)의 DWR용 중복 빈 정의 삭제. 관리자 서비스 6개는 2차까지 남김 |

### API (사용자)
| 컨트롤러 | 경로 |
|---|---|
| `AccountApiController` | `POST /api/account/find-id` |
| `UserApiController` | `GET /api/users`, `GET /api/groups`, `POST /api/friends`, `DELETE /api/friends/{targetUserIdx}`, `DELETE /api/favorites/{type}/{targetIdx}`, `PUT /api/space-joins/{joinIdx}` |
| `WikiApiController` | `POST /api/wikis/{idx}/agree`, `POST /api/wikis/{idx}/report`, `PUT /api/wikis/{idx}/protect`(등급 3·8·9), `DELETE /api/wikis/{idx}?revision=`(등급 3·8·9), `GET /api/spaces/{idx}/authority/groups`, `GET /api/spaces/{idx}/authority/users` |

서비스 빈은 `@Resource(name=...)`로 루트 컨텍스트의 빈을 이름으로 받는다(서블릿 컨텍스트에 남은 DWR용 빈과 섞이지 않게).

### 서비스 변경
| 서비스 | 변경 |
|---|---|
| `LoginService` | `String findUserIdDWR(...)`(JSON 문자열) → `BaseObjectBean findUserId(...)` |
| `UserActionService` | `String cancelJoinToSpaceDWR(...)` → `BaseObjectBean updateSpaceJoinStatus(...)`. **본인 건인지 확인**(신청·초대 행의 회원 번호 = 세션 회원), 상태는 `CANCEL`·`APPROVE`·`REJECT`만 |
| `CommonService` | `delFavoriteDWR` → `delFavoriteByType`, `delRelationDWR` → `delRelation`(DAO·매퍼 이름은 그대로) |
| `AdminWikiServiceImpl.entityDeleteWiki` | 실패하면 실패 메시지를 돌려준다(전에는 catch 뒤에 성공 메시지로 덮어씀) |
| 전환한 클래스 | `@RemoteProxy`·`@RemoteMethod`와 import 삭제(`LoginServiceImpl`, `UserActionServiceImpl`, `CommonServiceImpl`, `SpaceService`, `WikiFunctionServiceImpl`, `AdminWikiServiceImpl.entityDeleteWiki`) |

### 화면
| 파일 | 변경 |
|---|---|
| `index.jsp`, `jquery-search-user.js` | 아이디 찾기 → `TasApi.post('/api/account/find-id')`, 결과를 `eval` 없이 객체로 |
| `user/myinfo/mySpace.jsp`, `userAction.jsp` | 가입 취소·초대 수락·거절 → `TasApi.put('/api/space-joins/{idx}')` |
| `user/myinfo/userConnection.jsp` | 인맥 삭제 → `TasApi.del('/api/friends/{idx}')`, 회원 목록 → `TasApi.get('/api/users')` |
| `user/myinfo/userFavorite.jsp` | 즐겨찾기 삭제 → `TasApi.del('/api/favorites/{type}/{idx}')` |
| `wiki/show.jsp` | 공감·인맥·신고·삭제·잠금 → `/api/wikis/...`, `/api/friends`. 문장 결과는 `data.message`를 기존 콜백에 넘김 |
| `space/main.jsp` | 초대 회원 목록 → `/api/users` |
| `space/form.jsp`, `resource/glider/space/spaceService.js` | 공간 권한 목록, 그룹·회원 목록 → `/api/spaces/{idx}/authority/*`, `/api/groups`, `/api/users` |
| `wiki/template/view.jsp`, `main/dashboard.jsp`, `admin/contents/spaceMgr.jsp` | 호출 없이 불러오던 DWR 스크립트 줄 삭제 |

DWR 스크립트(`/dwr/engine.js`, `/dwr/interface/*.js`, `/dwr/util.js`)를 `tas-api.js` 한 줄로 바꿨다. 날짜는 이제 숫자(epoch 밀리초)로 오지만 레이어 스크립트의 `$.format.date`가 숫자를 처리한다.

### 문서
`01_planning/05_api/api-conventions.md`(새로 만듦), 회귀 기준(F3 문구, F11 추가), 검증 시나리오(F3 공감을 API로, REST API 확인 추가)

## 2차 (2026-11-23): 관리자 화면

### API (관리자, 모두 등급 9)
| 컨트롤러 | 경로 |
|---|---|
| `api/admin/AdminUserApiController` | 회원 선택 목록(`/users/search`, `/users/managers`), 회원 관리 목록(`/users?grade=` 또는 `?groupIdx=`), 회원 상세·프로필 수정, 그룹 만들기·조회·수정·삭제, 그룹 소속 회원 조회·빼기 |
| `api/admin/AdminContentApiController` | 메뉴(종류별·하위·조회·만들기·수정·삭제), 공간(상세·수정·삭제), 위키(상세·여러 개 삭제·상태 변경), 키워드(더 보기·삭제) |
| `api/admin/AdminApiSupport` | 쉼표 번호 목록 검사(`idList`) |

- 처리한 관리자 번호(`we_ins_user`, `we_upd_user`)는 세션에서 넘긴다. 화면이 보내던 `user_idx`·`weUserIdx`는 쓰지 않는다.
- 회원 상세(`getUserProfileInfo`)와 그룹 정보(`getGroupInfo`)의 `WeUser`를 `UserSummaryVo`로 바꿔 내보낸다. `UserSummaryVo`에 승인 여부·승인일을 더했다(회원 상세 화면이 씀).
- 회원 관리 목록은 등급·그룹이 모두 비면 빈 목록(화면에서 "선택하세요"를 고른 경우, DWR 때와 같음).

### 서비스 변경
| 서비스 | 변경 |
|---|---|
| `AdminGroupService` | `insertGroupInfoDWR`·`updateGroupInfoDWR`·`deleteGroupInfoDWR`·`deleteGroupInUserDWR`(JSON 문자열) → `createGroup`·`updateGroup`·`deleteGroup`·`removeGroupUsers`(`BaseObjectBean`). DAO·매퍼 이름은 그대로 |
| `AdminMenuService` | `insertMenuDWR`·`updateMenuDWR`·`deleteMenuInfoDWR` → `insertMenu`·`updateMenu`·`deleteMenu`(`BaseObjectBean`), `getWeMenuTypeDWR` → `getMenuListByType`, `getSubMenuListDWR` → `getSubMenuList` |
| 관리자 서비스 6개 | `@RemoteProxy`·`@RemoteMethod` 삭제 |
| 서블릿 설정 | 관리자 서비스의 DWR용 중복 빈 정의 6개 삭제. 이제 DWR에 노출되는 서비스가 없다 |

### 화면
`admin/group/groupMgr.jsp`, `admin/group/userMgr.jsp`, `admin/system/menuMgr.jsp`, `admin/contents/spaceMgr.jsp`, `admin/contents/wikiMgr.jsp`, `admin/contents/keywordMgr.jsp`: DWR 호출을 `TasApi`로, `eval("("+obj+")")`를 객체 그대로 쓰도록. `admin/adminIndex.jsp`: 호출 없이 불러오던 DWR 스크립트 삭제. 주석 처리된 옛 DWR 호출 두 줄(`menuMgr.jsp`)도 지웠다.

### 문서
API 규칙 문서에 관리자 API 목록, 회귀 기준 F9 문구

## 3차 (2026-11-23): DWR 삭제
| 대상 | 변경 |
|---|---|
| `pom.xml` | `org.directwebremoting:dwr:3.0.0-rc2` 의존성 삭제, `project-local` 저장소 설명 수정 |
| `lib/repo` | `org/directwebremoting/dwr/3.0.0-rc2` 삭제, `README.md` 표에서 빼고 삭제 기록. 이제 flexjson 하나 |
| `web.xml` | `applicationContext` 서블릿의 `/dwr/*` 매핑 삭제 |
| 서블릿 설정 | `xmlns:dwr`와 스키마 위치, `dwr:configuration`·`annotation-config`·`url-mapping`·`controller`·`annotation-scan`, `/dwr/**/*`를 `dwrController`로 보내던 `SimpleUrlHandlerMapping` 삭제 (`SimpleControllerHandlerAdapter`는 다른 핸들러가 쓸 수 있어 남김) |
| 보안 설정 | 1차에서 넣은 임시 규칙 `/dwr/**` 삭제 |
| Java | 남은 어노테이션 삭제: `@DataTransferObject` 12개(도메인 10, `BaseObjectBean`, `TempVo`), `@RemoteProxy`(`EntityServiceImpl`, `CommonInfoServiceImpl`), `CommonInfoServiceImpl`·`MainService`의 쓰지 않던 import |

정적 DWR 스크립트는 저장소에 없었다(`/dwr/engine.js` 등은 DWR 서블릿이 만들어 줌).

### 문서
`runtime-architecture.md`(스택, `lib/repo`, "화면과 서버의 통신" 절, 아이디 찾기 경로), `README.md`(스택, 작업 이력, 예정), `CLAUDE.md`(스택, `lib/repo` 개수, API 규칙을 "꼭 지킬 것"에), `lib/repo/README.md`, 검증 시나리오(DWR 경로 404)
