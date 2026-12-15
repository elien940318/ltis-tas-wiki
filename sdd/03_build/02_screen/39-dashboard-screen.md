# 39. 대시보드 React 전환 (9단계 9-3, 1/3) — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-019, R-043 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `34-wiki-list-screens`, `35-space-view-screens`, `38-space-board-screens` |
| 이후 변경 | `88-layering-foundation`(대시보드를 표준 계층으로: `DashboardService`·`DashboardDao`·`Dashboard.xml` → `DashboardSVC`·`DashboardSVCImpl`·`DashboardBIZ`·`DashboardDQM`·`DashboardDQM.xml`) |
| 계획 | `02_plan/02_screen/39-dashboard-screen.md` |
| 검증 | `04_verify/02_screen/39-dashboard-screen.md` |
| 날짜 | 2026-11-25 |

## 결과 요약
대시보드를 React(`/app/dashboard`, `/app` 첫 화면)로 옮겼다. 사용자 결정대로 옛 상자를 모두 옮겼다: 최근 위키, 최근 생성된 공간, 전체 위키와 수, 최근 공지사항, 최근 업데이트, 랭킹 3종, 키워드. 옛 쿼리 대신 새 쿼리를 짜서 공간이 있는 목록·수를 모두 볼 수 있는 공간으로 거른다. 옛 `/dashboard`는 새 화면으로 이동한다. 옛 JSP·태그 4개·화면 JS·펼치기·즐겨찾기 주소와 대시보드만 쓰던 쿼리를 지웠다.

## A. 서버
| 파일 | 내용 |
|---|---|
| `sql/Dashboard.xml`(새), `mybatis-config.xml` | 위키 목록(`order` recent·title), 최근 공간, 공지사항(대시보드 공개 공간의 게시판 새 글), 최근 업데이트(마지막 저장 순, 위키마다 한 줄, 고친 회원의 이름·사진, 본문 앞 1000자), 공간·위키 수, 공감·즐겨찾기 Top 5(볼 수 있는 위키만 세고 자름), 활동포인트 Top 5(10점 넘는 회원). 공간이 있는 쿼리는 모두 `SpaceManage.viewableSpace`. 목록은 `offset`·`size`(한 쪽 + 1건) |
| `web/main/dashboard/DashboardDao`·`DashboardService`(새) | 구간 값(`recent-wikis`·`all-wikis`·`spaces`·`notices`·`updates`, 다른 값 400), 쪽(5건, 0 이하 → 1쪽, `hasMore`), 즐겨찾기 0·1 → 참·거짓, 본문 → 요약(태그 지움, 공백 줄임, 64자 + …) |
| `api/DashboardApiController`(새) | `GET /api/dashboard`(수·랭킹), `GET /api/dashboard/{section}?page=`. 회원 번호는 세션 |
| `web/main/controller/MainController` | 첫 화면(`/`, 41)·검색 이동만 남기고 `GET /dashboard` → `/app/dashboard`. `/delFavorite`·`/moreitem/{type}` 삭제 |
| `web/space/controller/SpaceController` | `/space/addFavorite`(대시보드 별) 삭제, 쓰지 않게 된 `commonService` 필드. `/space/checkSearchSpaceInfo`는 옛 위키 JSP `wiki.js`가 써서 남김 |
| `MainService`·`MainDao`·`MainManage.xml` | `getWikiList`·`getMoreWikiList`·`getAllSpaceCount`·`getAllWikiCount`·`getMyNotiList`·`getUpdatedList`·`getFavorList`·`getAgreeList`·`getUserPointList` 삭제(첫 화면 쿼리는 남김) |
| `SpaceService`·`SpaceDao`·`SpaceManage.xml` | `getRecentSpaceList` 삭제 |
| 삭제 | JSP `main/dashboard.jsp`, 태그 `common/wikilist.tag`·`taglist.tag`, `space/spacelist.tag`·`updatedlist.tag`(폴더째), `resource/glider/main/mainService.js` |

## B. 화면 (`frontend/`)
| 파일 | 내용 |
|---|---|
| `src/api/dashboard.ts`(새) | 타입, `useDashboardSummary`, `useDashboardSection`(`useInfiniteQuery`, 5건씩), `useToggleWikiFavorite`(대시보드·내 즐겨찾기 다시 읽기) |
| `src/pages/DashboardPage.tsx`(새) | 왼쪽 최근 위키·최근 공간·전체 위키(수), 오른쪽 공지사항·최근 업데이트(사진, 요약)·랭킹 3종, 아래 키워드(→ `/tags?tag=`). 목록마다 더 보기·접기(첫 쪽만 남김), 공개 범위 배지, 위키 별(새)·공간 별(`FavoriteStar`) |
| `src/components/UserNameMenu.tsx`(새) | 회원 이름 → "인맥 추가" 메뉴(기존 `POST /api/friends`). 자기 자신·알 수 없는 회원은 글자만 |
| `src/api/spaces.ts`, `src/api/me.ts` | 공간 별을 바꾸면 대시보드도 다시 읽음, 기본 프로필 그림 상수 |
| `src/App.tsx`, `src/layout/AppLayout.tsx` | `/app` → `/app/dashboard`, 라우트, 헤더 로고·"대시보드" 메뉴를 화면 안 이동으로(전에는 JSP 링크) |
| `src/pages/DashboardPage.test.tsx`(새) | 화면 테스트 3개(첫 화면 이동·상자·수·랭킹·키워드·글자 출력, 더 보기·접기, 위키 별·인맥 추가·자기 이름) |

## C. 단위 테스트 (`src/test`)
- `web/main/dashboard/DashboardServiceTest`(5): 구간별 쿼리·순서·쪽·`hasMore`·즐겨찾기 참거짓, 모르는 구간 400, 요약, 행 변환, 옛 주소 이동

## D. 도구·문서
- `99_toolchain/permission`: `read.sh` 대시보드 API 3행·옛 주소 이동, `lists.sh`의 `/moreitem` 5개를 대시보드 API 6개로(찾는 이름에 비공개 글 제목 `r043secretpost` 추가), `write.sh`의 `/space/addFavorite` 줄 삭제(같은 확인은 36 절의 공간 즐겨찾기 API)
- `99_toolchain/browser`: 새 단계 `dashboard`. 로그인 뒤 화면이 React가 되어 jQuery를 쓰던 `main`(옛 위키 저장)·`account`(로그아웃)·`react`(즐겨찾기 추가, 지운 주소 대신 공간 즐겨찾기 API) 단계는 JSP 화면(`/user/profile`)에서 보낸다
- `01_planning`: `runtime-architecture.md`, `api-conventions.md`, `regression_verification.md`(F25), 요구사항 대장(9-3 결정)·로드맵

## 메모
- 옛 최근·전체 위키 쿼리는 `GROUP BY 제목, 입력일`이라 같은 제목·시각의 위키가 하나로 합쳐졌다. 옛 즐겨찾기 Top 5는 먼저 5건을 자른 뒤 권한으로 걸러 덜 보였다. 새 쿼리는 둘 다 고쳤다.
- 수는 볼 수 있는 것만 센다(옛 화면은 비공개 공간까지 셌다).
