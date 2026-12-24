# 96. 메인 화면 "메뉴별 위키" 트리 — 실행 계획

| 항목 | 내용 |
|---|---|
| 요구사항 | R-096 (`01_planning/01_feature/requirements.md`) |
| 로드맵 | 로드맵 밖(사용자 요구, 2026-12-24) |
| 상태 | 완료 (2026-12-24) |
| 선행 작업 | `94`(V15 `WE_SEMU_MENU`·`WE_SEMU_MENU_WIKI`), `39`(대시보드 화면), `92`(계층 폴더) |
| 작성일 | 2026-12-24 |
| 구현 기록 | `03_build/02_screen/96-semu-menu-tree.md` |
| 검증 기록 | `04_verify/02_screen/96-semu-menu-tree.md` |
| 이후 변경 | 97-semu-menu-tree-tooltip-perf(목록 쿼리를 파생 테이블로, 노드 툴팁, 메뉴가 많으면 처음 펼침 깊이를 줄임) |

## 목표
사내 위키의 메인 화면처럼, 대시보드 왼쪽 칸 "최근 생성된 공간" 아래에 "메뉴별 위키" 상자를 둔다.
- `WE_SEMU_MENU`의 메뉴를 트리로 보여 주고, 노드를 접고 펼친다. 상자 자체도 접고 펼친다.
- 메뉴를 더블클릭하면 그 메뉴에 연결된 위키(`WE_SEMU_MENU_WIKI.WE_WIKI_IDX`) 화면으로 이동한다.
- 메뉴를 고르면 위쪽 칸에 선택메뉴명·메뉴ID·위키번호가 보이고, 위키 번호를 바꿔 저장한다.

## 결정 (2026-12-24, 사용자)
- **트리는 Mantine `Tree`.** 요구는 jstree였지만 jstree는 jQuery 플러그인이고 jQuery는 48에서 지웠다. Mantine 9.8의 `Tree`(펼치기·접기·선택·연결선 `withLines`·모두 펼치기/접기)로 같은 모양과 동작을 만든다. 새 npm 패키지는 없다.
- **연결 저장은 로그인 회원 누구나.** 그림의 사내 화면과 같다.
- **위치는 "최근 생성된 공간" 아래**(그림과 같은 자리). "전체 위키"는 그 아래로 내려간다.
- **예시 데이터는 로컬 개발 시드에만**(`docker/flyway-dev/R__dev_seed.sql`, WAR에 들어가지 않음). 이름은 그림의 구조를 흉내 낸 가짜 이름이다. 사내 메뉴 이름·번호와 사내 서버 주소는 넣지 않는다.

## 설계
### API (`/api/semu-menus`, 로그인 필요, 보안 규칙은 기본 거부 그대로)
| 메서드·주소 | 내용 |
|---|---|
| `GET /api/semu-menus` | 사용 중이고 표시하는 메뉴(`USE_YN`·`MENU_INDCT_YN`이 `'N'`이 아닌 행) 전체를 평평한 목록으로: `menuId`·`parentId`·`name`·`menuNo`·`level`·`seq`·`wikiIdx`. 정렬은 `MENU_INDCT_SEQ`, `MENU_ID`. `wikiIdx`는 연결이 있고 그 위키가 사용 중이며 **보는 사람이 조회할 수 있는 공간**의 위키일 때만(`CommonSQL.viewableSpace`, R-043), 아니면 `null`. 같은 메뉴에 연결이 여럿이면(테이블에 키가 없다) 가장 큰 번호 |
| `PUT /api/semu-menus/{menuId}/wiki` | 본문 `{"wikiIdx": 2868}` 또는 `{"wikiIdx": null}`(연결 지움). 메뉴가 없으면 404, 위키가 없거나 지운 위키면 404, 조회 권한이 없으면 403(`spaceOfWiki` → `requireView`). 그 메뉴의 연결 행을 모두 지우고 새로 하나 넣는다(한 트랜잭션). 응답은 저장한 `wikiIdx` |

- 메뉴 ID는 경로 값이라 글자(영문·숫자·`_`·`-`, 1~20자)를 검사한다. 회원 번호는 세션에서(R-022). 응답은 전용 VO(`SemuMenuNodeVo`, camelCase).

### 서버 계층 (R-091·R-092, 새 기능 패키지 `web/main/semumenu`)
`SemuMenuApiController`(`api`) → `SemuMenuSVC`·`SemuMenuSVCImpl`(트랜잭션) → `SemuMenuBIZ`(검증·권한) → `SemuMenuDQM`(트리 조회, 위키 사용 여부) · `WeSemuMenuDEM`(메뉴 키 조회) · `WeSemuMenuWikiDEM`(연결 삭제·추가). 두 테이블은 이 기능만 써서 DEM도 기능 패키지의 `biz/dao`에 둔다.

### 화면 (`frontend`)
- `api/semuMenus.ts`: 목록 조회 훅, 연결 저장 훅(저장 뒤 목록을 다시 읽음).
- `components/SemuMenuTree.tsx`: 평평한 목록 → 트리(`parentId`가 없거나 목록에 없는 부모면 맨 위). 이름은 메뉴 번호가 있으면 `[번호]이름`, 연결이 있으면 뒤에 `(위키 2868)`. 폴더·문서 기호, 연결선. 처음에는 2단계까지 펼침, "모두 펼치기·모두 접기" 단추. 한 번 누르면 선택(하위가 있으면 펼침·접힘), 더블클릭하면 연결 위키(`/wikis/{번호}`)로 이동(없으면 안내). 상자 머리의 단추로 상자를 접고 펼치며 그 상태는 브라우저에 기억한다.
- `DashboardPage.tsx`: "최근 생성된 공간" 아래에 상자를 넣는다.

## 회귀 범위 (`10_test/regression_verification.md`)
- B4(자바 `LayeringRuleTest`·`MybatisConfigTest`가 새 매퍼·폴더를 검사, BIZ 단위 테스트 추가, 화면 테스트 추가), B1·B2, B3(해당 없음).
- API: 비로그인 401, 로그인 조회, 저장·지움, 없는 메뉴 404, 없는 위키 404, 볼 수 없는 공간의 위키 저장 403, 볼 수 없는 위키는 목록에서 `null`.
- 브라우저: 새 단계 `semutree`(트리 표시·노드 접기/펼치기·상자 접기·선택·저장·더블클릭 이동, CSRF 토큰).
- D2: 스키마 변경 없음(개발 시드만 바뀜, 반복 마이그레이션이 다시 실행).

## 완료 기준
위 확인이 모두 통과한다.
