# 39. 대시보드 React 전환 (9단계 9-3, 1/3) — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 9단계 9-3 (`06-refactoring-roadmap.md` 4장, 진행 현황) |
| 상태 | 완료 (2026-11-25) |
| 선행 작업 | `34-wiki-list-screens`(키워드 API), `35-space-view-screens`(공간 즐겨찾기), `38-space-board-screens`(게시판 화면) |
| 이후 변경 | `88-layering-foundation`(대시보드를 표준 계층으로: `DashboardService`·`DashboardDao`·`Dashboard.xml` → `DashboardSVC`·`DashboardSVCImpl`·`DashboardBIZ`·`DashboardDQM`·`DashboardDQM.xml`) |
| 작성일 | 2026-11-25 |
| 구현 기록 | `03_build/02_screen/39-dashboard-screen.md` |
| 검증 기록 | `04_verify/02_screen/39-dashboard-screen.md` |

## 사용자 결정 (2026-11-25, 9-3 시작 때)
- 대시보드는 **지금 상자를 모두 그대로 옮긴다**: 최근 위키, 최근 생성된 공간, 전체 위키(공간·위키 수), 최근 공지사항, 최근 업데이트, 랭킹 3종(공감·즐겨찾기·활동포인트 Top 5), 키워드
- 9-3 나머지: 40 내 정보(프로필·비밀번호·공간가입/초대·인맥, 활동 내역은 내 위키로 합침), 41 로그인·가입(React, 비로그인 경로를 좁게 연다)

## 조사 결과 (옛 동작의 문제)
- 최근 공지사항(`MainManage.getMyNotiList`)은 공간 권한 조각을 쓰지 않고 공개 범위별 UNION으로 계산한다. 그룹 공개 공간의 회원 행(36 결정)을 보지 않는다(덜 보임)
- 최근 생성된 공간(`SpaceManage.getRecentSpaceList`)도 손으로 합친 UNION이다
- 최근·전체 위키(`MainManage.getWikiList`)는 `GROUP BY 제목, 입력일`이라 같은 제목·시각의 위키가 하나로 합쳐진다
- 전체 공간·위키 수는 볼 수 없는 공간까지 센다
- 최근 업데이트는 프로필 행이 없는 회원의 글을 빼고(INNER JOIN), 본문 앞부분을 태그만 지워 보여 준다
- 목록의 "펼치기"는 `GET /moreitem/{type}`(5건씩 더), 즐겨찾기 별은 `POST /space/addFavorite`·`POST /delFavorite`, 회원 이름은 "인맥 추가" 메뉴(`tooltip.js`)

## 범위
### A. 새 API (`/api/**`, camelCase, 회원 번호는 세션)
새 매퍼 `Dashboard.xml`(모든 목록에 `SpaceManage.viewableSpace`), `web/main/dashboard/` DAO·서비스, 컨트롤러 `DashboardApiController`.
- `GET /api/dashboard` → `{spaceCount, wikiCount, ranking:{agree:[{wikiIdx, title, count}], favorite:[…], point:[{userIdx, nick, point}]}}`. 수는 **볼 수 있는 공간·그 공간의 사용 중인 위키**만 센다(옛 화면은 전체를 셌다). 공감·즐겨찾기 Top 5는 볼 수 있는 위키만, 활동포인트는 10점 넘는 회원(공간과 무관, 옛 동작)
- `GET /api/dashboard/{section}?page=` → `{items, hasMore}`, 쪽마다 5건. section:
  - `recent-wikis`(쓴 순서), `all-wikis`(제목 순): `{wikiIdx, title, spaceIdx, viewPrivacy, authorIdx, authorNick, createdAt, favorited}`
  - `spaces`(최근 생성): `{spaceIdx, name, viewPrivacy, creatorIdx, creatorNick, createdAt, favorited}`
  - `notices`(대시보드 공개 공간의 게시판 새 글): `{postIdx, spaceIdx, spaceName, title, authorNick, createdAt}`
  - `updates`(최근 저장된 위키, 위키마다 한 줄): `{wikiIdx, title, authorIdx, authorNick, profileImage, updatedAt, excerpt}`. 요약은 태그를 지운 본문 앞 64자(옛 `gf:cutAndRemoveTag`와 같게), 프로필 사진이 없어도 나온다
- 다른 값은 400. 키워드는 기존 `GET /api/tags`(34)를 쓴다

### B. React 화면 (`frontend/`)
- `/app/dashboard`: 왼쪽(최근 위키·최근 공간·전체 위키 + 수), 오른쪽(최근 공지사항·최근 업데이트·랭킹 3종), 아래 키워드. 목록마다 "더 보기"(5건씩 이어 붙임)·"접기". 위키·공간 즐겨찾기 별(기존 API), 공개 범위 배지, 회원 이름은 "인맥 추가" 메뉴(기존 `POST /api/friends`, 자기 자신은 없음)
- `/app` 첫 화면을 대시보드로(지금은 즐겨찾기), 메뉴에 "대시보드"

### C. 옛 주소 이동·삭제
- `GET /dashboard` → `/app/dashboard`(로그인 성공 기본 주소·헤더 로고·메뉴 "둘러보기"가 쓴다)
- 지운다: JSP `main/dashboard.jsp`, 태그 `common/wikilist.tag`·`taglist.tag`, `space/spacelist.tag`·`updatedlist.tag`, `resource/glider/main/mainService.js`, `MainController`의 `/delFavorite`·`/moreitem/{type}`, `SpaceController`의 `/space/addFavorite`, 대시보드만 쓰던 `MainService`·`MainDao`·`MainManage.xml`의 메서드·쿼리(`getWikiList`·`getMoreWikiList`·`getAllSpaceCount`·`getAllWikiCount`·`getMyNotiList`·`getUpdatedList`·`getFavorList`·`getAgreeList`·`getUserPointList`)와 `SpaceService`·`SpaceDao`·`SpaceManage.xml`의 `getRecentSpaceList`. **남긴다**: `/space/checkSearchSpaceInfo`(옛 위키 JSP `wiki.js`), `CommonService.delFavorite`(즐겨찾기 API), `common/wikihomelist.tag`(첫 화면 `index.jsp`, 41)

### D. 도구·문서
- `99_toolchain/permission`: 대시보드 API 조회 행렬, 목록 실측(`lists.sh`의 `/moreitem` 줄을 새 API로, stranger에 비공개 공간의 위키·공간·글 제목이 없어야 함), `write.sh`의 `/space/addFavorite` 줄 정리
- `99_toolchain/browser`: 로그인 뒤 이동 확인(`**/dashboard`)은 새 주소에도 맞는다. 새 단계 `dashboard`(상자·더 보기·즐겨찾기 별·인맥 추가 메뉴, 옛 주소 이동), `main` 단계의 대시보드 즐겨찾기 줄 정리
- 문서: `runtime-architecture.md`, `api-conventions.md`, `regression_verification.md`(F25), 대장·로드맵

## 제외
- 첫 화면(`/`, `index.jsp`)과 로그인·가입(41), 내 정보·인맥 화면(40)
- 활동포인트 계산 방식 변경

## 완료 기준
- `mvn test` 실패 0(자바: 구간 값 검사·쪽 계산·요약 자르기·옛 주소 / 화면: 상자·더 보기·즐겨찾기·인맥 추가)
- 권한 없는 회원의 대시보드에 비공개 공간의 위키·공간·글 제목이 없다(목록 실측), 수도 볼 수 있는 것만
- 옛 주소 이동, 지운 주소·JSP·태그·JS 참조 0(B3)
- 브라우저 `dashboard` 단계와 기존 단계 통과, 콘솔 오류 0
- `build_index.py --check`

## 체크리스트
- [x] 1. 서버: 새 API·매퍼, 옛 경로 이동·삭제, 단위 테스트
- [x] 2. 화면: 대시보드, 화면 테스트
- [x] 3. 도구(권한 행렬·브라우저)
- [x] 4. 리뷰·검증
- [x] 5. 문서·대장, 커밋

## 회귀 범위 (`10_test/regression_verification.md`)
| ID | 이유 |
|---|---|
| B1·B2·B4 | 새 API·화면, JSP·태그·JS·컨트롤러 삭제 |
| B3 | 지운 주소·JSP·태그·JS·메서드 참조 0 |
| S1·S3·S4 | 로그인 뒤 첫 화면, 헤더 로고·메뉴 "둘러보기", 콘솔 오류 |
| F11·F12·F15·F16 | 새 API 401·JSON·CSRF, 대시보드 목록의 공간 권한(목록 실측) |
| F18·F21·F22·F24 | React 화면, 키워드, 공간 즐겨찾기, 게시판 글 링크 |

## 현재 메모
- 2026-11-25: 시작. 조사 결과는 위
- 2026-11-25: 구현·검증 완료. 로그인 뒤 화면이 React가 되어 jQuery를 쓰던 브라우저 단계(main·account·react·lists)를 JSP 화면에서 보내게 고침
