# 97. 메뉴별 위키 트리: 긴 이름 툴팁과 메뉴 1천 개 성능 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-097 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `96` |
| 계획 | `02_plan/02_screen/97-semu-menu-tree-tooltip-perf.md` |
| 검증 | `04_verify/02_screen/97-semu-menu-tree-tooltip-perf.md` |
| 날짜 | 2026-12-24 |

## 결과 요약
- 트리 노드에 마우스를 올리면 전체 이름이 보인다. 연결이 있으면 `[번호]이름 (위키 N)`과 "더블클릭하면 위키로 이동"이 두 줄로 나온다.
- 메뉴 1,131개에서 `GET /api/semu-menus` 쿼리가 0.84초에서 0.04초로 줄었다(결과 같음).
- 대시보드 메뉴 트리 표시가 2.2~3.0초에서 1.3~2.3초로 줄었다. 처음 그리는 노드는 1,125개에서 115개로 줄었다.

## 바꾼 파일
| 파일 | 내용 |
|---|---|
| `src/main/resources/com/ltis/taswiki/web/main/semumenu/biz/dao/SemuMenuDQM.xml` | `listMenus`: 메뉴마다 도는 상관 서브쿼리 → 연결을 메뉴별 `MAX`로 모은 파생 테이블 `LEFT JOIN`(권한 조건 `CommonSQL.viewableSpace`는 파생 테이블 안에 그대로) |
| `frontend/src/components/SemuMenuTree.tsx` | `menuTitle`(툴팁 글), `initialExpandDepth`·`INITIAL_VISIBLE_LIMIT = 200`(처음 펼침 깊이), 노드를 일반 요소(`div`·`span`) + Mantine CSS 변수로 그림 |
| `frontend/src/pages/DashboardPage.test.tsx` | 툴팁 1, 처음 펼침 깊이 1(1,110개 트리) |
| `sdd/99_toolchain/browser/csrf-check.js` | `semutree`에 "마우스를 올리면 전체 이름" 단계 |

## 메모
- 처음 펼침 깊이는 트리 전체에 하나다. 메뉴가 많으면 모든 맨 위 메뉴가 한 단계만 펼쳐진다(예: 시험 메뉴 1,110개를 넣었을 때 "개발자 위키 > 단계 보고서"도 한 단계만 펼침).
- "모두 펼치기"로 1천 개를 한 번에 그리면 0.8초쯤 걸린다(사용자가 누를 때만).
- 응답 크기(224.5KB, 압축 없음)는 그대로다. 줄이려면 `server.compression`을 켜야 한다(전역 설정이고 BREACH 같은 압축 공격 검토가 필요해 이번에는 하지 않음).
- 쿼리 비교와 부하 데이터는 저장소 밖 스크립트로 했고, 끝난 뒤 부하 데이터(`LOAD…`)를 지웠다.
