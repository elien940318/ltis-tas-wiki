# 05. 전체공간 보기에서 공간 제목이 나오지 않는 문제 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-006 (`01_planning/01_feature/requirements.md`) |
| 상태 | 완료 |
| 작성일 | 2026-11-22 |
| 기획 문서 | `01_planning/03_architecture/runtime-architecture.md` (MySQL 5.7 호환 메모 추가) |
| 구현 기록 | `03_build/01_feature/05-fix-space-list-title.md` |
| 검증 기록 | `04_verify/01_feature/05-fix-space-list-title.md` |

## 증상 (사용자 제보)
'전체공간 보기'(`/space`)에서 공간 목록의 행은 나오지만 공간 제목이 비어 있다.

## 원인
- 응답 HTML을 보면 행마다 `data-space-idx=""`, `data-space-name=""`이고 제목·날짜가 비어 있다. 반면 작성자 닉네임과 글 수는 나온다.
- `SpaceManage.getAllSpaceList`는 `resultType="java.util.HashMap"`이고, 공간 컬럼을 파생 테이블(`FROM (SELECT t.* FROM we_space t ...) a`)에서 가져온다.
- **MySQL 5.7부터 기본으로 켜진 `derived_merge` 최적화**가 파생 테이블을 바깥 쿼리에 합치면서, 결과 컬럼 이름이 쿼리에 쓴 소문자(`a.we_space_name`)가 아니라 테이블 정의의 대문자(`WE_SPACE_NAME`)로 돌아온다. 그래서 HashMap 키가 대문자가 되고, JSP의 `${list.we_space_name}`(소문자)은 값을 찾지 못한다.
- 확인한 근거: 같은 쿼리를 `derived_merge=on`으로 돌리면 `WE_SPACE_IDX WE_SPACE_NAME`, `off`로 돌리면 `we_space_idx we_space_name`, 별칭을 명시하면 `we_space_idx we_space_name`이 나온다.
- 이 프로젝트가 만들어진 2012년의 MySQL 5.5에는 이 최적화가 없었다. 로컬 환경을 MySQL 5.7로 구성하면서(`02-local-mysql-container`) 드러난 호환성 문제다.

## 영향 범위
HashMap을 반환하는 매퍼 쿼리 21개를 실제 DB에서 `derived_merge` on/off로 실행해 결과 컬럼 이름을 비교했다.
| 쿼리 | 결과 | 사용처 |
|---|---|---|
| `SpaceManage.getAllSpaceList` | **대문자로 바뀜** | 전체공간 보기 `/space` (일반 사용자) |
| `SpaceManage.getAllSpaceListByAdmin` | **대문자로 바뀜** | 전체공간 보기 `/space` (관리자 등급) |
| `SpaceManage.getRecentSpaceList` | **대문자로 바뀜** | 대시보드 최근 공간 목록(`MainController`) |
| 나머지 18개 | 같음 | — |
- `MainManage.getWikiList`, `getHomeWikiList`는 동적 SQL이라 자동 비교에서 문법 오류가 났다. 직접 보니 파생 테이블 컬럼을 내보내지 않아 영향이 없다. `getCurrentWikiList`는 주석 처리되어 쓰이지 않는다.
- VO로 받는 쿼리는 MyBatis가 대소문자를 구분하지 않고 매핑하므로 영향이 없다.

## 범위
**포함**: 위 3개 쿼리의 파생 테이블 컬럼에 소문자 별칭을 명시한다(`a.we_space_name AS we_space_name` 등).
**제외**: DB 설정으로 덮기(`optimizer_switch=derived_merge=off`). 설정에 의존하지 않도록 SQL을 고친다.

## 가정
- 스키마와 데이터는 바꾸지 않는다. DEV/PROD 환경이 없으므로 스키마 비교는 범위 밖이다.

## 완료 기준
- [x] 3개 쿼리를 `derived_merge=on`으로 실행해도 결과 컬럼 이름이 모두 소문자다
- [x] `/space`(일반 사용자, 관리자) 응답 HTML에 공간 제목, 번호, 날짜, 공개 아이콘이 나온다
- [x] 대시보드 최근 공간 목록에 공간 제목이 나온다
- [x] 공간 제목을 클릭하는 데 쓰는 `data-space-idx`, `data-space-name` 값이 채워진다

## 회귀 범위 (`02_plan/10_test/regression_verification.md` 기준)
| 선택 | ID | 이유 |
|---|---|---|
| ✅ | B1, B2 | 매퍼 XML 수정 |
| ✅ | D1 | 매퍼 쿼리 수정 |
| ✅ | F4 | 공간 화면(목록) |
| ✅ | S1 | 대시보드(최근 공간) |
| ⛔ | 나머지 | 수정한 쿼리 3개 외에는 바꾸지 않음 |

## 실행 체크리스트
- [x] 1. 3개 쿼리에 별칭 명시
- [x] 2. 쿼리 단위 검증, 화면 검증
- [x] 3. sdd 기록, 커밋(한글)·푸시

## 현재 메모
- DB 설정(`derived_merge=off`)으로도 해결되지만, 운영 DB 설정에 의존하게 되므로 SQL에 별칭을 명시하는 쪽을 택했다.
- 작업 중 `.project`가 VS Code Java 확장에 의해 바뀌어 있었다(`filteredResources` 추가). 이번 수정과 무관해서 커밋하지 않았다.

## 검증 방법
`04_verify/01_feature/05-fix-space-list-title.md`에 기록한다.
