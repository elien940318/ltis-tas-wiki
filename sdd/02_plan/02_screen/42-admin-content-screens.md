# 42. 관리자 기반·콘텐츠 화면 React 전환 (9단계 9-4, 1/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043, R-049 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-4 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-26) |
| 선행 작업 | `41-login-join-screens`, `36-space-manage-screens`(회원 고르기 `UserPicker`), `15-remove-dwr`(지금의 관리자 API) |
| 작성일 | 2026-11-26 |
| 이후 변경 | `43-author-wiki-delete`(관리자 삭제가 삭제 플래그를 남김, 위키 관리의 삭제된 위키), `45-admin-member-screens`(관리자 메뉴의 회원·그룹을 React 화면으로), `46-admin-system-screens`(관리자 메뉴·접근 제어 React, 관리자 JSP·헤더 삭제), `56-list-paging`(관리자 공간·위키·게시글 목록을 화면에서 20건씩 나누고 개수 선택) |
| 구현 기록 | `03_build/02_screen/42-admin-content-screens.md` |
| 검증 기록 | `04_verify/02_screen/42-admin-content-screens.md` |

## 사용자 결정 (2026-11-26, 9-4 시작 때)
- 9-4를 **셋으로 나눈다**: 42 관리자 기반(레이아웃·첫 화면·관리자 로그인 정리)과 콘텐츠(공간·위키·키워드·게시판) → 43 회원·그룹 → 44 시스템(메뉴·접근 제어)
- 관리자 전용 로그인 화면은 **일반 로그인(`/app/login`)으로 합친다**
- 원본 기능 중 **엑셀 일괄 등록만 지운다**(43). 메뉴 관리·게시판 관리·관리자 첫 화면 통계는 옮긴다

## 조사 결과 (옛 동작)
- 관리자 화면은 SiteMesh를 쓰지 않는 JSP(`admin/include/adminHeader.jsp`)이고 목록은 폼 POST·GET으로 다시 그린다. 상세·수정은 DWR을 걷어낼 때 만든 `/api/admin/**`(15)인데 **도메인 객체(`WeSpace`·`WeWiki`·`KeywordVo`)를 배열로 그대로 내보낸다**(위키 본문·IP 등 모든 칸)
- 첫 화면: 회원(탈퇴 제외)·공간·위키·태그·그룹 수, 방문 수, 최근 30일 공간·위키 목록(위키 미리보기 `/admin/preview/{위키}`)
- 공간: 이름·관리자 검색(없으면 최근 30일), 상세(공간 위키 목록), 이름·설명·관리자·노출 여부 수정, 삭제(공간 위키도 사용 안 함)
- 위키: 작성자·제목·내용·공간 이름 검색, 상세, 상태(보호 코드 0·1·2·3·4·6·7·8·9) 변경, 여러 개 삭제(관리자 삭제 9). "신고위키조회"·"삭제위키조회" 버튼은 처리기가 없다
- 키워드: 21개씩 더 보기, 삭제. 게시판: 공간·작성자·제목·내용 검색, 본문 미리보기(`/admin/board/preview`)
- 관리자 로그인(`/admin/wikiadminlogin`, 비로그인 허용)은 일반 로그인과 같은 폼 처리에 이동 주소만 다르다. JSP 헤더의 로그아웃은 그 화면으로 보낸다
- React 헤더의 "관리자" 링크는 `/admin/index`

## 범위
### A. API (`/api/admin/**`, 관리자만. camelCase 전용 VO, 새 매퍼 `AdminContent.xml`)
- `GET /api/admin/overview` → `{counts:{users, spaces, wikis, tags, groups}, visits:{total, today}, recentSpaces[], recentWikis[]}`
- `GET /api/admin/spaces?q=&adminIdx=&scope=recent|all` → `[{spaceIdx, name, adminIdx, adminNick, viewPrivacy, editPrivacy, exposed, createdAt, updatedAt}]`(검색 조건이 없으면 최근 30일, `all`은 게시판 검색의 공간 고르기용 이름 목록)
- `GET /api/admin/spaces/{idx}` → 공간 + 설명 + `wikis[{wikiIdx, title, authorNick, protect, createdAt}]`. `PUT`(이름 1~100자, 설명, 관리자(있는 회원), 노출 Y/N)·`DELETE`는 기존 서비스
- `GET /api/admin/wikis?author=&title=&text=&space=&protect=` → `[{wikiIdx, spaceIdx, spaceName, title, authorNick, protect, viewCount, agree, revision, createdAt, updatedAt}]`(조건이 없으면 최근 30일, 200건까지). `PUT /api/admin/wikis/{idx}/status`(허용 코드만)·`DELETE /api/admin/wikis?idxs=`는 기존 서비스
- `GET /api/admin/keywords?page=` → `{items[{tagIdx, tag, wikiIdx, wikiTitle, revision, createdAt}], hasMore}`(20개씩). `DELETE /api/admin/keywords/{tagIdx}`
- `GET /api/admin/posts?spaceIdx=&author=&title=&text=` → `[{postIdx, spaceIdx, spaceName, title, authorName, views, comments, createdAt}]`, `GET /api/admin/posts/{idx}` → `{postIdx, title, text}`
- 지움: 옛 상세 API(`GET /api/admin/spaces/{idx}`·`wikis/{idx}`의 배열 응답, `GET /api/admin/keywords?startRow=`), `/admin/preview/{위키}`, `/admin/board/preview`와 그것만 쓰던 서비스·DAO·쿼리
### B. 서버·보안
- `/admin/index`·`/admin/space`·`/admin/wiki`·`/admin/keyword`·`/admin/board` → React 화면으로 이동. `/admin/wikiadminlogin` → `/app/login`(비로그인 허용 규칙 삭제)
- 보안 규칙: `/app/admin/**`도 등급 9(`/**` 위). JSP 관리자 헤더의 로그아웃은 일반 로그아웃, 로고는 `/app/admin`
- 삭제: `adminIndex.jsp`, `adminLogin.jsp`, `contents/*.jsp` 4개
### C. React 화면 (`/app/admin/**`)
- 관리자 레이아웃: 하위 메뉴(첫 화면·공간·위키·키워드·게시판 | 아직 JSP인 회원·그룹·접근 제어는 옛 주소 링크), 관리자가 아니면 안내만
- 첫 화면(수·방문·최근 공간·위키), 공간(검색·상세·수정·관리자 바꾸기 `UserPicker`·삭제 확인), 위키(검색·신고된 위키 필터·상태 바꾸기·선택 삭제 확인, 제목은 위키 보기로), 키워드(더 보기·삭제), 게시판(공간 고르기·검색·본문 보기 창, 본문은 글자로)
- React 헤더 "관리자" → `/app/admin`
### D. 도구·문서
- 브라우저: 새 단계 `admin`, main의 관리자 로그인 화면 단계를 일반 로그인으로
- 권한: 관리자 API를 일반 회원이 부르면 403, `/app/admin` 403, 새 API 확인(`write.sh` 42 절)
- `runtime-architecture.md`, `api-conventions.md`, 회귀 F28, 대장·로드맵, 앞 작업 `이후 변경`(15, 41)

## 완료 기준
- 관리자 첫 화면·콘텐츠 4개가 React에서 동작하고 옛 주소는 이동한다. 관리자 로그인은 일반 로그인 하나
- 관리자 API는 도메인 객체를 내보내지 않는다. 일반 회원은 `/api/admin/**`·`/app/admin/**`에서 403
- B4 실패 0, 권한 행렬 `!!` 0, 브라우저 전 단계 FAIL 0

## 회귀 범위
B1·B2·B3·B4, S1·S3·S4, F11·F12·F16(권한), F15(CSRF), F7·F9·F17(관리자 화면을 쓰는 계정 흐름), F18·F21~F27(React, 헤더). 배포하지 않음

## 실행 체크리스트
- [x] A·B 서버
- [x] C 화면
- [x] D 도구
- [x] 검증
- [x] 기록·커밋·푸시

## 메모
- 검증에서 보안 단계가 막은 오류 화면의 스크립트 오류(옛 문제)와 공간 삭제 뒤 404를 찾아 고쳤다(검증 기록)
- 회원·그룹(43), 메뉴·접근 제어(44)는 아직 JSP이고 그 헤더의 콘텐츠 메뉴는 이동 주소를 탄다
