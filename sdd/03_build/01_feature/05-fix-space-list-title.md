# 05. 전체공간 보기에서 공간 제목이 나오지 않는 문제 — 구현 요약

| 항목 | 내용 |
|---|---|
| 요구사항 | R-006 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/05-fix-space-list-title.md` |
| 일자 | 2026-11-22 |

## 현재 동작
- '전체공간 보기'(`/space`)에 공간 제목, 개설일, 개설자, 글 수, 공개 범위 아이콘이 나오고, 제목을 누르면 해당 공간으로 이동한다(`data-space-idx`가 채워짐).
- 대시보드의 '최근 공간' 목록과 '더보기'(`/moreitem/space`)도 같다.

## 변경 내역
| 파일 | 내용 |
|---|---|
| `src/org/gliderwiki/sql/SpaceManage.xml` | `getAllSpaceList`, `getAllSpaceListByAdmin`, `getRecentSpaceList`에서 파생 테이블(`a`) 컬럼 5개(`we_space_idx`, `we_space_name`, `we_ins_date`, `we_view_privacy`, `we_ins_user`)에 같은 이름의 소문자 별칭(`AS ...`)을 명시. 이유를 적은 주석 추가 |

## 원인 요약
MySQL 5.7+의 `derived_merge` 최적화 때문에 파생 테이블 컬럼의 결과 이름이 테이블 정의의 대문자로 돌아왔다. 결과를 `HashMap`으로 받으므로 키가 `WE_SPACE_NAME`이 되었고, JSP(`spacelist.tag`)의 `${list.we_space_name}`과 맞지 않았다. 자세한 내용은 계획 문서에 있다.

## 하지 않은 것
- DB 설정(`optimizer_switch=derived_merge=off`)은 바꾸지 않았다. 설정에 의존하지 않고 어떤 MySQL 5.7+ 서버에서도 동작하도록 SQL을 고쳤다.
