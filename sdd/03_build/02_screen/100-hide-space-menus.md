# 100. 헤더 메뉴에서 공간생성하기·내가개설한공간 숨김 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-100 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `46`, `50`, `36` |
| 계획 | `02_plan/02_screen/100-hide-space-menus.md` |
| 검증 | `04_verify/02_screen/100-hide-space-menus.md` |
| 날짜 | 2026-12-24 |

## 결과 요약
- 헤더 맨 위 메뉴는 "공간정보 | 위키관리 | 내 정보"만 남고, 공간정보를 펼치면 "전체공간보기·키워드 목록조회"가 나온다.
- 공간 만들기는 공간 목록 오른쪽 위 "공간 만들기" 단추(등급 3 이상), 개설한 공간은 공간 목록의 "개설한 공간" 탭으로 한다(둘 다 원래 있던 것).

## 바꾼 파일
| 파일 | 내용 |
|---|---|
| `src/main/resources/db/migration/V17__hide_space_menus.sql` | M `/app/spaces/new`(공간생성하기)와 C `/app/spaces?scope=owned`(내가개설한공간)를 `WE_USE_YN = 'N'`으로 |
| `sdd/99_toolchain/browser/csrf-check.js` | `system` 첫 단계: 관리자 헤더에 두 메뉴가 없고 공간 목록에 단추·탭이 있는지 |
| `sdd/99_toolchain/tasks/build_index.py` | 작업 번호를 두세 자리로(`\d{2,3}`: 파일 이름·제목·이후 변경 참조), 정렬과 앞뒤 비교를 숫자로(`task_key`, `key=int`) |
| `sdd/01_planning/04_data/schema-management.md` | 마이그레이션 목록에 V17 |
| `sdd/01_planning/02_screen/admin-guide.md` | 6장: 두 메뉴는 숨김, 대신 쓰는 단추·탭, 다시 켜는 법 |
| `sdd/01_planning/03_architecture/runtime-architecture.md` | 공통 레이아웃 행의 기본 메뉴 설명 |
| `sdd/01_planning/01_feature/requirements.md` | R-100 등록·완료, R-099 커밋 칸 `e1c6eb4` |

## 메모
- 일반 회원(등급 1)에게는 두 메뉴가 원래도 보이지 않았다(접근 레벨 3). 이번 변경은 등급 3 이상 회원의 헤더만 바꾼다.
- `build_index.py`를 고친 뒤에도 기존 98개 작업의 목록은 한 글자도 바뀌지 않았다(`--check` 통과).
- 50의 기록(옛 메뉴로 되돌림)은 작업이 끝난 시점의 기록이라 고치지 않는다. 지금 상태는 `01_planning` 문서에 적었다. 50은 헤더 구조를 정한 작업이고, 이번에는 그 데이터 중 두 행만 숨겨서 50의 결과(헤더 구조)를 바꾸지 않는다고 보아 "이후 변경" 행은 달지 않았다.
