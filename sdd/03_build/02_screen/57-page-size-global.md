# 57. 한 번에 볼 개수: 처음 20건, 마지막으로 고른 값 하나를 모든 목록에 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-055 (`01_planning/01_feature/requirements.md`, 변경) |
| 계획 | `02_plan/02_screen/57-page-size-global.md` |
| 검증 기록 | `04_verify/02_screen/57-page-size-global.md` |
| 작성일 | 2026-11-27 |

## 결과 요약
- 모든 목록의 처음 값은 20건이다. 게시판·위키 트리도 10에서 20으로 바꿨다.
- 어느 목록에서든 마지막으로 고른 값 하나를 `localStorage`의 `taswiki.pageSize`에 두고 모든 목록이 쓴다.
- 같은 화면의 다른 목록과 다른 탭도 바로 따른다.

## 화면 (`frontend/src/components/ListPager.tsx`)
- `DEFAULT_PAGE_SIZE = 20`, `PAGE_SIZE_STORAGE_KEY = 'taswiki.pageSize'`.
- `usePageSize()`
  - `useSyncExternalStore`로 값 하나를 구독한다.
  - 읽기는 저장 값이 선택지(10·20·50·100)일 때만 그 값을 쓰고, 아니면 20이다.
  - 쓰기는 저장한 뒤 구독자(같은 창의 모든 목록)에게 알린다. 다른 탭은 `storage` 이벤트로 따른다.
  - 저장이 막히면 이번 창의 메모리 값을 쓴다. 읽기·쓰기는 try/catch로 감싼다.
- `useClientPaging(목록, 초기화 키)`
  - 페이지 상태에 그때의 개수를 함께 둔다. 다른 목록에서 개수가 바뀌어도 첫 페이지로 간다.
- 호출부
  - 화면 키 인자를 없앴다: 내 위키, 검색, 키워드, 공간 목록, 즐겨찾기(`pagingKey` prop 삭제), 템플릿, 관리자 4곳.
  - 게시판·위키 트리는 `usePageSize()`를 쓴다.

## 서버
- `PageSizes.DEFAULT = 20`. `size`가 없거나 10·20·50·100 밖이면 20이다. 게시판·위키 트리 주석도 맞췄다.

## 테스트·도구·문서
- 화면 테스트 108건
  - `ListPager.test.tsx`(7): 처음 20, 다시 열면 마지막 값, 두 목록이 함께 바뀌고 첫 페이지로.
  - 게시판·공간 테스트
    - 시험 응답을 25건으로 바꿨다.
    - 처음 20(`size=20`), 50으로 바꾸면 한 쪽, 저장된 10으로 읽음을 확인한다(각 1건 추가).
    - 저장 키는 `taswiki.pageSize`다.
  - 목록 테스트도 저장 키를 맞췄다.
- 자바: `SpaceBoardTest`의 `PageSizes` 기본값을 20으로 바꿨다(154건 그대로).
- 브라우저 도구
  - `paging`을 다시 썼다. 공간 목록 처음 20 → 50 → 다시 열기, 내 위키가 50을 이어 씀 → 10, 위키 트리가 10을 이어 씀(`size=10`) → 20, 게시판이 20을 이어 씀 → 10과 2쪽, 서버 기본 20을 본다.
  - `spaces`는 10개를 골라 2페이지를 본다.
- 문서
  - `runtime-architecture.md`, `api-conventions.md`(기본 20).
  - 회귀 F39, 브라우저 README, B4 기준선(`04_verify/10_test/README.md`·`CLAUDE.md`).
  - 대장 R-055.
  - 앞 작업 35·38·56의 `이후 변경`.
