# 96. 메인 화면 "메뉴별 위키" 트리 — 구현 기록

| 항목 | 내용 |
|---|---|
| 요구사항 | R-096 (`01_planning/01_feature/requirements.md`) |
| 선행 작업 | `94`(V15), `39`, `92` |
| 계획 | `02_plan/02_screen/96-semu-menu-tree.md` |
| 검증 | `04_verify/02_screen/96-semu-menu-tree.md` |
| 이후 변경 | 97-semu-menu-tree-tooltip-perf(목록 쿼리를 파생 테이블로, 노드 툴팁, 메뉴가 많으면 처음 펼침 깊이를 줄임) |
| 날짜 | 2026-12-24 |

## 결과 요약
- 대시보드 왼쪽 칸 "최근 생성된 공간" 아래에 "메뉴별 위키" 상자를 넣었다. `WE_SEMU_MENU` 메뉴를 Mantine `Tree`로 보여 주고(연결선, 폴더·문서 기호), 노드를 접고 펼친다. 처음에는 2단계까지 펼치고 "모두 펼치기·모두 접기" 단추가 있다.
- 한 번 누르면 메뉴를 고른다(하위가 있으면 펼침·접힘). 더블클릭하면 연결된 위키(`/app/wikis/{번호}`)로 이동하고, 연결이 없으면 안내만 한다.
- 위쪽 칸(선택메뉴명·메뉴ID·위키번호·저장)에서 고른 메뉴의 위키 번호를 저장한다. 빈 값이면 연결을 지운다. 로그인 회원 누구나 저장한다.
- 상자 머리의 "접기·펼치기"로 상자를 접고 펼치며, 상태는 브라우저(`localStorage` `taswiki.semuTree.open`)에 기억한다.
- 스키마는 바꾸지 않았다(V15 테이블을 씀). 새 npm 패키지는 없다(jstree·jQuery를 넣지 않음).

## 바꾼 것
| 대상 | 내용 |
|---|---|
| 서버 API | `api/SemuMenuApiController`: `GET /api/semu-menus`(평평한 목록 `SemuMenuNodeVo`), `PUT /api/semu-menus/{menuId}/wiki`(본문 `{wikiIdx}`). 회원은 세션(`@LoginUser`) |
| 서버 계층(새 기능 패키지 `web/main/semumenu`) | `svc/SemuMenuSVC`, `svc/impl/SemuMenuSVCImpl`(클래스 `@Transactional(rollbackFor = Throwable.class)`, 조회 `readOnly`), `biz/SemuMenuBIZ`(메뉴 ID 글자 `[0-9A-Za-z_-]{1,20}` 400, 없는 메뉴 404, 없거나 지운 위키 404, `requireViewWiki` 403, 연결 지우고 넣기), `biz/dao/SemuMenuDQM`(`listMenus`: 표시 메뉴와 볼 수 있는 연결 위키 `CommonSQL.viewableSpace`, `countUsableWiki`), `biz/dao/WeSemuMenuDEM`(`countMenu`), `biz/dao/WeSemuMenuWikiDEM`(`deleteMenuWiki`·`insertMenuWiki`), 매퍼 XML 3개(resources 같은 경로, `mybatis-config.xml`에 등록), `package-info.java` 5개 |
| 화면 | `api/semuMenus.ts`(`useSemuMenus`, `useSaveSemuMenuWiki`: 저장 뒤 목록 다시 읽기), `components/SemuMenuTree.tsx`(평평한 목록 → 트리 `buildMenuTree`, 이름 `[번호]이름` + `(위키 N)`, `Collapse`로 상자 접기, 위키번호는 숫자만), `pages/DashboardPage.tsx`(상자 넣기) |
| 테스트 | `SemuMenuBIZTest`(5: 지우고 넣기, null이면 지우기만, 400·404, 위키 404, 권한 거부면 저장 안 함), `DashboardPage.test.tsx`에 4건 |
| 개발 시드 | `docker/flyway-dev/R__dev_seed.sql`에 예시 메뉴 11개(`DEV…`, 가짜 이름, 5단계, 표시 안 함 1개). `INSERT IGNORE`라 두 번 실행해도 같다. 위키 연결은 넣지 않는다 |
| 브라우저 도구 | `99_toolchain/browser/csrf-check.js`에 단계 `semutree`, README에 사용법 |
| 문서 | 기능 지도(`code-map.md`) 행, 데이터 사전의 SEMU 테이블 설명, 코드 목록(`code-index.md`: 클래스 311, 매퍼 48, 화면 61), 단위 테스트 기준선(검증 README·CLAUDE.md·README) |

## 정한 것
- **jstree 대신 Mantine `Tree`**(사용자 결정). jQuery는 48에서 지웠고 Mantine 9.8 `Tree`가 펼치기·접기·선택·연결선·모두 펼치기/접기를 갖췄다. 더블클릭은 노드 요소에 `onDoubleClick`을 붙였다.
- **연결 위키 번호는 볼 수 있는 위키만 보인다(R-043).** 볼 수 없는 위키에 연결된 메뉴는 그 사람에게 연결이 없는 것처럼 보인다. 저장도 그 위키의 조회 권한이 있어야 한다. 그림의 사내 화면은 위키 주소를 서버 주소와 함께 보여 줬지만 여기서는 `(위키 N)`만 보이고 이동은 앱 안 주소로 한다.
- **같은 메뉴에 연결이 여럿이면 가장 큰 번호**(테이블에 키가 없다). 저장은 그 메뉴의 행을 모두 지우고 하나 넣어 중복을 없앤다.
- 메뉴 데이터는 앱이 바꾸지 않는다. 사내 DB에서 옮기거나 로컬에서는 개발 시드가 넣는다.
