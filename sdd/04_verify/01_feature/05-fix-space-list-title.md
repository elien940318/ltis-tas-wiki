# 05. 전체공간 보기에서 공간 제목이 나오지 않는 문제 — 검증 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-006 (`01_planning/01_feature/requirements.md`) |
| 계획 | `02_plan/01_feature/05-fix-space-list-title.md` |
| 구현 | `03_build/01_feature/05-fix-space-list-title.md` |
| 검증일 | 2026-11-22 |
| 환경 | 로컬 Docker Compose (`mysql:5.7`, derived_merge 기본값 on) |
| 배포 | **배포하지 않음** |

## 재현 (수정 전)
- 관리자로 `/space` → 200. 행 2개가 나오지만 `data-space-idx=""`, `data-space-name=""`, 제목·개설일 비어 있음. 작성자(`ADMIN`)와 `글 1`은 나옴.
- 같은 쿼리를 직접 실행: `derived_merge=on` → `WE_SPACE_IDX WE_SPACE_NAME ...`, `off` → `we_space_idx we_space_name ...`

## 회귀 범위
B2, D1, F4, S1을 확인했다.

## 결과
| ID | 항목 | 결과 | 근거 |
|---|---|---|---|
| D1 | 영향 범위 조사 | ✅ | HashMap 반환 쿼리 21개를 on/off로 실행해 비교. 차이 3개(이번에 수정한 3개), 같음 15개, 동적 SQL 2개와 주석 처리된 1개는 직접 확인해 영향 없음 |
| D1 | 수정 후 쿼리 | ✅ | `derived_merge=on`에서 3개 쿼리 모두 `we_space_idx we_space_name we_ins_date we_view_privacy favorited we_user_nick we_ins_user ...` (소문자) |
| B2 | 기동 | ✅ | 앱 재시작 후 HTTP 200 |
| F4 | `/space` 관리자 (`getAllSpaceListByAdmin`) | ✅ | 행 2개: `data-space-idx="2" data-space-name="테스트 공간"`, `data-space-idx="1" data-space-name="기본공간"`, 개설일 `2026.11.22`, 전체공개 아이콘 2개 |
| F4 | `/space` 일반 사용자 (`getAllSpaceList`) | ✅ | 같은 결과 |
| S1 | 대시보드 최근 공간 (`getRecentSpaceList`) | ✅ | `#recentSpace`에 두 공간의 번호와 제목이 나옴 |
| S1 | 더보기 `/moreitem/space` | ✅ | JSON 키가 `we_space_idx`, `we_space_name`(소문자) |

## 남은 위험
- 다른 쿼리에도 `t.*`를 쓰는 파생 테이블이 있지만, 결과를 VO로 받거나(MyBatis가 대소문자를 구분하지 않고 매핑) 바깥에서 별칭을 붙여서 영향이 없었다. 앞으로 HashMap으로 결과를 받는 쿼리를 새로 쓸 때는 파생 테이블 컬럼에 별칭을 붙여야 한다(`01_planning/03_architecture/runtime-architecture.md`에 규칙으로 기록).
- 브라우저에서 제목을 눌러 이동하는 동작은 `data-*` 속성 값이 채워진 것까지 확인했고, 클릭 동작 자체(JS)는 보지 않았다.
