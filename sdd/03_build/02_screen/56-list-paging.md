# 56. 목록 화면 페이지 나눔과 한 번에 볼 개수 선택 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-055 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/02_screen/56-list-paging.md` |
| 검증 기록 | `04_verify/02_screen/56-list-paging.md` |
| 작성일 | 2026-11-27 |
| 이후 변경 | `57-page-size-global`(처음 값을 모두 20으로(게시판·트리·서버 기본 포함), 화면마다 기억하던 개수를 마지막으로 고른 값 하나(`taswiki.pageSize`)로) |

## 결과 요약
- 페이지를 나누는 모든 목록은 페이지 번호 맨 오른쪽에 "한 번에 볼 개수" 선택 상자(10·20·50·100개씩)를 둔다.
- 서버가 전부 주던 목록 11곳은 화면에서 20건씩 나눈다. 게시판·위키 트리는 서버가 나누고, API가 `size`를 받는다(기본 10).
- 고른 개수는 화면마다 브라우저에 기억한다. 건수가 10 이하인 목록에는 번호도 선택 상자도 없다.

## A. 공통 부품 (`frontend/src/components/ListPager.tsx`)
- `PAGE_SIZES = [10, 20, 50, 100]`.
- `ListPager`
  - 가운데 정렬 `Group` 안에 Mantine `Pagination`과 그 오른쪽의 `NativeSelect`(접근성 이름 "한 번에 볼 개수", "10개씩"…)를 둔다.
  - 페이지가 하나면 번호를 숨긴다. 건수가 10 이하면 아무것도 그리지 않는다.
  - 번호의 접근성 이름은 `N페이지`·`이전 페이지`·`다음 페이지`이고, 묶음 이름은 `label`(예: "공간 목록 페이지")이다.
- `usePageSize(키, 기본값)`
  - `localStorage`의 `taswiki.pageSize.<키>`에서 읽고 쓴다. 읽기·쓰기는 try/catch로 감싼다.
  - 저장된 값이 선택지가 아니거나 저장이 막혀 있으면 기본값을 쓴다.
- `useClientPaging(목록, 키, 기본값 20, 초기화 키)`
  - 한 페이지 분량(`pageItems`)과 `ListPager`에 넘길 값(`pager`)을 준다.
  - 개수를 바꾸거나 초기화 키가 바뀌면 첫 페이지로 간다.
  - 페이지 번호는 마지막 페이지를 넘지 않게 당긴다(지운 뒤).

## B. 화면에서 나누는 목록 (API 그대로)
| 화면 | 키 | 초기화 키 |
|---|---|---|
| 내 위키목록 `MyWikisPage` (한 페이지의 글을 공간별로 묶음) | `myWikis` | — |
| 검색 결과 `SearchPage` | `search` | 검색어 |
| 키워드의 위키 `TagsPage` | `tagWikis` | 태그 |
| 공간 목록 `SpacesPage` (전체·가입한·개설한) | `spaces` | 탭 |
| 즐겨찾기 공간·위키 `FavoritesPage` (묶음마다) | `favoriteSpaces`·`favoriteWikis` | — |
| 템플릿 목록 `TemplatesPage` | `templates` | — |
| 관리자 공간·위키(목록·삭제 이력)·게시글 `AdminPages` | `adminSpaces`·`adminWikis`·`adminPosts` | 검색 조건 |
| 관리자 회원 `AdminMemberPages` | `adminUsers` | 검색 조건 |

- 건수 표시(예: 내 위키 "341건", 검색 "결과 n건")는 전체 건수 그대로다.
- 관리자 위키의 고른 위키(선택 삭제)는 페이지를 넘겨도 유지된다.

## C. 서버에서 나누는 목록
- `com.ltis.taswiki.api.PageSizes.of(Integer)`
  - 10·20·50·100이면 그대로 쓰고, 없거나 다른 값이면 10을 쓴다.
  - 큰 값으로 서버를 무겁게 하지 못하게 한다.
- 게시판
  - `GET /api/spaces/{idx}/posts?page=&size=`가 `SpaceBoardService.page(spaceIdx, page, size)`를 부른다.
  - 응답 `pageSize`는 실제로 쓴 값이다.
  - `PAGE_SIZE` 상수는 지웠다. `totalPages`·`offset`은 크기를 받는다. `offset`은 넘침 없이 `Integer.MAX_VALUE`에서 멈춘다.
- 위키 트리
  - `GET /api/spaces/{idx}/wiki-tree?page=&size=`가 `SpaceViewService.wikiTree(spaceIdx, page, size)`와 `WikiTree.page(roots, page, size)`를 거친다.
  - `Page`에 `pageSize` 칸을 넣었다. `PAGE_SIZE` 상수는 지웠다.
- 권한 검사(`requireView`)는 그대로다.
- 화면
  - `usePosts(spaceIdx, page, size)`와 `useWikiTree(spaceIdx, page, size, enabled)`는 쿼리 키에 개수를 넣는다.
  - 게시판은 쪽 번호를 주소(`?page=`)에 두고, 개수를 바꾸면 주소의 쪽을 지운다. 위키 트리는 화면 상태로 첫 페이지로 간다. 기본은 둘 다 10이다(옛 화면과 같음).

## D. 테스트·도구·문서
- 자바
  - `SpaceBoardTest`: 쪽 계산을 크기별로 확인하고 `PageSizes` 테스트 1건을 더했다.
  - `WikiTreeTest`: 20·50개 단위를 더했다.
  - 자바 테스트는 154건이다.
- 화면
  - `components/ListPager.test.tsx`(5): 선택 상자 위치·선택지, 마지막 페이지 당김, 초기화 키, 저장이 막힌 브라우저, 잘못 저장된 값.
  - 목록 2: 45건을 20건씩 나누고, 50개로 바꾸고, 다시 열어도 기억한다. 10건 이하에는 번호가 없다.
  - 게시판 1: `size=20`, 주소의 쪽 초기화, 기억.
  - 공간 1: 위키 트리 `size=20`.
  - 기존 게시판·트리 테스트는 `&size=10` 주소에 맞췄다.
  - 화면 테스트는 104건이다.
- 브라우저 도구: `run.sh paging` 단계를 더했다(시험 데이터 54 뒤, DB를 바꾸지 않음). README에 적었다.
- 문서
  - `runtime-architecture.md`: 목록 페이지 나눔, 공간 메인 행.
  - `api-conventions.md`: `size` 규칙, 게시판·트리 행.
  - 회귀 F39.
  - B4 기준선(`04_verify/10_test/README.md`, `CLAUDE.md`).
  - 대장 R-055 완료.
  - 앞 작업 34·35·38·42·45의 `이후 변경`.

## 메모
- 게시판에서 2쪽을 보다가 개수를 바꾸면 "2쪽·새 개수" 요청이 한 번 더 나간다. 개수 상태와 주소 변경이 따로 반영되기 때문이다. 이어서 "1쪽·새 개수"를 읽고, 그 사이에는 앞 데이터를 그대로 보여 준다(`keepPreviousData`). 화면은 맞게 보여서 그대로 두었다.
- 내 위키·공간 목록은 서버가 여전히 전부 준다(2026-11-27 시험 데이터에서 관리자 내 위키 341건, 공간 22개). 한 사람의 글이 수천 건이 되면 서버 나눔으로 옮긴다.
