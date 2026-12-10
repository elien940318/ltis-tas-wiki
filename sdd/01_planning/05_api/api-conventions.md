# REST API 규칙 (현재 기준)

최종 갱신: 2026-12-09 (R-077 위키 잠금 삭제 `02_plan/01_feature/76-remove-wiki-lock.md`. R-066 65: 위키 이동 API 3개와 조회의 `canMove`. R-067 66: 이동 권한에 관리하는 그룹 공간의 등급 3·8. 이전 2026-11-25: R-019 9-3 40: 내 정보 API, 옛 /user/updateUserProfile·profileUpload·awayUser·POST /user/password와 /api/users·/api/groups 삭제. R-019 9-3 39: 대시보드 API, 옛 /moreitem·/delFavorite·/space/addFavorite 삭제. R-019 9-2 38: 공간 게시판 API(글·조회수·댓글), 옛 게시판 폼·AJAX 주소 삭제. R-019 9-2 36: 공간 만들기·설정·로고·가입 관리·초대 API, 옛 공간 권한 목록 API 2개 삭제, 초대 수락 고침. 35: 공간 목록·정보·위키 트리·즐겨찾기·가입 신청 API(35). 그 전 R-019 9-1: 내 위키·검색·키워드 목록 API, 템플릿 목록에 작성일. 그 전 R-016 8단계: 마크다운 위키 API, 409 `CONFLICT`, 31에서 조회수·즐겨찾기·댓글 API, 32에서 첨부·리비전·템플릿·하위 글. 이전: R-019 7단계: React 화면용 `/api/me`, 새 API는 camelCase. 처음: R-022 DWR을 REST API로 바꾸면서 정함)

화면(React, 2026-11-24 7단계부터 옮김. JSP·jQuery 화면은 2026-11-26 48에서 모두 지움)이 서버를 부를 때의 규칙이다. DWR을 대신하고, React 화면이 그대로 쓴다.

## URL
- 모두 `/api/`로 시작한다. 관리자 기능은 `/api/admin/`.
- 자원 이름은 복수형 명사, 소문자, 단어 사이는 `-`: `/api/users`, `/api/space-joins/{joinIdx}`
- 자원 하나는 경로 변수로: `/api/wikis/{wikiIdx}`. 자원에 딸린 동작은 하위 경로로: `/api/wikis/{wikiIdx}/agree`
- 거르기·정렬·페이지는 쿼리 문자열: `/api/users?nick=abc`

## 요청 방식
| 방식 | 용도 | 값 |
|---|---|---|
| GET | 조회 | 쿼리 문자열 |
| POST | 만들기, 동작(공감·신고 등) | JSON 본문 (`Content-Type: application/json`) |
| PUT | 고치기 | JSON 본문 |
| DELETE | 지우기 | 경로 변수, 필요하면 쿼리 문자열 (본문 없음) |

- POST·PUT 본문은 JSON으로 통일한다(`@RequestBody`). Spring 3.0이 PUT의 폼 본문을 읽지 못해서 정한 규칙이고, Spring 5.3(2026-11-23 R-015)에서도 그대로 쓴다.
- **회원 번호는 요청 값으로 받지 않는다.** 로그인 세션(`@LoginUser`)에서 가져온다. DWR은 화면이 보낸 회원 번호를 그대로 믿어서 남의 데이터를 바꿀 수 있었다.
- **GET 외의 요청에는 CSRF 토큰 헤더가 필요하다**(2026-11-23 R-026). 쿠키 `XSRF-TOKEN`의 값을 헤더 `X-XSRF-TOKEN`으로 보낸다. 화면(React)은 `frontend/src/api/client.ts`가 자동으로 붙인다(48 전의 옛 화면은 `wiki.js`). 상태를 바꾸는 API를 GET으로 만들지 않는다(GET은 CSRF 검사를 받지 않는다). 자세한 내용은 `runtime-architecture.md` "CSRF".

## 응답
- 성공: HTTP 200, 본문 `{"data": <결과>}`. 결과가 문장이면 `{"data": {"message": "..."}}`.
- 오류: 본문 `{"error": {"code": "<코드>", "message": "<사용자에게 보여 줄 문장>"}}`

| HTTP | code | 언제 |
|---|---|---|
| 400 | `BAD_REQUEST` | 값이 없거나 형식이 틀림(필수 파라미터, JSON 형식, 숫자 변환) |
| 401 | `UNAUTHORIZED` | 로그인하지 않음. `/api/**`는 로그인 화면으로 보내지 않는다 |
| 403 | `FORBIDDEN` | 권한 없음(등급) |
| 403 | `CSRF_INVALID` | CSRF 토큰이 없거나 틀림(R-026). 화면은 새로고침(토큰 다시 받기) 뒤 다시 시도한다 |
| 403 | `PASSWORD_CHANGE_REQUIRED` | 관리자가 비밀번호를 초기화해 바꾸기 전까지 쓸 수 없음(R-034). 화면은 `/user/password`로 이동한다
| 404 | `NOT_FOUND` | 대상 없음. 경로 자체가 없어도 JSON 404다(오류 화면 `/error`가 원래 주소를 보고 JSON으로 답한다, 2026-11-26 48. 전에는 HTML 404 화면) |
| 409 | `CONFLICT` | 다른 사람이 먼저 바꿈(2026-11-25 R-016: 마크다운 위키 수정의 리비전 충돌). 화면은 최신 내용을 다시 읽게 안내한다 |
| 405 | `METHOD_NOT_ALLOWED` | 요청 방식이 틀림 |
| 500 | `INTERNAL_ERROR` | 그 밖의 서버 오류(메시지는 일반 문장, 자세한 내용은 서버 로그) |

- 기존 기능의 결과 코드(예: 공감 `-1` 이미 공감, 공간 가입 `rtnResult`)는 업무 결과라서 200과 `data`로 그대로 돌려준다. 새로 만드는 API는 업무 오류도 4xx로 낸다.
- 회원 정보는 `UserSummaryVo`(번호·아이디·닉네임·이름·가입일)로만 내보낸다. **도메인 객체(`WeUser`)를 그대로 내보내지 않는다**(비밀번호 저장 값이 들어 있음. R-018 전에는 복호화할 수 있는 암호문과 키도 있었다).

## 값 형식
- JSON 속성 이름: **새로 만드는 API는 camelCase 이름의 전용 VO**로 내보낸다(2026-11-24 R-019 결정, 예: `MeVo`·`FavoritesVo`). 기존 API는 기존 화면 스크립트와 같은 이름(`we_user_idx` 등)을 유지하고, 그 API를 쓰는 화면을 React로 옮길 때 바꾼다.
- 새 API의 날짜: 쿼리가 이미 문자열로 만드는 값(`yyyy-MM-dd HH:mm:ss`)은 그대로 문자열로 둔다(`/api/me/favorites`의 `addedAt`). Jackson 전역 날짜 형식은 바꾸지 않았다.
- 날짜는 Jackson 기본인 **epoch 밀리초**(숫자)다(1.9에서 2.15로 올린 뒤에도 같음, R-015). 화면은 `$.format.date`(숫자 지원)나 `new Date(값)`으로 다룬다. 5단계(Boot, Jackson 2)에서 ISO-8601 문자열로 바꿀지 정한다.
- 페이지: `page`(1부터), `size`. 응답 `{"data": {"items": [...], "page": 1, "size": 20, "total": 123}}`. (지금 이 형식을 쓰는 API는 없다. 관리자 키워드 "더 보기"처럼 기존 방식이 있으면 그 방식을 유지하고 적어 둔다)
- 한 번에 볼 개수 `size`(2026-11-27 56, R-055): 화면의 개수 선택과 같은 10·20·50·100만 받고, 없거나 다른 값이면 20이다(`PageSizes.of`, 큰 값으로 서버를 무겁게 하지 못하게. 57에서 10 → 20, 화면의 처음 값과 같음). 응답의 `pageSize`가 실제로 쓴 값이다. 지금은 게시판(`posts`)과 위키 트리(`wiki-tree`)가 쓴다. 전부 돌려주는 목록은 화면이 나눈다(`frontend/src/components/ListPager.tsx`).

## 서버 구현
- 컨트롤러는 `com.ltis.taswiki.api`(관리자는 `com.ltis.taswiki.api.admin`)에 둔다. `@Controller` + `@ResponseBody`, 반환은 `ApiResponses.ok(...)`.
- 검사: `ApiResponses.requireLogin`, `requireAdmin`(등급 9), `requireGrade(등급...)`. 실패는 `ApiException`을 던진다.
- `/api/**` 예외는 `MetanetHandlerExceptionResolver`가 JSON 오류로 바꾼다. 인증 진입점(`ApiAwareAuthenticationEntryPoint`)은 401, 접근 거부 처리기(`MetanetAccessDeniedHandler`)는 403 JSON.
- 보안 설정: `/api/admin/**`는 등급 9, `/api/**`는 로그인. 로그인 없이 부르는 API는 그 앞에 `permitAll`로 메서드까지 따로 적는다(지금은 `POST /api/account/find-id`, `GET /api/account/home`, `POST /api/account/join`, 2026-11-26 41).
- 처리기가 없는 `/api/**`(없는 주소)의 오류는 `ErrorPageController`(`/error`)가 JSON으로 쓴다(48). SiteMesh는 48에서 지웠다.

## 화면 구현
- 옛 JSP 화면의 `TasApi`(`resource/glider/common/tas-api.js`)는 2026-11-26 48에서 지웠다.
- React(2026-11-24 R-019): `frontend/src/api/client.ts`의 `api.get/post/put/del(path, body)`. 성공하면 `data`, 실패하면 `ApiError`(`status`·`code`·`message`)를 던진다. CSRF 헤더를 붙이고, 401이면 로그인 화면으로, `PASSWORD_CHANGE_REQUIRED`면 `/app/my/password`로 보낸다.

## API 목록
| 방식 | 경로 | 권한 | 대체한 DWR |
|---|---|---|---|
| POST | `/api/account/find-id` `{nick, password}` → `{maskedId}`(가린 아이디. 맞지 않으면 닉네임이 없든 비밀번호가 틀리든 같은 404, 2026-11-26 41에서 HTML 문장 응답을 바꿈) | 누구나 | `LoginService.findUserIdDWR` |
| GET | `/api/account/home` → `{totalVisits, todayVisits, wikiCount, tagCount}`(로그인 화면 통계, 방문은 세션마다 한 번 센다. 개발 설정일 때만 `devAccounts: [{userId, password, role}]`, R-076) | 누구나 | — (2026-11-26 새, 41. 옛 첫 화면 JSP 대체) |
| POST | `/api/account/join` `{userId, name, nick, password}` → `{message}`(관리자 승인 전 계정. 아이디 규칙·이름·닉네임 1~30자·비밀번호 6자 400, 아이디·닉네임 중복 409) | 누구나 | — (2026-11-26 새, 41. JSP `/registUser`·`/checkUesrId`·`/checkUesrNick` 대체·삭제) |
| GET | `/api/menus` → `[{menuIdx, name, url\|null, children:[{menuIdx, name, url\|null}]}]`(사용 중이고 접근 레벨이 내 등급 이하인 헤더 메뉴. 안전하지 않은 주소는 null) | 로그인 | — (2026-11-26 새, 46. React 헤더) |
| GET | `/api/me` → `{userIdx, userId, nick, grade, admin, passwordChangeRequired}` | 로그인 | — (2026-11-24 새, React 공통 레이아웃) |
| GET | `/api/me/favorites` → `{spaces:[{spaceIdx, name, addedAt}], wikis:[{wikiIdx, spaceIdx, title, addedAt}]}` (지금 볼 수 있는 공간의 것만, R-043) | 로그인 | — (2026-11-24 새, JSP `/user/favorite` 대체) |
| POST | `/api/markdown/render` `{markdown}` → `{html, headings:[{level, text, id}], mermaidCount}` (미리보기, 저장 안 함, 200,000자까지) | 로그인 | — (2026-11-25 새, R-016) |
| GET | `/api/wikis/{wikiIdx}` → `{wikiIdx, spaceIdx, spaceName, title, format, revision, authorIdx, authorNick, createdAt, updatedAt, viewCount, agreeCount, canEdit(공간 수정 권한. `locked`·`canManage`는 R-077 잠금 삭제로 뺌), canDelete(삭제 버튼: 공간 수정 + (등급 3·8·9 또는 처음 쓴 사람), 2026-11-26 R-051), childCount(하위 글 수, 삭제 확인 창), canMove(이동 버튼: 공간 수정 + (처음 쓴 사람, 등급 9, 또는 관리하는 그룹 공간의 등급 3·8, 66 R-067), 2026-12-08 R-066), tags, markdown?, html?, headings?, mermaidCount?}` (`MARKDOWN` 문서만 원문·HTML. 조회수는 올리지 않음) 옛 형식(GLIDER) 문서는 `html`·`markdown` 대신 원문 `source`(2026-11-26 47) | 위키 공간 조회 | — (2026-11-25 새) |
| POST | `/api/spaces/{spaceIdx}/wikis` `{title, markdown, tags[], parentIdx?, uploads?[]}` → `{wikiIdx, revision}` (마크다운 문서. `parentIdx`가 있으면 그 위키의 하위 글, 부모가 이 공간의 위키가 아니면 400. `uploads`는 본문에 넣은 임시 첨부의 저장 이름, 본인이 올린 것만) | 공간 수정 | — (2026-11-25 새, 32에서 하위 글·첨부) |
| PUT | `/api/wikis/{wikiIdx}` `{title, markdown, tags[], editReason?, baseRevision, uploads?[]}` → `{wikiIdx, revision}` (리비전이 다르면 409 `CONFLICT`. 옛 형식 문서는 저장하면 마크다운 문서가 된다(2026-11-26 47, 전에는 400), 남의 임시 첨부는 400) | 위키 공간 수정 | — (2026-11-25 새) |
| POST | `/api/uploads` multipart `file` → `{name, saveName, size, image, url}` (임시 첨부, 옛 첨부와 같은 확장자·크기 검사. 토큰은 헤더로) | 로그인 | — (2026-11-25 새, 32) |
| GET | `/api/files/{saveName}` (파일 자체. 위키 첨부는 그 위키 조회 권한, 저장 전 임시 파일은 올린 사람만·남은 404. png·jpg·jpeg·gif·bmp만 바로 보이고 나머지는 `application/octet-stream` 내려받기. 모두 `nosniff`·`Content-Security-Policy: sandbox`) | 위키 공간 조회 | — (2026-11-25 새, 32) |
| GET | `/api/wikis/{wikiIdx}/files` → `[{fileIdx, name, saveName, type, size, image, url}]` | 위키 공간 조회 | — (2026-11-25 새, 32) |
| DELETE | `/api/wikis/{wikiIdx}/files/{fileIdx}` (사용 N. 다른 위키의 첨부는 404) | 위키 공간 수정 | — (2026-11-25 새, 32. JSP `/wiki/removeFile` 대응) |
| GET | `/api/wikis/{wikiIdx}/move/spaces` → `[{spaceIdx, name, current}]` (옮길 수 있는 공간: 사용 중이고 수정 권한) | 위키 공간 수정 + (처음 쓴 사람, 등급 9, 또는 위키 공간이 관리하는 그룹의 공간인 등급 3·8) | — (2026-12-08 새, 65 R-066. 그룹 관리자는 2026-12-09 66 R-067) |
| GET | `/api/wikis/{wikiIdx}/move/parents?spaceIdx=` → `[{wikiIdx, title, level}]` (그 공간의 부모 후보, 트리 순서. 옮기는 문서와 그 하위 글은 뺌) | 위와 같음 + 그 공간 수정 | — (2026-12-08 새, 65 R-066) |
| POST | `/api/wikis/{wikiIdx}/move` `{spaceIdx, parentIdx?}` → `{wikiIdx, spaceIdx, parentIdx, moved}` (`parentIdx`가 없으면 그 공간의 맨 위, 있으면 그 문서의 마지막 하위 글 다음. 하위 글과 함께. 자기 하위 글 아래·지금 자리·부모가 고른 공간에 없음 400) | 위와 같음 + 옮길 공간 수정 | — (2026-12-08 새, 65 R-066) |
| GET | `/api/wikis/{wikiIdx}/revisions` → `[{revision, title, format, editorIdx, editorNick, savedAt, reason, current}]` (새 것부터) | 위키 공간 조회 | — (2026-11-25 새, 32. JSP `/wiki/engine/{idx}` 대체) |
| GET | `/api/wikis/{wikiIdx}/revisions/{revision}` → `{wikiIdx, revision, title, format, markdown?, html?}` (마크다운 리비전만 원문·HTML) | 위키 공간 조회 | — (2026-11-25 새, 32) |
| POST | `/api/wikis/{wikiIdx}/revisions/{revision}/restore` `{baseRevision}` → `{wikiIdx, revision}` (그 리비전의 제목·원문으로 새 리비전, 태그는 지금 것. 409·403은 수정과 같음, 옛 형식 리비전은 400) | 위키 공간 수정 | — (2026-11-25 새, 32. JSP `/wiki/replace` 대체) |
| GET | `/api/me/wikis` → `[{wikiIdx, spaceIdx, spaceName, title, format, revision, authorNick, viewCount, agreeCount, createdAt, updatedAt}]` (내가 만든 사용 중인 위키, 지금 볼 수 있는 공간의 것만, R-043) | 로그인 | — (2026-11-25 새, 34. JSP `/wiki/mywiki` 대체) |
| GET | `/api/search/wikis?q=` → `{query, items:[위와 같은 항목], truncated}` (제목 또는 본문, 볼 수 있는 공간만, 제목에 있는 것 먼저, 최대 200건. 검색어는 앞뒤 공백을 빼고 1~100자, 아니면 400. `%`·`_`·`\`는 글자 그대로) | 로그인 | — (2026-11-25 새, 34. JSP `/search` 대체) |
| GET | `/api/tags` → `[{tag, wikiCount}]` (지금 리비전에 붙은 태그, 볼 수 있는 공간의 사용 중인 위키만 셈, 많은 순 100개) | 로그인 | — (2026-11-25 새, 34. JSP `/space/tag` 대체) |
| GET | `/api/tags/wikis?tag=` → `{query, items, truncated}` (태그가 지금 리비전에 붙은 위키, 최대 200건, 태그 1~100자) | 로그인 | — (2026-11-25 새, 34. JSP `/space/tag/{태그}` 대체) |
| GET | `/api/spaces?scope=all\|joined\|owned` → `[{spaceIdx, name, viewPrivacy, editPrivacy, adminNick, createdAt, wikiCount, favorited}]` (`all` 볼 수 있는 공간, `owned` 내가 관리자, `joined` 권한 행으로 들어간 남의 공간. 다른 값 400) | 로그인 | — (2026-11-25 새, 35. JSP `/space`·`/space/entryList`·`/space/openList` 대체) |
| GET | `/api/spaces/{spaceIdx}` → `{spaceIdx, name, description(원문), exposed, viewPrivacy, editPrivacy, adminIdx, adminNick, logoUrl(없으면 null), viewMembers·editMembers:[{type: GROUP\|USER, name}], favorited, canEdit, canManage, joinStatus(MEMBER\|REQUESTED\|INVITED\|ENDED\|NONE), canRequestJoin}` (사용 중이 아니면 404) | 공간 조회 | — (2026-11-25 새, 35. JSP `/space/main/{idx}`·`/space/{idx}` 대체) |
| GET | `/api/spaces/{spaceIdx}/wiki-tree?page=&size=` → `{page, pageSize(size, 기본 20, 56·57), totalRoots, totalPages, items:[{wikiIdx, title, format, authorNick, updatedAt, commentCount, children:[…]}]}` (글타래로 묶어 맨 위 문서 10개 단위, 묶음 안 최근 변경 순) | 공간 조회 | — (2026-11-25 새, 35) |
| POST | `/api/spaces/{spaceIdx}/favorite` → `{added}` (지우기는 `DELETE /api/favorites/SPACE/{idx}`) | 공간 조회 | — (2026-11-25 새, 35. JSP `POST /space/addFavorite`와 같은 저장) |
| POST | `/api/spaces/{spaceIdx}/join-requests` → `{message}` (볼 권한 없이 받는다. 전체 공개·관리자·구성원·이전 신청·초대 기록이 있으면 409, 없는 공간 404. 응답에 공간 내용 없음) | 로그인 | — (2026-11-25 새, 35. JSP `POST /space/joinRequest` 대체·삭제) |
| POST | `/api/spaces` `{name(100자), description(800자), exposed, viewPrivacy, editPrivacy, viewGroups[], viewUsers[], editGroups[], editUsers[]}` → `{spaceIdx}` (만든 사람이 관리자. 같은 이름 409, 없는 그룹·회원 400. 그룹 공개는 그룹과 회원을 둘 다, 구성원 공개는 회원만, 전체 공개는 목록을 비움) | 등급 3 이상 | — (2026-11-25 새, 36. JSP `POST /space/create` 대체·삭제) |
| GET | `/api/spaces/{spaceIdx}/settings` → 위 값 + `viewGroups·editGroups:[{groupIdx, name}]`, `viewUsers·editUsers:[{userIdx, nick, name}]`, `adminIdx, adminNick, logoUrl` | 공간 관리 | — (2026-11-25 새, 36) |
| PUT | `/api/spaces/{spaceIdx}` (만들기와 같은 본문, 권한 행을 받은 목록으로 바꿈) | 공간 관리 | — (2026-11-25 새, 36. JSP `PUT /space/create` 대체·삭제) |
| POST·DELETE | `/api/spaces/{spaceIdx}/logo` multipart `file`(png·jpg·jpeg·gif, 2MB, 실제 그림만) → `{logoUrl}` / 기본 그림으로 | 공간 관리 | — (2026-11-25 새, 36. JSP `/space/logo/preUpload` 대체·삭제) |
| GET | `/api/space-members/groups` → `[{groupIdx, name}]`, `/api/space-members/users?q=`(1~50자, 최대 50건) → `[{userIdx, nick, name}]` | 로그인 | — (2026-11-25 새, 36. 공간 권한·초대에서 고르기) |
| GET | `/api/spaces/{spaceIdx}/joins` → `{requests:[{joinIdx, userIdx, nick, requestedAt}], invites:[{joinIdx, userIdx, nick, invitedAt, status}]}` | 공간 관리 | — (2026-11-25 새, 36. JSP `/space/joinManage/{idx}` 대체) |
| PUT | `/api/spaces/{spaceIdx}/joins/{joinIdx}` `{action: approve\|reject}` (승인하면 회원 조회 권한 행. 다른 공간·초대 번호 404, 처리한 신청 409) | 공간 관리 | — (2026-11-25 새, 36. JSP `/space/entryApprove`·`entryReject` 대체·삭제) |
| POST | `/api/spaces/{spaceIdx}/invites` `{userIdxs[]}` → `{invited, skipped}` (구성원·신청·초대 기록이 있는 회원은 건너뜀, 전체 공개 공간 409) | 공간 관리 | — (2026-11-25 새, 36. JSP `/space/inviteRequest` 대체·삭제) |
| GET | `/api/spaces/{spaceIdx}/posts?page=&size=` → `{page, pageSize(size, 기본 20, 56·57), total, totalPages, items:[{postIdx, title, authorIdx, authorNick, createdAt, hitCount, commentCount}]}` (최근 글부터) | 공간 조회 | — (2026-11-25 새, 38. JSP `/space/{idx}/board` 대체·이동) |
| POST | `/api/spaces/{spaceIdx}/posts` `{title(1~200자), text(1~20000자, 일반 글자)}` → `{postIdx}` (작성자 번호·이름은 세션) | 공간 조회(사용자 결정) | — (2026-11-25 새, 38. JSP `POST /space/{idx}/board/create` 삭제) |
| GET | `/api/spaces/{spaceIdx}/posts/{postIdx}` → `{postIdx, spaceIdx, title, text(원문), authorIdx, authorNick, createdAt, updatedAt, hitCount, canEdit}` (다른 공간·지운 글 404) | 공간 조회 | — (2026-11-25 새, 38) |
| PUT·DELETE | `/api/spaces/{spaceIdx}/posts/{postIdx}` `{title, text}` (삭제는 사용 N) | 작성자·공간 개설자·등급 9 | — (2026-11-25 새, 38. JSP `PUT /space/{idx}/board/create`·`POST …/delete` 삭제) |
| POST | `/api/spaces/{spaceIdx}/posts/{postIdx}/views` (조회수 +1, 보기 화면이 한 번) | 공간 조회 | — (2026-11-25 새, 38. 옛 보기 GET이 올리던 것) |
| GET·POST | `/api/spaces/{spaceIdx}/posts/{postIdx}/comments` → 위키 댓글 API와 같은 모양 / `{text}`(1,000자, 이름은 세션 닉네임) | 공간 조회 | — (2026-11-25 새, 38. JSP `/space/{idx}/board/{글}/insertComment`·`getComment` 삭제) |
| PUT·DELETE | `/api/spaces/{spaceIdx}/posts/{postIdx}/comments/{commentIdx}` `{text}` (다른 글의 댓글 404) | 작성자·공간 개설자·등급 9 | — (2026-11-25 새, 38. JSP `…/updateComment`·`deleteComment` 삭제) |
| GET | `/api/dashboard` → `{spaceCount, wikiCount, ranking:{agree:[{wikiIdx, title, count}], favorite:[…], point:[{userIdx, nick, point}]}}` (수·공감·즐겨찾기는 볼 수 있는 공간만) | 로그인 | — (2026-11-25 새, 39. JSP `/dashboard` 대체·이동) |
| GET | `/api/dashboard/{section}?page=` → `{page, items, hasMore}` (5건씩. section: `recent-wikis`·`all-wikis` `{wikiIdx, title, spaceIdx, viewPrivacy, authorIdx, authorNick, createdAt, favorited}`, `spaces` `{spaceIdx, name, viewPrivacy, creatorIdx, creatorNick, createdAt, favorited}`, `notices` `{postIdx, spaceIdx, spaceName, title, authorNick, createdAt}`, `updates` `{wikiIdx, title, authorIdx, authorNick, profileImage, updatedAt, excerpt}`, 다른 값 400) | 로그인(볼 수 있는 공간만) | — (2026-11-25 새, 39. JSP `/moreitem/{type}` 삭제) |
| GET·PUT | `/api/me/profile` → `{userIdx, userId, name, nick, site, photoUrl}` / `{name(1~30자), nick(1~30자, 다른 회원과 겹치면 409), site(100자)}` | 로그인(자기 것만, 회원 번호를 받지 않음) | — (2026-11-25 새, 40. JSP `/user/profile`·`POST /user/updateUserProfile` 대체·삭제) |
| POST·DELETE | `/api/me/photo` multipart `file`(png·jpg·jpeg·gif, 2MB, 실제 그림) → `{photoUrl}` / 기본 그림으로 | 로그인 | — (2026-11-25 새, 40. JSP `/user/profileUpload` 삭제) |
| POST | `/api/me/password` `{currentPassword, newPassword}`(틀리면 400) | 로그인(비밀번호 강제 변경 중에도 열림) | — (2026-11-25 새, 40. JSP `POST /user/password` 삭제) |
| POST | `/api/me/away` `{password}` → 탈퇴 처리하고 로그아웃(틀리면 400) | 로그인 | — (2026-11-25 새, 40. JSP `/user/awayUser` 삭제) |
| GET | `/api/me/space-joins` → `{requests:[{joinIdx, spaceIdx, spaceName, status, createdAt}], invites:[{…, inviterNick}]}` | 로그인 | — (2026-11-25 새, 40. JSP `/user/myspace` 대체) |
| GET | `/api/me/friends` → `{mine:[{userIdx, nick, addedAt}], toMe:[{userIdx, nick, addedAt, mutual}]}` | 로그인 | — (2026-11-25 새, 40. JSP `/user/connection` 대체) |
| GET | `/api/me/groups` → `[{groupIdx, name, type, info, ownerIdx, ownerNick, required, memberCount, createdAt}]` (내가 그룹 관리자인 사용 중 그룹, 등급 3 아래면 빈 목록) | 로그인 | — (2026-12-10 새, 82 R-083) |
| GET | `/api/me/groups/{groupIdx}/users` → `[{userIdx, nick, name, addedAt, manager}]` (아이디는 내보내지 않음) | 그 그룹의 그룹 관리자(등급 3 이상) | — (2026-12-10 새, 82) |
| POST | `/api/me/groups/{groupIdx}/users` `{userIdxs:[…]}` → `{added}` (승인된 회원만, 한 번에 100명, 이미 있으면 그대로) | 그 그룹의 그룹 관리자(등급 3 이상) | — (2026-12-10 새, 82. 관리자 `/api/admin/groups/{n}/users`와 같은 서비스) |
| DELETE | `/api/me/groups/{groupIdx}/users?userIdxs=1,2` (사용 안 함으로, 그룹 관리자 본인은 400) | 그 그룹의 그룹 관리자(등급 3 이상) | — (2026-12-10 새, 82) |
| GET | `/api/markdown/templates` → `[{templateIdx, name, authorIdx, authorNick, createdAt, canDelete, canEdit}]` (형식 `MARKDOWN`만) | 로그인 | — (2026-11-25 새, 32. `canEdit`는 81) |
| GET | `/api/markdown/templates/{templateIdx}` → `{templateIdx, name, markdown, authorIdx, canEdit, canDelete}` | 로그인 | — (2026-11-25 새, 32. `canEdit`·`canDelete`는 81) |
| POST | `/api/markdown/templates` `{name(100자), markdown}` → `{templateIdx}` | 로그인 | — (2026-11-25 새, 32) |
| PUT | `/api/markdown/templates/{templateIdx}` `{name(100자), markdown}` → `{templateIdx}` (이름·원문 고치기, 없거나 지운 것 404) | 작성자·등급 9 | — (2026-12-10 새, 81 R-082. 지우기와 같은 기준, 리비전 없음) |
| DELETE | `/api/markdown/templates/{templateIdx}` (사용 N) | 작성자·등급 9 | — (2026-11-25 새, 32. JSP `/template/delete`와 같은 기준) |
| POST | `/api/wikis/{wikiIdx}/views` (조회수 +1, 보기 화면이 처음 열릴 때 한 번) | 위키 공간 조회 | — (2026-11-25 새, 31) |
| POST | `/api/wikis/{wikiIdx}/favorite` → `{added}`(이미 있으면 false) | 위키 공간 조회 | — (2026-11-25 새, JSP `POST /wiki/addFavorite`와 같은 저장) |
| GET | `/api/wikis/{wikiIdx}/comments` → `[{commentIdx, text, authorIdx, authorNick, createdAt, canEdit}]` | 위키 공간 조회 | — (2026-11-25 새) |
| POST | `/api/wikis/{wikiIdx}/comments` `{text}`(1,000자, 이름은 로그인 닉네임) | 위키 공간 조회 | — (2026-11-25 새, JSP `/wiki/{idx}/insertComment` 대응) |
| PUT·DELETE | `/api/wikis/{wikiIdx}/comments/{commentIdx}` `{text}` (삭제는 사용 N. 다른 위키의 댓글은 404) | 작성자·공간 개설자·등급 9 | — (2026-11-25 새) |
| ~~GET~~ | ~~`/api/users?nick=&email=&name=`~~ | 로그인 | 2026-11-25 40에서 삭제(옛 인맥 화면만 씀. 회원 찾기는 `GET /api/space-members/users?q=`) |
| ~~GET~~ | ~~`/api/groups`~~ | 로그인 | 2026-11-25 40에서 삭제(옛 인맥 화면만 씀) |
| POST | `/api/friends` `{targetUserIdx}` | 로그인 | `WikiFunctionService.addUserFriend` |
| DELETE | `/api/friends/{targetUserIdx}` | 로그인 | `CommonService.delRelationDWR` |
| DELETE | `/api/favorites/{SPACE\|WIKI}/{targetIdx}` | 로그인 | `CommonService.delFavoriteDWR` |
| PUT | `/api/space-joins/{joinIdx}` `{spaceIdx, status}` (36: 대기 중인 신청의 취소, 대기 중인 초대의 수락·거절만. 공간은 기록 값을 쓰고 요청의 `spaceIdx`는 보지 않음. 수락하면 회원 조회 권한 행) | 로그인(본인 건) | `UserActionService.cancelJoinToSpaceDWR` |
| POST | `/api/wikis/{wikiIdx}/agree` | 로그인 | `WikiFunctionService.updateAgreeUserInsert` |
| POST | `/api/wikis/{wikiIdx}/report` | 로그인 | `WikiFunctionService.addWikiQuota` |
| DELETE | `/api/wikis/{wikiIdx}?revision=` → `{flag, msg}`(행은 남기고 삭제 플래그 V7, 하위 글은 그대로. 이미 지운 문서 404) | 공간 수정 + (등급 3·8·9 또는 처음 쓴 사람, 2026-11-26 R-051 43) | `AdminWikiService.entityDeleteWiki`(`WikiDeleteService`가 권한 확인) |

### 관리자 (모두 등급 9, `/api/admin/**`)
| 방식 | 경로 | 대체한 DWR |
|---|---|---|
| GET | `/api/admin/users?q=&grade=&groupIdx=&status=all\|pending\|away` → `[{userIdx, userId, nick, name, grade, point, techYn, authYn, away, joinedAt, visitedAt}]`(최근 가입 순 200건, `all`은 탈퇴 제외) | — (2026-11-26 45에서 다시 만듦. 전에는 `?grade=`·`?groupIdx=`로 메일 VO 목록, `users/search`·`users/managers`) |
| GET | `/api/admin/users/{userIdx}` → 목록 칸 + `email`, `groups[{groupIdx, name}]`(없으면 404) | — (45에서 다시 만듦. 전에는 도메인 객체 배열 `[회원 요약, 프로필, attrId, 그룹 목록]`) |
| PUT | `/api/admin/users/{userIdx}` `{grade(1·3·8·9), techYn(Y·N), point(0 이상)}` → `{message}`(자기 등급·탈퇴 회원은 400) | — (45. 전에는 `PUT …/profile`, 검사 없음) |
| POST | `/api/admin/users/{userIdx}/approve` → `{message}`(승인 대기 회원만, 기본 그룹에 넣음) | — (45. 전에는 화면 경로 `POST /admin/user/approve`) |
| POST | `/api/admin/users/{userIdx}/password-reset` → `{tempPassword}`(승인된 회원만, 다음 로그인 때 변경) | — (45. 전에는 화면 경로 `POST /admin/user/resetPassword`) |
| GET·POST | `/api/admin/groups` → `[{groupIdx, name, type, info, ownerIdx, ownerNick, required, memberCount, createdAt}]`, 만들기 `{name(1~50자), type(0·1), info(400자), ownerIdx(관리자 후보)}` → `{groupIdx}`(관리자는 그룹 회원으로) | — (45에서 다시 만듦. 전에는 `rtnResult` 묶음) |
| GET | `/api/admin/groups/managers` → `[{userIdx, userId, nick, name}]`(등급 3 이상·승인·탈퇴 아님) | — (45. 전에는 `/api/admin/users/managers`) |
| PUT·DELETE | `/api/admin/groups/{groupIdx}` → `{message}`(검사는 만들기와 같음. 삭제는 그룹 회원도 사용 안 함, 기본 그룹은 400, 없는 그룹 404) | — (45. `GET`은 지움) |
| GET·POST·DELETE | `/api/admin/groups/{groupIdx}/users`: 목록 `[{userIdx, userId, nick, name, addedAt}]`, 넣기 `{userIdxs:[…]}` → `{added}`(승인된 회원만, 100명까지, 있던 회원은 그대로·빠졌던 회원은 다시 사용), 빼기 `?userIdxs=1,2` → `{message}` | — (45. 넣기는 전에 화면 경로 `POST /admin/group/adduser`) |
| GET | `/api/admin/menus` → 헤더 메뉴 트리(숨긴 것 포함) `[{menuIdx, name, url, safeUrl, orderIdx, accessLevel, useYn, children}]`. 다루는 것은 맨 위 M과 그 하위 C뿐(T·S는 JSP 전용) | — (2026-11-26 46에서 다시 만듦. 전에는 `?type=`으로 도메인 객체 `WeMenu`, `GET /{메뉴}`·`/{메뉴}/children`) |
| POST | `/api/admin/menus` `{parentIdx(없으면 맨 위), name(1~30자), url(`/`로 시작하는 50자 이하 사이트 안 주소, 맨 위는 빈 값=묶음), orderIdx(0~999), accessLevel(0·1·3·8·9), useYn}` → `{menuIdx}` | — (46. 전에는 주소 검사 없음) |
| PUT·DELETE | `/api/admin/menus/{menuIdx}` → `{message}`(부모는 바꾸지 않음. 하위가 있으면 삭제 400, T·S 메뉴 404) | — (46) |
| GET·POST | `/api/admin/access` → `{currentIp(서버가 판정에 쓰는 접속 주소), items:[{accessIdx, ip, createdByNick, createdAt}]}`, 더하기 `{ip}`(IPv4·IPv6만, 이름 조회 없음, 이미 막음 409, 자기 주소 400) | — (46 새. 전에는 화면 경로 `/admin/filter/create`) |
| DELETE | `/api/admin/access/{accessIdx}` → `{message}`(사용 안 함으로, 이력은 남음) | — (46. 전에는 행 삭제 `/admin/filter/delete`) |
| GET | `/api/admin/overview` → `{counts:{users, spaces, wikis, tags, groups}, visits:{total, today}, recentSpaces[], recentWikis[]}`(최근 30일, 열 때 방문을 센다) | — (2026-11-26 새, 42. JSP `/admin/index` 대체) |
| GET | `/api/admin/spaces?q=&adminIdx=` → `[{spaceIdx, name, adminIdx, adminNick, viewPrivacy, editPrivacy, exposed, createdAt, updatedAt}]`(조건이 없으면 최근 30일, 200건까지), `?scope=all` → `[{spaceIdx, name}]` | — (2026-11-26 새, 42. JSP `/admin/space` 대체) |
| GET | `/api/admin/spaces/{spaceIdx}` → 공간 + `description` + `wikis[]` | — (2026-11-26 42에서 다시 만듦. 전에는 도메인 객체 배열 `[공간, 위키 목록, attrId, …]`) |
| PUT | `/api/admin/spaces/{spaceIdx}` `{name(1~100자), description(800자), adminIdx(있는 회원), exposed(Y·N)}` → `{message}` | `AdminSpaceService.updateSpaceByAdmin`(42에서 입력 검사, 요청 이름 `desc` → `description`) |
| DELETE | `/api/admin/spaces/{spaceIdx}` → `{message}`(공간의 위키도 사용 안 함, 42부터 한 트랜잭션) | `AdminSpaceService.deleteSpaceInfo` |
| GET | `/api/admin/wikis?author=&title=&text=&space=&protect=&deleted=` (`deleted=true`면 삭제 이력: `deletedByNick`·`deletedAt`, 최근에 지운 것부터, 2026-11-26 43) → `[{wikiIdx, spaceIdx, spaceName, title, authorNick, protect, viewCount, agree, revision, createdAt, updatedAt}]`(조건이 없으면 최근 30일, 200건까지, 본문·IP 없음) | — (2026-11-26 새, 42. JSP `/admin/wiki` 대체, 옛 상세 `GET /api/admin/wikis/{wikiIdx}` 삭제) |
| DELETE | `/api/admin/wikis?idxs=1,2` → `{message}`(관리자 삭제, 보호 코드 9) | `AdminWikiService.arrayDeleteWiki` |
| PUT | `/api/admin/wikis/{wikiIdx}/status` `{status}`(보호 코드 0·1·2·3·4·6·7·8·9만, 없는 위키 404) → `{message}` | `AdminWikiService.updateWikiStatus` |
| GET | `/api/admin/keywords?page=` → `{items:[{tagIdx, tag, wikiIdx, wikiTitle, revision, createdAt}], hasMore}`(20개씩) | — (2026-11-26 42에서 다시 만듦. 전에는 `?startRow=&endRow=`) |
| DELETE | `/api/admin/keywords/{tagIdx}` → `{message}` | `AdminKeywordService.deleteKeyword` |
| GET | `/api/admin/posts?spaceIdx=&author=&title=&text=` → `[{postIdx, spaceIdx, spaceName, title, authorName, views, comments, createdAt}]`, `GET /api/admin/posts/{postIdx}` → `{postIdx, title, text}`(본문은 화면이 글자로) | — (2026-11-26 새, 42. JSP `/admin/board`·`/admin/board/preview` 대체) |

- `attrId`는 결과를 그릴 화면 요소의 id다. 기존 콜백이 응답에서 꺼내 쓰기 때문에 그대로 돌려준다. React 전환 때 없앤다.
- 배열(`[...]`)로 돌려주는 상세 API는 기존 DWR 반환 모양을 유지한 것이다. React 전환 때 이름 있는 객체로 바꾼다.
- 번호 목록(`userIdxs`, `idxs`)은 쉼표 문자열로 받고 숫자인지 검사한다(400).
